package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The measured facts on start-here, and what a value means. */
class SolverTest {
    private fun start(points: Int, first: Player = Player.RED) = GameSettings(points = points, first = first).newGame()

    @Test
    fun fivePointsIsADraw() {
        val search = OutcomeSearch(Board.of(5))
        assertEquals(Outcome.DRAW, search.fromEmpty())
        assertEquals(10_758, search.positionsSearched)
        assertEquals(Value(Outcome.DRAW, 10), Solver(Board.of(5)).value(start(5)))
    }

    @Test
    fun sixPointsIsASecondPlayerWin() {
        val search = OutcomeSearch(Board.of(6))
        assertEquals(Outcome.LOSS, search.fromEmpty())
        assertEquals(112_096, search.positionsSearched)
    }

    /** The full search values every position both sides can reach without closing their own triangle. */
    @Test
    fun sixPointsHas1350022ReachablePositions() {
        val solver = Solver(Board.of(6))
        assertEquals(Outcome.LOSS, solver.value(start(6)).outcome)
        assertEquals(1_350_022, solver.positionsSearched)
    }

    @Test
    fun fourPointsIsADraw() {
        assertEquals(Outcome.DRAW, OutcomeSearch(Board.of(4)).fromEmpty())
        assertEquals(Value(Outcome.DRAW, 6), Solver(Board.of(4)).value(start(4)))
    }

    @Test
    fun aMoverWithNoSafeLineLosesWithItsNextLine() {
        // On 4 points red owns 0-1 0-2 1-3 2-3 and blue owns 0-3. Only 1-2 is free, and it closes red's 0-1-2.
        val board = Board.of(4)
        val red = board.maskOf(lines("0-1 0-2 1-3 2-3"))
        val blue = board.maskOf(lines("0-3"))
        assertEquals(Value(Outcome.LOSS, 1), Solver(board).value(red, blue))
    }

    @Test
    fun aWinnerEndsTheGameAsSoonAsItCan() {
        // Blue to move on 4 points, against red's 0-1 0-2 1-3 2-3. Only 0-3 and 1-2 are free, and
        // either one closes a red triangle. Whichever blue draws, red must draw the other.
        val board = Board.of(4)
        val red = board.maskOf(lines("0-1 0-2 1-3 2-3"))
        assertEquals(Value(Outcome.WIN, 2), Solver(board).value(0, red))
    }

    /** Both sides playing [Solver.bestLines] end the game with the outcome and after the lines the value promised. */
    @Test
    fun perfectPlayKeepsTheValuesPromise() {
        val random = Random(2)
        for (points in 4..6) {
            val solver = Solver(Board.of(points))
            repeat(200) {
                val state = randomSafePosition(points, random)
                if (state.isOver) return@repeat
                val value = solver.value(state)
                var game = state
                var lines = 0
                while (!game.isOver) {
                    game = game.apply(Action.Draw(solver.bestLines(game).random(random))).state
                    lines++
                }
                assertEquals(value.linesToEnd, lines, "$state")
                val expected = when (value.outcome) {
                    Outcome.WIN -> state.toMove
                    Outcome.LOSS -> state.toMove.opponent
                    Outcome.DRAW -> null
                }
                assertEquals(expected, game.winner, "$state")
            }
        }
    }

    /** A line's value is the value of the position after it, seen from the other side. */
    @Test
    fun lineValuesAgreeWithTheValueAfterTheLine() {
        val random = Random(3)
        val solver = Solver(Board.of(6))
        repeat(200) {
            val state = randomSafePosition(6, random)
            if (state.isOver) return@repeat
            val values = solver.lineValues(state)
            assertEquals(state.freeLines().toSet(), values.keys)
            for ((line, value) in values) {
                val after = state.apply(Action.Draw(line)).state
                if (after.isOver) {
                    assertEquals(Value(Outcome.LOSS, 1), value)
                } else {
                    val next = solver.value(after)
                    assertEquals(Value(next.outcome.flipped, next.linesToEnd + 1), value)
                }
            }
            assertEquals(solver.value(state), values.getValue(solver.bestLines(state).first()))
        }
    }

    @Test
    fun pebblesCanTurnSixPointsIntoADraw() {
        // Three pebbles not touching: start-here's table says perfect play draws.
        val settings = GameSettings(points = 6, pebbles = lines("0-1 2-3 4-5"))
        assertEquals(Outcome.DRAW, Solver(Board.of(6)).value(settings.newGame()).outcome)
        // One pebble: the second player still wins.
        val one = GameSettings(points = 6, pebbles = lines("0-1"))
        assertEquals(Outcome.LOSS, Solver(Board.of(6)).value(one.newGame()).outcome)
    }

    @Test
    fun aPositionWithATriangleIsRefused() {
        val board = Board.of(5)
        assertFailsWith<IllegalArgumentException> { Solver(board).value(board.maskOf(lines("0-1 0-2 1-2")), 0) }
        assertFailsWith<IllegalArgumentException> { Solver(board).value(1, 1) }
    }
}

/** A position reached by both sides drawing random safe lines, between 0 and 12 of them. */
fun randomSafePosition(points: Int, random: Random): GameState {
    var state = GameSettings(points = points, first = Player.entries.random(random)).newGame()
    repeat(random.nextInt(13)) {
        if (state.isOver) return state
        val safe = state.safeLines(state.toMove)
        if (safe.isEmpty()) return state
        state = state.apply(Action.Draw(safe.random(random))).state
    }
    return state
}
