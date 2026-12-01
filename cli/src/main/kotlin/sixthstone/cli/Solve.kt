package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.FoldedSolver
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Line
import sixthstone.engine.Outcome
import sixthstone.engine.OutcomeSearch
import sixthstone.engine.SixPointTable
import sixthstone.engine.Solver
import kotlin.random.Random

/** The boards `cli solve` takes. */
val SOLVABLE_POINTS: IntRange = 4..7

/**
 * `cli solve <points> [--pebbles 0-1,0-2]`: who wins with perfect play, and what it took to find
 * out. Every search that fits in memory runs: the reference search and the full search on 4 to 6
 * points, and on every board the same two searches with the relabellings of the points folded
 * into one. On 7 points the full search fits only folded (decision 0006).
 */
fun solve(points: Int, pebbles: List<Line> = emptyList()): String {
    require(points in SOLVABLE_POINTS) { "solve takes 4 to 7 points, not $points" }
    val board = Board.of(points)
    val pebbleMask = board.maskOf(pebbles)
    val folded = FoldedSolver(board)
    val (value, foldedSeconds) = timed { folded.value(0, 0, pebbleMask) }
    val (_, foldedOutcomeSeconds) = timed { folded.outcome(0, 0, pebbleMask) }
    val on = if (pebbles.isEmpty()) "" else " with pebbles on ${pebbles.joinToString(" ")}"
    val lines = mutableListOf(
        "$points points, ${board.lineCount} lines$on: ${resultText(value.outcome)} with perfect play (for the first player: $value lines)",
    )
    if (points <= 6 || pebbles.isEmpty()) {
        val reference = OutcomeSearch(board)
        val (_, seconds) = timed { reference.outcome(0, 0, pebbleMask) }
        lines += "Reference search, stops at the first winning line: ${count(reference.positionsSearched)} positions, ${seconds(seconds)}"
    }
    if (points <= 6) {
        val solver = Solver(board)
        val (_, seconds) = timed { solver.value(0, 0, pebbleMask) }
        lines += "Full search, every value with lines to the end:    ${count(solver.positionsSearched)} positions, ${seconds(seconds)}"
    }
    lines += "Reference search, relabellings folded:             ${count(folded.outcomePositions)} positions, ${seconds(foldedOutcomeSeconds)}"
    val unfolded = if (pebbles.isEmpty()) " (${count(folded.unfoldedValuePositions())} before folding)" else ""
    lines += "Full search, relabellings folded:                  ${count(folded.valuePositions)} positions$unfolded, ${seconds(foldedSeconds)}"
    return lines.joinToString("\n")
}

/** `cli table`: the 6-point table's size, load time and lookup time on this machine. */
fun measureTable(lookups: Int = 100_000): String {
    val bytes = SixPointTable::class.java.getResourceAsStream(SixPointTable.RESOURCE)!!.use { it.readBytes() }.size
    val (table, firstLoad) = timed { SixPointTable.load() }
    val loads = 20
    val (_, laterLoads) = timed { repeat(loads) { SixPointTable.load() } }

    val random = Random(1)
    val positions = List(lookups) { randomPosition(random) }
    positions.take(10_000).forEach { table.value(it) } // Warm up the JIT before timing.
    var wins = 0
    val (_, lookupSeconds) = timed { for (state in positions) if (table.value(state).outcome == Outcome.WIN) wins++ }

    return """
        |6-point table: ${"%,d".format(table.size)} positions, one for each set of 720 relabellings
        |File size:   ${"%,d".format(bytes)} bytes
        |Load time:   ${millis(firstLoad)} the first time, ${millis(laterLoads / loads)} on average after that ($loads loads)
        |Lookup time: ${"%.1f".format(lookupSeconds / lookups * 1e6)} µs on average (${"%,d".format(lookups)} positions from random games)
    """.trimMargin()
}

