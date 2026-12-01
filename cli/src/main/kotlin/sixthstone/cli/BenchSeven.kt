package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Computer
import sixthstone.engine.ComputerSettings
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Line
import sixthstone.engine.Player
import kotlin.random.Random

/**
 * The 8 pebble layouts on 7 points that docs/engine.md and decision 0006 measure: 1 to 4 pebbles,
 * in the shapes start-here's "Pebbles and draws" tries on 6 points, and 4 around one point.
 */
val SEVEN_POINT_PEBBLE_LAYOUTS: List<List<Line>> = listOf(
    "0-1",
    "0-1 0-2",
    "0-1 2-3",
    "0-1 0-2 0-3",
    "0-1 1-2 2-3",
    "0-1 1-2 0-2",
    "0-1 2-3 4-5",
    "0-1 0-2 0-3 0-4",
).map { layout -> layout.split(' ').map(Line::parse) }

/** The most the computer's move may take with pebbles on 7 points, in seconds (G-12). */
const val PEBBLE_TIME_TARGET: Double = 0.5

/**
 * One cell of the 7-point bench: [games] games between the careful beginner and a perfect
 * computer, [beginnerWins] of them won by the beginner, [lines] lines drawn in all.
 */
data class SevenPointCell(val beginnerFirst: Boolean, val holdsOut: Boolean, val games: Int, val beginnerWins: Int, val lines: Int) {
    val winShare: Double get() = 100.0 * beginnerWins / games
    val meanLines: Double get() = lines.toDouble() / games
}

/**
 * [games] 7-point games between the careful beginner (red) and the computer at k = 100%, holding
 * out when losing if [holdsOut]. One computer plays every game, as the app keeps one for the
 * session: the first game's first move solves 7 points, and the rest read memory.
 */
fun sevenPointCell(beginnerFirst: Boolean, holdsOut: Boolean, games: Int = 1000, seed: Long = 1): SevenPointCell {
    // The same seeds with the switch on or off, so both play the same beginner.
    val cellSeed = Computer.mix(seed, if (beginnerFirst) 0L else 1L)
    val computer = Computer(ComputerSettings(1.0, holdsOut = holdsOut), cellSeed)
    val beginner = Player.RED
    var wins = 0
    var lines = 0
    repeat(games) { game ->
        val random = Random(Computer.mix(cellSeed, game.toLong()))
        var state = GameSettings(points = 7, first = if (beginnerFirst) beginner else beginner.opponent).newGame()
        while (!state.isOver) {
            state = state.apply(if (state.toMove == beginner) beginnerMove(state, random) else computer.move(state)).state
        }
        if (state.winner == beginner) wins++
        lines += state.history.size
    }
    return SevenPointCell(beginnerFirst, holdsOut, games, wins, lines)
}

/**
 * The longest calls with [pebbles] on 7 points, in seconds: the computer's move ([firstMove],
 * [firstReply], [later]), and listing every best line ([everyBestLine]).
 */
data class PebbleTimes(val pebbles: List<Line>, val firstMove: Double, val firstReply: Double, val later: Double, val everyBestLine: Double) {
    /** The longest move: what decides how long the computer takes to answer. */
    val longestMove: Double get() = maxOf(firstMove, firstReply, later)
}

/**
 * How long a perfect computer takes with [pebbles] on 7 points. Its first move on the empty
 * board, and its first reply to every first line, each with a new computer, so each searches
 * from nothing. Then the longest of its later moves over [games] games against the careful
 * beginner, one computer for all of them. And the longest `bestLines` call, which lists every
 * best line, on the empty board and after every first line, again with a new computer each.
 */
fun pebbleTimes(pebbles: List<Line>, games: Int = 20, seed: Long = 1): PebbleTimes {
    val settings = GameSettings(points = 7, pebbles = pebbles)
    val perfect = ComputerSettings(1.0)
    val empty = settings.newGame()
    val replies = empty.safeLines(empty.toMove).map { empty.play(it) }
    val firstMove = timed { Computer(perfect, seed).move(empty) }
    val firstReply = replies.maxOf { state -> timed { Computer(perfect, seed).move(state) } }
    val everyBestLine = (listOf(empty) + replies).maxOf { state -> timed { Computer(perfect, seed).bestLines(state) } }
    val computer = Computer(perfect, seed)
    val random = Random(seed)
    var later = 0.0
    repeat(games) { game ->
        var state = settings.copy(first = if (game % 2 == 0) Player.RED else Player.BLUE).newGame()
        while (!state.isOver) {
            val action = if (state.toMove == Player.RED) {
                beginnerMove(state, random)
            } else {
                var chosen: Action? = null
                later = maxOf(later, timed { chosen = computer.move(state) })
                chosen!!
            }
            state = state.apply(action).state
        }
    }
    return PebbleTimes(pebbles, firstMove, firstReply, later, everyBestLine)
}

