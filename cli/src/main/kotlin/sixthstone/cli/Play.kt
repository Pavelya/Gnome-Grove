package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.Computer
import sixthstone.engine.ComputerSettings
import sixthstone.engine.Ending
import sixthstone.engine.GameRecord
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Line
import sixthstone.engine.Player
import java.io.BufferedReader
import kotlin.math.roundToInt

/** The person draws in red, the computer in blue; on screen they are "you" and "the computer". */
val PERSON: Player = Player.RED
val COMPUTER: Player = Player.BLUE

/** Everything `cli play` takes. */
data class PlayOptions(
    val points: Int = 6,
    val personFirst: Boolean = true,
    val computer: ComputerSettings = ComputerSettings(0.5),
    val seed: Long = 0,
) {
    init {
        require(points in Board.POINT_COUNTS) { "A board has 4 to 7 points, not $points" }
    }

    val gameSettings: GameSettings
        get() = GameSettings(points = points, first = if (personFirst) PERSON else COMPUTER, seed = seed)

    companion object {
        /**
         * Reads `--points 6 --first you --k 0.5 --early-k 0.25 --seed 42 --hold-out`, any of them,
         * in any order. `--hold-out` is the only one without a value.
         */
        fun parse(args: List<String>, defaultSeed: Long): PlayOptions {
            val holdsOut = HOLD_OUT in args
            val valued = args.filter { it != HOLD_OUT }
            require(valued.size % 2 == 0) { "Every option but $HOLD_OUT takes a value: ${args.joinToString(" ")}" }
            val given = valued.chunked(2).associate { (key, value) -> key to value }
            val known = setOf("--points", "--first", "--k", "--early-k", "--seed")
            given.keys.firstOrNull { it !in known }?.let { throw IllegalArgumentException("Unknown option $it") }
            fun number(key: String): Double? = given[key]?.let {
                it.toDoubleOrNull() ?: throw IllegalArgumentException("$key takes a number, not '$it'")
            }
            val k = number("--k") ?: 0.5
            return PlayOptions(
                points = given["--points"]?.let { it.toIntOrNull() ?: throw IllegalArgumentException("--points takes 4 to 7, not '$it'") } ?: 6,
                personFirst = when (given["--first"] ?: "you") {
                    "you" -> true
                    "computer" -> false
                    else -> throw IllegalArgumentException("--first takes 'you' or 'computer', not '${given["--first"]}'")
                },
                computer = ComputerSettings(k, number("--early-k") ?: k, holdsOut),
                seed = given["--seed"]?.let { it.toLongOrNull() ?: throw IllegalArgumentException("--seed takes a whole number, not '$it'") } ?: defaultSeed,
            )
        }

        private const val HOLD_OUT = "--hold-out"
    }
}

/**
 * `cli play`: a person plays one whole game against the computer, reading their lines from
 * [input] and writing the board to [out]. Returns the finished game, or the game so far if the
 * person quits or the input ends.
 */
fun play(options: PlayOptions, input: BufferedReader, out: Appendable, color: Boolean = false): GameState {
    val ink = Inks(color)
    val computer = Computer(options.computer, options.seed)
    var state = options.gameSettings.newGame()
    val k = options.computer
    out.appendLine("Sixth Stone: ${options.points} points. Draw lines between the points; whoever closes a triangle")
    out.appendLine("of three lines in their own colour loses. You draw ${ink.you("x")}, the computer draws ${ink.computer("o")}.")
    out.appendLine(
        "Computer: best-move share ${percent(k.bestMoveShare)}" +
            (if (k.earlyBestMoveShare != k.bestMoveShare) ", ${percent(k.earlyBestMoveShare)} in the first third" else "") +
            (if (k.holdsOut) ", holds out when losing" else "") +
            (if (options.points == 7) " (on 7 points it draws random safe lines for now)" else "") +
            ". Seed ${options.seed}.",
    )
    out.appendLine("Type a line as two points, like 0 3. Type q to quit.")
    while (!state.isOver) {
        out.appendLine()
        out.appendLine(drawBoard(state, ink))
        val action = if (state.toMove == COMPUTER) {
            computer.move(state).also { out.appendLine("The computer draws ${ink.computer(lineOf(it).toString())}.") }
        } else {
            askPerson(state, input, out, ink) ?: run {
                out.appendLine("Game stopped.")
                out.appendLine(record(options, state))
                return state
            }
        }
        state = state.apply(action).state
    }
    out.appendLine()
    out.appendLine(drawBoard(state, ink))
    out.appendLine(result(state, ink))
    out.appendLine(record(options, state))
    return state
}

