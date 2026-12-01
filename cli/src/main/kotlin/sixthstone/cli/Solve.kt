package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Outcome
import sixthstone.engine.OutcomeSearch
import sixthstone.engine.SixPointTable
import sixthstone.engine.Solver
import kotlin.random.Random

/** The boards `cli solve` takes. 7 points is G-04's question. */
val SOLVABLE_POINTS: IntRange = 4..6

/** `cli solve <points>`: who wins the empty board with perfect play, and what it took to find out. */
fun solve(points: Int): String {
    require(points in SOLVABLE_POINTS) { "solve takes 4 to 6 points, not $points" }
    val board = Board.of(points)
    val reference = OutcomeSearch(board)
    val (outcome, referenceSeconds) = timed { reference.fromEmpty() }
    val solver = Solver(board)
    val (value, solverSeconds) = timed { solver.value(0, 0) }
    val result = when (outcome) {
        Outcome.WIN -> "the first player wins"
        Outcome.LOSS -> "the second player wins"
        Outcome.DRAW -> "a draw"
    }
    return """
        |$points points, ${board.lineCount} lines: $result with perfect play (for the first player: $value lines)
        |Reference search, stops at the first winning line: ${"%,d".format(reference.positionsSearched)} positions, ${seconds(referenceSeconds)}
        |Full search, every value with lines to the end:    ${"%,d".format(solver.positionsSearched)} positions, ${seconds(solverSeconds)}
    """.trimMargin()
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

/** A 6-point position from a game where both sides drew random safe lines. */
private fun randomPosition(random: Random): GameState {
    while (true) {
        var state = GameSettings(points = 6).newGame()
        repeat(random.nextInt(13)) {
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

private fun seconds(s: Double): String = "%.2f s".format(s)

private fun millis(s: Double): String = "%.1f ms".format(s * 1000)