/**
 * `cli bench seven`: the computer on 7 points (G-12). The careful beginner against a perfect
 * computer, without and with holding out, and how long its moves take with pebbles.
 */
fun benchSeven(
    games: Int = 1000,
    seed: Long = 1,
    pebbleGames: Int = 20,
    layouts: List<List<Line>> = SEVEN_POINT_PEBBLE_LAYOUTS,
): String {
    val start = System.nanoTime()
    val cells = listOf(false, true).flatMap { holdsOut -> listOf(true, false).map { sevenPointCell(it, holdsOut, games, seed) } }
    val gameSeconds = (System.nanoTime() - start) / 1e9
    // Warm up the JIT on one layout, so the first layout's times are not mostly warm-up.
    pebbleTimes(layouts.first(), games = 2, seed = seed + 1)
    val times = layouts.map { pebbleTimes(it, pebbleGames, seed) }

    fun cell(c: SevenPointCell) = "%5.1f%% in %4.1f lines".format(c.winShare, c.meanLines)
    val second = cells.filter { !it.beginnerFirst }
    val lostMovingSecond = cells.filter { it.beginnerFirst }.sumOf { it.beginnerWins }
    val slowest = times.maxOf { it.longestMove }
    return buildString {
        appendLine("7 points: the careful beginner against the computer at k = 100%,")
        appendLine("${"%,d".format(games)} games per cell, seed $seed, one computer per cell. Beginner's wins, and the mean")
        appendLine("game length.")
        appendLine()
        appendLine("| Computer           | %-26s | %-26s |".format("Beginner moving first", "Beginner moving second"))
        appendLine("| ------------------ | ${"-".repeat(26)} | ${"-".repeat(26)} |")
        for (holdsOut in listOf(false, true)) {
            val pair = cells.filter { it.holdsOut == holdsOut }
            appendLine(
                "| %-18s | %-26s | %-26s |".format(
                    if (holdsOut) "Holds out" else "Doesn't hold out",
                    cell(pair.single { it.beginnerFirst }),
                    cell(pair.single { !it.beginnerFirst }),
                ),
            )
        }
        appendLine()
        appendLine(
            if (lostMovingSecond == 0) "Moving second, the computer never lost." else "Moving second, the computer LOST $lostMovingSecond game(s).",
        )
        appendLine(
            "Moving first and holding out, the beginner wins %.1f%% instead of %.1f%%.".format(
                second.single { it.holdsOut }.winShare,
                second.single { !it.holdsOut }.winShare,
            ),
        )
        appendLine("Time: ${"%.1f".format(gameSeconds)} s")
        appendLine()
        appendLine("The computer's move with pebbles, the longest, in ms. First move: a new computer, empty")
        appendLine("board. First reply: a new computer after each first line. Later: $pebbleGames games, one computer.")
        appendLine("Every best line: listing them all (bestLines), on the same positions as the first two.")
        appendLine()
        appendLine("| %-15s | First move | First reply | Later | Every best line |".format("Pebbles"))
        appendLine("| --------------- | ---------- | ----------- | ----- | --------------- |")
        for (t in times) {
            appendLine(
                "| %-15s | %10.0f | %11.0f | %5.0f | %15.0f |".format(
                    t.pebbles.joinToString(" "), t.firstMove * 1000, t.firstReply * 1000, t.later * 1000, t.everyBestLine * 1000,
                ),
            )
        }
        appendLine()
        val pass = if (slowest < PEBBLE_TIME_TARGET) "under" else "NOT under"
        append("The longest move took %.0f ms: %s the %.0f ms target.".format(slowest * 1000, pass, PEBBLE_TIME_TARGET * 1000))
    }
}

private fun timed(block: () -> Unit): Double {
    val start = System.nanoTime()
    block()
    return (System.nanoTime() - start) / 1e9
}

private fun GameState.play(line: Line): GameState = apply(Action.Draw(line)).state