/**
 * `cli table 7`: the two ways the computer could get 7-point values (decision 0006). A table of
 * every position, as on 6 points: how many positions, how long valuing them takes, the file's
 * size and a lookup. Or a search during play: how long the computer's moves take with a new
 * folded solver for each of [games] games against a careful beginner.
 */
fun measureSevenPoints(games: Int = 200, lookups: Int = 100_000): String {
    val board = Board.of(7)
    val settings = GameSettings(points = 7)

    // Searching during play. The first move in a new process includes the JIT's warm-up.
    val (_, coldSeconds) = timed { FoldedSolver(board).bestLines(settings.newGame()) }
    val random = Random(7)
    val first = mutableListOf<Double>()
    val second = mutableListOf<Double>()
    val later = mutableListOf<Double>()
    repeat(games) { game ->
        val solver = FoldedSolver(board)
        val computerFirst = game % 2 == 0
        var state = settings.newGame()
        var computerMoves = 0
        while (!state.isOver) {
            val computersTurn = (state.history.size % 2 == 0) == computerFirst
            val line = if (computersTurn) {
                val (best, seconds) = timed { solver.bestLines(state) }
                when {
                    computerMoves > 0 -> later
                    computerFirst -> first
                    else -> second
                } += seconds
                computerMoves++
                best.random(random)
            } else {
                state.safeLines(state.toMove).ifEmpty { state.freeLines() }.random(random)
            }
            state = state.apply(Action.Draw(line)).state
        }
    }

    // A table of every position without pebbles.
    val tableSolver = FoldedSolver(board)
    val (entries, valueSeconds) = timed { tableSolver.valueEveryPosition() }
    // The 6-point table's format with 6-byte keys: 7 points' keys have 42 bits.
    val fileBytes = 8L + entries * 7L
    val positions = List(lookups) { randomPosition(random, 7) }
    positions.take(10_000).forEach { tableSolver.value(it) } // Warm up the JIT before timing.
    val (_, lookupSeconds) = timed { for (state in positions) tableSolver.value(state) }

    return """
        |Searching during play, with the relabellings folded (a new solver for each game):
        |  First move in a new process:  ${millis(coldSeconds)} (the computer moves first; includes the JIT's warm-up)
        |  First move, computer first:   ${spread(first)} over ${first.size} games
        |  First move, computer second:  ${spread(second)} over ${second.size} games
        |  Every later move:             ${spread(later)} over ${later.size} moves
        |A table of every 7-point position without pebbles, as the 6-point table:
        |  Positions:     ${count(entries)}, one for each set of 5,040 relabellings
        |  Valuing them:  ${seconds(valueSeconds)}
        |  File size:     ${count(fileBytes)} bytes, with 6-byte keys
        |  Lookup time:   ${"%.1f".format(lookupSeconds / lookups * 1e6)} µs on average, from memory (${count(lookups)} positions from random games)
    """.trimMargin()
}

/** Mean and largest of [times], in milliseconds. */
private fun spread(times: List<Double>): String =
    "mean ${millis(times.average())}, largest ${millis(times.max())}"

/** A position from a game on [points] points where both sides drew random safe lines. */
private fun randomPosition(random: Random, points: Int = 6): GameState {
    while (true) {
        var state = GameSettings(points = points).newGame()
        repeat(random.nextInt(if (points == 6) 13 else 17)) {
            val safe = state.safeLines(state.toMove)
            if (safe.isNotEmpty()) state = state.apply(Action.Draw(safe.random(random))).state
        }
        if (!state.isOver) return state
    }
}

private fun <T> timed(block: () -> T): Pair<T, Double> {
    val start = System.nanoTime()
    val result = block()
    return result to (System.nanoTime() - start) / 1e9
}

private fun count(n: Number): String = "%,d".format(n)

private fun seconds(s: Double): String = "%.2f s".format(s)

private fun millis(s: Double): String = "%.1f ms".format(s * 1000)

private fun resultText(outcome: Outcome): String = when (outcome) {
    Outcome.WIN -> "the first player wins"
    Outcome.LOSS -> "the second player wins"
    Outcome.DRAW -> "a draw"
}
