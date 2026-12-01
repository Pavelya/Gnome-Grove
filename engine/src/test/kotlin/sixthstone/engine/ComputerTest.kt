package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ComputerTest {
    private val perfect = ComputerSettings(1.0)
    private val careless = ComputerSettings(0.0)

    @Test
    fun sharesRunFromZeroToOne() {
        assertFailsWith<IllegalArgumentException> { ComputerSettings(1.5) }
        assertFailsWith<IllegalArgumentException> { ComputerSettings(0.5, -0.1) }
        assertEquals(0.3, ComputerSettings(0.3).earlyBestMoveShare)
    }

    @Test
    fun theEarlyShareCoversTheFirstThirdOfTheGame() {
        val settings = ComputerSettings(bestMoveShare = 0.9, earlyBestMoveShare = 0.2)
        var state = GameSettings(points = 6).newGame()
        val moves = lines("0-1 2-3 0-2 4-5 1-3 0-4")
        for ((turn, line) in moves.withIndex()) {
            // 15 free lines at the start: turns 0 to 4 are the first third.
            assertEquals(if (turn < 5) 0.2 else 0.9, settings.shareAt(state), "turn $turn")
            state = state.apply(Action.Draw(line)).state
        }
    }

    @Test
    fun theFirstThirdCountsOnlyTheLinesFreeAtTheStart() {
        // 9 lines drawn or blocked before the game: 6 free, so only the first 2 turns are early.
        val settings = ComputerSettings(bestMoveShare = 1.0, earlyBestMoveShare = 0.0)
        val start = GameSettings(
            points = 6,
            lines = mapOf(Player.RED to lines("0-1 2-3 4-5 0-3"), Player.BLUE to lines("0-2 1-3 2-4 3-5")),
            pebbles = lines("1-5"),
        ).newGame()
        assertEquals(0.0, settings.shareAt(start))
        assertEquals(0.0, settings.shareAt(start.play("0-4")))
        assertEquals(1.0, settings.shareAt(start.play("0-4 0-5")))
    }

    @Test
    fun aPerfectComputerKeepsTheBestResult() {
        val random = Random(3)
        for (points in 4..6) {
            val solver = Solver(Board.of(points))
            repeat(300) {
                val state = randomPosition(points, random, pebbles = it % 3 == 0)
                val line = (Computer(perfect, random.nextLong()).move(state) as Action.Draw).line
                if (state.safeLines(state.toMove).isNotEmpty()) {
                    assertTrue(!state.closesTriangle(state.toMove, line), "$line closes a triangle in $state")
                }
                assertEquals(solver.value(state).outcome, solver.lineValues(state).getValue(line).outcome, "$line in $state")
            }
        }
    }

    @Test
    fun bestLinesAreEverySafeLineWithTheBestResult() {
        val random = Random(4)
        val solver = Solver(Board.of(6))
        val computer = Computer(perfect, 0)
        repeat(300) {
            val state = randomPosition(6, random, pebbles = it % 2 == 0)
            val best = solver.value(state).outcome
            val safe = state.safeLines(state.toMove)
            val expected = if (safe.isEmpty()) state.freeLines() else safe.filter { solver.lineValues(state).getValue(it).outcome == best }
            assertEquals(expected, computer.bestLines(state), "$state")
        }
    }

    @Test
    fun holdingOutIsOffByDefault() {
        assertEquals(false, ComputerSettings(0.5).holdsOut)
        assertEquals(true, ComputerSettings(0.5, holdsOut = true).holdsOut)
    }

    /** Decision 0005: losing, a computer that holds out draws only lines that put the loss off as long as possible. */
    @Test
    fun holdingOutPutsTheLossOffAsLongAsPossible() {
        val random = Random(11)
        val holdsOut = ComputerSettings(1.0, holdsOut = true)
        // Few losing positions on 5 points have a line that loses sooner, so it takes more of them.
        for ((points, count) in listOf(5 to 1000, 6 to 200)) {
            for (pebbles in listOf(false, true)) {
                val solver = Solver(Board.of(points))
                var losing = 0
                var shorter = 0
                while (losing < count) {
                    val state = randomPosition(points, random, pebbles)
                    val value = solver.value(state)
                    if (value.outcome != Outcome.LOSS) continue
                    losing++
                    val lineValues = solver.lineValues(state)
                    val safe = state.safeLines(state.toMove)
                    val expected = safe.filter { lineValues.getValue(it) == value }.ifEmpty { state.freeLines() }
                    if (expected.size < safe.size) shorter++
                    // A new computer each time: one that kept every pebble layout's positions would fill the test's memory.
                    val computer = Computer(holdsOut, random.nextLong())
                    assertEquals(expected, computer.bestLines(state), "$state")
                    val line = (computer.move(state) as Action.Draw).line
                    assertEquals(value, lineValues.getValue(line), "$line in $state")
                }
                // Some of these positions have safe lines that lose sooner, so the test can fail.
                assertTrue(shorter >= 10, "Only $shorter of $count losing positions on $points points (pebbles: $pebbles) had a sooner loss")
            }
        }
    }

    @Test
    fun holdingOutChangesNothingWhenWinningOrDrawing() {
        val random = Random(12)
        val plain = Computer(perfect, 0)
        val holdsOut = Computer(ComputerSettings(1.0, holdsOut = true), 0)
        for (points in listOf(5, 6)) {
            val solver = Solver(Board.of(points))
            var checked = 0
            while (checked < 200) {
                val state = randomPosition(points, random, pebbles = checked % 2 == 0)
                if (solver.value(state).outcome == Outcome.LOSS) continue
                checked++
                assertEquals(plain.bestLines(state), holdsOut.bestLines(state), "$state")
            }
        }
    }

    @Test
    fun aCarelessComputerClosesItsTriangleOnlyWhenItMust() {
        val random = Random(5)
        repeat(500) {
            val state = randomPosition(6, random, pebbles = false)
            val line = (Computer(careless, random.nextLong()).move(state) as Action.Draw).line
            val mustClose = state.safeLines(state.toMove).isEmpty()
            assertEquals(mustClose, state.closesTriangle(state.toMove, line), "$line in $state")
        }
    }

    @Test
    fun aPerfectComputerMovingSecondNeverLosesOnSixPoints() {
        val random = Random(6)
        repeat(300) { game ->
            val computer = Computer(perfect, game.toLong())
            var state = GameSettings(points = 6, first = Player.RED).newGame()
            while (!state.isOver) {
                state = state.apply(
                    if (state.toMove == Player.BLUE) computer.move(state) else carefulMove(state, random),
                ).state
            }
            assertEquals(Player.BLUE, state.winner, GameRecord.of(GameSettings(points = 6), state).toText())
        }
    }

    @Test
    fun aPerfectComputerNeverLosesOnFivePoints() {
        val random = Random(7)
        repeat(200) { game ->
            val computer = Computer(perfect, game.toLong())
            val first = if (game % 2 == 0) Player.RED else Player.BLUE
            var state = GameSettings(points = 5, first = first).newGame()
            while (!state.isOver) {
                state = state.apply(
                    if (state.toMove == Player.BLUE) computer.move(state) else carefulMove(state, random),
                ).state
            }
            assertTrue(state.winner != Player.RED, "${state.history}")
        }
    }

    @Test
    fun onSevenPointsTheComputerDrawsARandomSafeLine() {
        val computer = Computer(perfect, 8)
        val state = GameSettings(points = 7).newGame().play("0-1 2-3 0-2 4-5")
        assertNull(computer.bestLines(state))
        val line = (computer.move(state) as Action.Draw).line
        assertTrue(line in state.safeLines(state.toMove))
    }

    @Test
    fun theSameSeedGivesTheSameGame() {
        for (points in listOf(5, 6, 7)) {
            fun game(seed: Long): String {
                val red = Computer(ComputerSettings(0.5, 0.2), seed)
                val blue = Computer(ComputerSettings(0.8), seed + 1)
                val settings = GameSettings(points = points, seed = seed)
                var state = settings.newGame()
                while (!state.isOver) state = state.apply((if (state.toMove == Player.RED) red else blue).move(state)).state
                return GameRecord.of(settings, state).toText()
            }
            assertEquals(game(42), game(42))
            assertNotEquals(game(42), game(43))
        }
    }

    @Test
    fun askingTwiceGivesTheSameAnswer() {
        val computer = Computer(ComputerSettings(0.5), 9)
        val state = GameSettings(points = 6).newGame().play("0-1 2-3")
        assertEquals(computer.move(state), computer.move(state))
        assertEquals(computer.move(state), Computer(ComputerSettings(0.5), 9).move(state))
    }

    @Test
    fun theTableValuesLinesAsTheSolverDoes() {
        val random = Random(10)
        val table = SixPointTable.load()
        val solver = Solver(Board.of(6))
        repeat(500) {
            val state = randomPosition(6, random, pebbles = false)
            assertEquals(solver.lineValues(state), table.lineValues(state), "$state")
        }
    }

    /** A position from a game of random safe lines on [points] points, with a pebble or two if asked. */
    private fun randomPosition(points: Int, random: Random, pebbles: Boolean): GameState {
        val board = Board.of(points)
        while (true) {
            val blocked = if (pebbles) board.lines.shuffled(random).take(1 + random.nextInt(2)) else emptyList()
            var state = GameSettings(points = points, first = Player.entries.random(random), pebbles = blocked).newGame()
            repeat(random.nextInt(board.lineCount)) {
                if (!state.isOver) state = state.apply(carefulMove(state, random)).state
            }
            if (!state.isOver) return state
        }
    }

    private fun carefulMove(state: GameState, random: Random): Action =
        Action.Draw(state.safeLines(state.toMove).ifEmpty { state.freeLines() }.random(random))
}
