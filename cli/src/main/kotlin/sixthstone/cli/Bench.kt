package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Computer
import sixthstone.engine.ComputerMemory
import sixthstone.engine.ComputerSettings
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Player
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/** One row of the dial table in docs/start-here.md: k, and the beginner's wins moving first and second, in percent. */
data class DialRow(val share: Double, val firstWins: Int, val secondWins: Int)

/** The table in "The difficulty dial", docs/start-here.md. */
val DIAL_TABLE: List<DialRow> = listOf(
    DialRow(0.0, 51, 51),
    DialRow(0.25, 40, 39),
    DialRow(0.5, 27, 29),
    DialRow(0.75, 13, 21),
    DialRow(0.9, 5, 14),
    DialRow(1.0, 0, 11),
)

/** How far a measured share may be from the table, in percentage points. */
const val DIAL_TOLERANCE: Double = 3.0

/** One measured cell: the beginner's share of wins, in percent. */
data class DialCell(val share: Double, val beginnerFirst: Boolean, val target: Int, val measured: Double) {
    val withinTolerance: Boolean get() = abs(measured - target) <= DIAL_TOLERANCE
}

/**
 * Plays the careful beginner against the computer at every k of [DIAL_TABLE], moving first and
 * moving second, [games] games per cell, on 6 points. Same [seed], same results. With [holdsOut]
 * the computer holds out when losing (decision 0005); the targets stay those of [DIAL_TABLE],
 * which was measured with the switch off.
 */
fun measureDial(games: Int = 4000, seed: Long = 1, holdsOut: Boolean = false): List<DialCell> = DIAL_TABLE.flatMap { row ->
    listOf(true, false).map { beginnerFirst ->
        val target = if (beginnerFirst) row.firstWins else row.secondWins
        DialCell(row.share, beginnerFirst, target, measureCell(row.share, beginnerFirst, games, seed, holdsOut))
    }
}

/**
 * One cell of the bench: the beginner's share of wins in percent, over [games] games against the
 * computer at best-move share [k]. Each cell has its own seeds, the same with the switch on or
 * off, so the two benches play the same beginner. Each game has a new computer; they share one
 * [ComputerMemory], so the cell searches 6 points once, not once a game.
 */
fun measureCell(k: Double, beginnerFirst: Boolean, games: Int = 4000, seed: Long = 1, holdsOut: Boolean = false): Double {
    val cellSeed = Computer.mix(seed, (k * 1000).roundToInt() * 2L + if (beginnerFirst) 0 else 1)
    val memory = ComputerMemory()
    var wins = 0
    repeat(games) { game ->
        if (dialGame(k, beginnerFirst, Computer.mix(cellSeed, game.toLong()), holdsOut, memory) == BEGINNER) wins++
    }
    return 100.0 * wins / games
}

private val BEGINNER = Player.RED

/**
 * One 6-point game between the beginner (red) and the computer at best-move share [k], holding
 * out when losing if [holdsOut], searching with [memory]. Returns the winner.
 */
fun dialGame(k: Double, beginnerFirst: Boolean, seed: Long, holdsOut: Boolean = false, memory: ComputerMemory = ComputerMemory()): Player? {
    val computer = Computer(ComputerSettings(k, holdsOut = holdsOut), seed, memory)
    val random = Random(Computer.mix(seed, -1))
    var state = GameSettings(points = 6, first = if (beginnerFirst) BEGINNER else BEGINNER.opponent, seed = seed).newGame()
    while (!state.isOver) {
        val action = if (state.toMove == BEGINNER) beginnerMove(state, random) else computer.move(state)
        state = state.apply(action).state
    }
    return state.winner
}

/** The careful beginner: a random safe line, or a random free line when none is safe. */
fun beginnerMove(state: GameState, random: Random): Action =
    Action.Draw(state.safeLines(state.toMove).ifEmpty { state.freeLines() }.random(random))

/** The most the beginner may win at k = 100%, moving second, against a computer that holds out (G-11). */
const val HOLD_OUT_TARGET: Double = 3.0

/**
 * `cli bench dial`: the measured table beside the one in docs/start-here.md. With [holdsOut]
 * (`--hold-out`) the computer holds out when losing, and the table is shown only to compare: it
 * describes the computer with the switch off.
 */
fun benchDial(games: Int = 4000, seed: Long = 1, holdsOut: Boolean = false): String {
    val start = System.nanoTime()
    val cells = measureDial(games, seed, holdsOut)
    val seconds = (System.nanoTime() - start) / 1e9
    fun show(cell: DialCell): String {
        val diff = cell.measured - cell.target
        val mark = if (cell.withinTolerance || holdsOut) " " else "!"
        return "%5.1f%% (table %2d%%, %+5.1f)%s".format(cell.measured, cell.target, diff, mark)
    }
    val rows = cells.groupBy { it.share }.map { (share, pair) ->
        val first = pair.single { it.beginnerFirst }
        val second = pair.single { !it.beginnerFirst }
        "| %4.0f%% | %s | %s |".format(share * 100, show(first), show(second))
    }
    val verdict = if (holdsOut) {
        val perfect = cells.single { it.share == 1.0 && !it.beginnerFirst }.measured
        val pass = if (perfect < HOLD_OUT_TARGET) "under" else "NOT under"
        "At k = 100%% with the beginner moving second, the beginner wins %.1f%%: %s the %.0f%% target.".format(perfect, pass, HOLD_OUT_TARGET)
    } else {
        val off = cells.count { !it.withinTolerance }
        if (off == 0) {
            "Every cell is within ${DIAL_TOLERANCE.toInt()} points of the table."
        } else {
            "$off cell(s) marked ! are more than ${DIAL_TOLERANCE.toInt()} points from the table."
        }
    }
    return buildString {
        appendLine("The difficulty dial on 6 points: the careful beginner's wins against the computer,")
        appendLine("${"%,d".format(games)} games per cell, seed $seed.")
        if (holdsOut) {
            appendLine("The computer holds out when losing (decision 0005). The table in brackets is for the")
            appendLine("computer with the switch off, to compare.")
        }
        appendLine()
        appendLine("|     k | %-26s | %-26s |".format("Beginner moving first", "Beginner moving second"))
        appendLine("| ----- | ${"-".repeat(26)} | ${"-".repeat(26)} |")
        rows.forEach(::appendLine)
        appendLine()
        appendLine(verdict)
        append("Time: ${"%.1f".format(seconds)} s")
    }
}
