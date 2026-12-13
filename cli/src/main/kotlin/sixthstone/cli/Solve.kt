package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.FoldedSolver
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Line
import sixthstone.engine.Outcome
import sixthstone.engine.OutcomeSearch
import sixthstone.engine.Solver
import kotlin.random.Random

/** The boards `cli solve` takes. */
val SOLVABLE_POINTS: IntRange = 4..7

/**
 * `cli solve <points> [--pebbles 0-1,0-2]`: who wins with perfect play, and what it took to find
 * out. Every search that fits in memory runs: the reference search and the full search on 4 to 6
 * points, and on every board the same two searches with the relabellings of the points folded
 * into one, the folded win-or-loss-only search trying the most promising lines first. On 7 points
 * the full search fits only folded (decision 0006).
 */
fun solve(points: Int, pebbles: List<Line> = emptyList()): String {
    require(points in SOLVABLE_POINTS) { "solve takes 4 to 7 points, not $points" }
    val board = Board.of(points)
    val pebbleMask = board.maskOf(pebbles)
    val folded = FoldedSolver(board)
    val (value, foldedSeconds) = timed { folded.value(0, 0, pebbleMask) }
    // A solver of its own: the outcome search takes what a value search has valued.
    val foldedOutcomes = FoldedSolver(board)
    val (_, foldedOutcomeSeconds) = timed { foldedOutcomes.outcome(0, 0, pebbleMask) }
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
    lines += "Win or loss only, relabellings folded, best first: ${count(foldedOutcomes.outcomePositions)} positions, ${seconds(foldedOutcomeSeconds)}"
    val unfolded = if (pebbles.isEmpty()) " (${count(folded.unfoldedValuePositions())} before folding)" else ""
    lines += "Full search, relabellings folded:                  ${count(folded.valuePositions)} positions$unfolded, ${seconds(foldedSeconds)}"
    return lines.joinToString("\n")
}

/**
 * `cli table 7`: the two ways the computer could get 7-point values (decision 0006). A table of
 * every position: how many positions, how long valuing them takes, the file's
 * size and a lookup. Or a search during play, as the computer does: how long its moves take with
 * a new folded solver for each of [games] games against a careful beginner.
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
    // A header of 8 bytes, then for each position a 6-byte key (7 points' keys have 42 bits) and
    // a 1-byte value.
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
        |A table of every 7-point position without pebbles:
        |  Positions:     ${count(entries)}, one for each set of 5,040 relabellings
        |  Valuing them:  ${seconds(valueSeconds)}
        |  File size:     ${count(fileBytes)} bytes, with 6-byte keys
        |  Lookup time:   ${"%.1f".format(lookupSeconds / lookups * 1e6)} µs on average, from memory (${count(lookups)} positions from random games)
    """.trimMargin()
}

/**
 * The 7 pebble layouts on 6 points that start-here's "Pebbles and draws" measures: 1 pebble, 2
 * sharing a point, 2 not touching, 3 at one point, in a path, in a triangle, not touching.
 */
val SIX_POINT_PEBBLE_LAYOUTS: List<List<Line>> = listOf(
    "0-1",
    "0-1 0-2",
    "0-1 2-3",
    "0-1 0-2 0-3",
    "0-1 1-2 2-3",
    "0-1 1-2 0-2",
    "0-1 2-3 4-5",
).map { layout -> layout.split(' ').map(Line::parse) }

/**
 * `cli table 6`: what searching 6 points during play costs (decision 0007). How long the
 * computer's moves take with a new folded solver for each of [games] games against a careful
 * beginner, how many positions it keeps, and how long valuing every position takes. Then, for
 * each pebble layout, the computer's first move with the folded search it uses, beside the plain
 * search, to compare.
 */
fun measureSixPoints(games: Int = 200): String {
    val board = Board.of(6)
    val settings = GameSettings(points = 6)

    // Searching during play. The first move in a new process includes the JIT's warm-up.
    val (_, coldSeconds) = timed { FoldedSolver(board).lineValues(settings.newGame()) }
    val random = Random(6)
    val first = mutableListOf<Double>()
    val second = mutableListOf<Double>()
    val later = mutableListOf<Double>()
    val kept = mutableListOf<Int>()
    repeat(games) { game ->
        val solver = FoldedSolver(board)
        val computerFirst = game % 2 == 0
        var state = settings.newGame()
        var computerMoves = 0
        while (!state.isOver) {
            val computersTurn = (state.history.size % 2 == 0) == computerFirst
            val line = if (computersTurn) {
                val (values, seconds) = timed { solver.lineValues(state) }
                when {
                    computerMoves > 0 -> later
                    computerFirst -> first
                    else -> second
                } += seconds
                computerMoves++
                val best = values.values.reduce { a, b -> if (b.betterThan(a)) b else a }
                values.filterValues { it == best }.keys.random(random)
            } else {
                state.safeLines(state.toMove).ifEmpty { state.freeLines() }.random(random)
            }
            state = state.apply(Action.Draw(line)).state
        }
        kept += solver.valuePositions
    }
    val (everyPosition, everySeconds) = timed { FoldedSolver(board).valueEveryPosition() }

    // Pebbles: the plain search against the folded one, each new, the computer first.
    // One pass to warm up the JIT, then the timed pass.
    fun pebbleRow(pebbles: List<Line>): String {
        val start = GameSettings(points = 6, pebbles = pebbles).newGame()
        val plain = Solver(board)
        val folded = FoldedSolver(board)
        val (_, plainSeconds) = timed { plain.lineValues(start) }
        val (_, foldedSeconds) = timed { folded.lineValues(start) }
        val outcome = plain.value(start).outcome
        return "  %-12s %-29s %-19s %s".format(
            pebbles.joinToString(" "),
            "${count(plain.positionsSearched)} positions, ${millis(plainSeconds)}",
            resultText(outcome).removePrefix("the ").removePrefix("a "),
            "${count(folded.valuePositions)} positions, ${millis(foldedSeconds)}",
        )
    }
    SIX_POINT_PEBBLE_LAYOUTS.forEach(::pebbleRow)
    val pebbleRows = SIX_POINT_PEBBLE_LAYOUTS.map(::pebbleRow)

    return """
        |Searching during play, with the relabellings folded (a new solver for each game):
        |  First move in a new process:  ${millis(coldSeconds)} (the computer moves first; includes the JIT's warm-up)
        |  First move, computer first:   ${spread(first)} over ${first.size} games
        |  First move, computer second:  ${spread(second)} over ${second.size} games
        |  Every later move:             ${spreadMicros(later)} over ${later.size} moves
        |  Positions kept after a game:  mean ${count(kept.average().toInt())}, largest ${count(kept.max())}
        |  Valuing every position:       ${count(everyPosition)} positions, ${millis(everySeconds)}
        |With pebbles, the computer's first move on the empty board, each search new. The computer
        |uses the folded search; the plain one is there to compare:
        |  Pebbles      Plain search                  Result              Folded search
        |${pebbleRows.joinToString("\n|")}
    """.trimMargin()
}

/** Mean and largest of [times], in milliseconds. */
private fun spread(times: List<Double>): String =
    "mean ${millis(times.average())}, largest ${millis(times.max())}"

/** Mean and largest of [times], in microseconds. */
private fun spreadMicros(times: List<Double>): String =
    "mean ${"%,.0f µs".format(times.average() * 1e6)}, largest ${"%,.0f µs".format(times.max() * 1e6)}"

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