/** Asks until the person names a free line, or returns null if they quit or the input ends. */
private fun askPerson(state: GameState, input: BufferedReader, out: Appendable, ink: Inks): Action? {
    val safe = state.safeLines(PERSON)
    if (safe.isEmpty()) out.appendLine("You have no safe line left: every free line closes your triangle.")
    while (true) {
        out.append("Your line: ")
        val text = input.readLine()?.trim() ?: return null.also { out.appendLine() }
        if (text.lowercase() in setOf("q", "quit", "exit")) return null
        val line = parseLine(text, state.board)
        when {
            line == null -> out.appendLine("Type two different points from 0 to ${state.points - 1}, like 0 3.")
            !state.isFree(line) -> out.appendLine("$line is already drawn.")
            safe.isNotEmpty() && state.closesTriangle(PERSON, line) -> {
                val triangle = state.board.triangleClosedBy(state.board.index(line), state.mask(PERSON))
                out.append("$line closes your triangle $triangle and loses. Draw it anyway? (y/n) ")
                if (input.readLine()?.trim()?.lowercase() in setOf("y", "yes")) return Action.Draw(line)
            }
            else -> return Action.Draw(line)
        }
    }
}

/** Reads `0 3`, `0-3`, `0,3` or `03` as a line on [board], or null. */
fun parseLine(text: String, board: Board): Line? {
    val parts = text.split(Regex("[\\s,\\-]+")).filter { it.isNotEmpty() }
    val digits = if (parts.size == 1 && parts[0].length == 2) parts[0].map { it.toString() } else parts
    if (digits.size != 2) return null
    val p = digits[0].toIntOrNull() ?: return null
    val q = digits[1].toIntOrNull() ?: return null
    if (p == q || p !in 0 until board.points || q !in 0 until board.points) return null
    return Line.between(p, q)
}

/**
 * The board as text: the points on their circle with every drawn line between them, then each
 * side's lines, the free lines (marked `!` where they would close your triangle), and how many
 * safe lines each side has left.
 */
fun drawBoard(state: GameState, ink: Inks): String {
    val board = state.board
    val width = 37
    val height = 17
    val grid = Array(height) { arrayOfNulls<String>(width) }
    fun cell(point: Int): Pair<Int, Int> {
        val p = board.position(point)
        return ((p.x + 1) / 2 * (width - 1)).roundToInt() to ((p.y + 1) / 2 * (height - 1)).roundToInt()
    }
    for (player in Player.entries) {
        val mark = if (player == PERSON) ink.you("x") else ink.computer("o")
        for (line in state.linesOf(player)) {
            val (x0, y0) = cell(line.a)
            val (x1, y1) = cell(line.b)
            val steps = maxOf(kotlin.math.abs(x1 - x0), kotlin.math.abs(y1 - y0))
            for (s in 1 until steps) {
                val x = (x0 + (x1 - x0) * s.toDouble() / steps).roundToInt()
                val y = (y0 + (y1 - y0) * s.toDouble() / steps).roundToInt()
                grid[y][x] = mark
            }
        }
    }
    for (point in 0 until board.points) {
        val (x, y) = cell(point)
        grid[y][x] = ink.point(point.toString())
    }
    val picture = grid.map { row -> ("    " + row.joinToString("") { it ?: " " }).trimEnd() }
        .dropLastWhile { it.isEmpty() }
        .joinToString("\n")
    fun lines(lines: List<Line>) = lines.joinToString("  ").ifEmpty { "none" }
    val free = state.freeLines().joinToString("  ") { line ->
        if (state.closesTriangle(PERSON, line)) ink.danger("$line!") else line.toString()
    }.ifEmpty { "none" }
    return buildString {
        appendLine(picture)
        appendLine()
        appendLine("  You ${ink.you("x")}:           ${ink.you(lines(state.linesOf(PERSON)))}")
        appendLine("  Computer ${ink.computer("o")}:      ${ink.computer(lines(state.linesOf(COMPUTER)))}")
        if (!state.isOver) {
            appendLine("  Free lines:      $free")
            append("  Safe lines left: you ${state.safeLines(PERSON).size}, computer ${state.safeLines(COMPUTER).size}")
            if (state.freeLines().any { state.closesTriangle(PERSON, it) }) append("   (! closes your triangle)")
        }
    }.trimEnd()
}

private fun result(state: GameState, ink: Inks): String = when (val ending = state.ending) {
    is Ending.TriangleClosed ->
        if (ending.loser == PERSON) {
            "You drew ${ending.line} and closed your triangle ${ending.triangle}. The computer wins."
        } else {
            ink.you("The computer drew ${ending.line} and closed its triangle ${ending.triangle}. You win!")
        }
    Ending.Draw -> "Every line is drawn and nobody closed a triangle: a draw."
    null -> "The game goes on."
}

private fun record(options: PlayOptions, state: GameState): String =
    "Record: ${GameRecord.of(options.gameSettings, state).toText()}"

private fun lineOf(action: Action): Line = (action as Action.Draw).line

private fun percent(share: Double): String = "${(share * 100).roundToInt()}%"

/** Terminal colours: Ember for the person, Moss for the computer, or none at all. */
class Inks(private val on: Boolean) {
    fun you(text: String) = paint("38;5;166", text)
    fun computer(text: String) = paint("38;5;65", text)
    fun danger(text: String) = paint("38;5;166;1", text)
    fun point(text: String) = paint("1", text)
    private fun paint(code: String, text: String) = if (on) "\u001b[${code}m$text\u001b[0m" else text
}
