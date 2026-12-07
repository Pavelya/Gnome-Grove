package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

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

    /** G-12: on 7 points without pebbles, best lines come from the folded solver's values. */
    @Test
    fun onSevenPointsAPerfectComputerKeepsTheBestResult() {
        val random = Random(13)
        val folded = FoldedSolver(Board.of(7))
        // One computer for every position, as the app keeps one: its first move solves 7 points.
        val computer = Computer(perfect, 13)
        repeat(300) {
            val state = randomPosition(7, random, pebbles = false)
            val values = folded.lineValues(state)
            val best = folded.value(state).outcome
            val safe = state.safeLines(state.toMove)
            val expected = if (safe.isEmpty()) state.freeLines() else safe.filter { values.getValue(it).outcome == best }
            assertEquals(expected, computer.bestLines(state), "$state")
            val line = (computer.move(state) as Action.Draw).line
            assertTrue(line in expected, "$line in $state")
        }
    }

    /**
     * Decision 0006: with pebbles on 7 points the computer knows only win, loss or draw. Its move
     * stops at the first line that keeps the best result; bestLines lists them all.
     */
    @Test
    fun onSevenPointsWithPebblesAPerfectComputerKeepsTheBestResult() {
        val random = Random(14)
        val folded = FoldedSolver(Board.of(7))
        // Positions that draw are rare, so it takes until 20 of them are among those checked.
        var checked = 0
        var drawing = 0
        while (checked < 150 || drawing < 20) {
            // Late positions, so each new computer's search stays small, and up to 6 pebbles, so some draw.
            val state = randomPosition(7, random, pebbles = true, atLeast = 8, mostPebbles = 6)
            val best = folded.outcome(state.mask(state.toMove), state.mask(state.toMove.opponent), state.pebbles)
            if (checked >= 150 && best != Outcome.DRAW) continue
            checked++
            if (best == Outcome.DRAW) drawing++
            val outcomes = folded.lineOutcomes(state)
            val safe = state.safeLines(state.toMove)
            val expected = if (safe.isEmpty()) state.freeLines() else safe.filter { outcomes.getValue(it) == best }
            val computer = Computer(perfect, random.nextLong())
            assertEquals(expected, computer.bestLines(state), "$state")
            val line = (computer.move(state) as Action.Draw).line
            assertTrue(line in expected, "$line in $state")
        }
    }

    /** A winning computer with pebbles on 7 points picks every winning line, not only the first by index. */
    @Test
    fun withPebblesOnSevenPointsTheComputerVariesItsWinningLine() {
        // After 3-4 the computer, moving second, wins with 15 of its 17 safe lines.
        val state = GameSettings(points = 7, pebbles = lines("0-1 1-2 2-3")).newGame().play("3-4")
        val winning = Computer(perfect, 0).bestLines(state)
        assertEquals(15, winning.size)
        val computer = Computer(perfect, 0)
        val played = (0L until 60L).map { (Computer(perfect, it).move(state) as Action.Draw).line }.toSet()
        assertTrue(played.all { it in winning }, "$played")
        assertTrue(played.size >= 12, "Only ${played.size} of 15 winning lines in 60 games")
        assertEquals(computer.move(state), computer.move(state))
    }

    /** Decision 0011: a Pebble charm mid-game on 7 points doesn't stop a computer that holds out. */
    @Test
    fun aComputerThatHoldsOutPlaysOnAfterAPebbleOnSevenPoints() {
        for (seed in 0L until 3L) {
            val random = Random(seed)
            val computer = Computer(ComputerSettings(1.0, holdsOut = true), seed, holdOutTimeLimit = 1.2.seconds)
            var state = GameSettings(points = 7, charms = mapOf(Player.RED to listOf(Charm.PEBBLE))).newGame()
            var redTurns = 0
            while (!state.isOver) {
                val action = when {
                    state.toMove == Player.BLUE -> computer.move(state)
                    // The pebble lands on red's third turn, 4 lines into the game.
                    redTurns++ == 2 -> Action.Pebble(state.freeLines().random(random))
                    else -> carefulMove(state, random)
                }
                state = state.apply(action).state
            }
            assertEquals(1, state.pebbles.countOneBits())
            assertTrue(computer.winOrLossOnlyMoves <= 1, "${computer.winOrLossOnlyMoves} moves win or loss only")
        }
    }

    /** Decision 0011: with no time left to hold out, the computer plays as one that doesn't hold out. */
    @Test
    fun withATimeLimitOfZeroTheComputerPlaysWinOrLossOnly() {
        for (seed in 0L until 20L) {
            val state = pebbledPosition(seed, linesBefore = 2 + seed.toInt() % 8)
            val zero = Computer(ComputerSettings(1.0, holdsOut = true), seed, holdOutTimeLimit = Duration.ZERO)
            assertEquals(Computer(perfect, seed).move(state), zero.move(state), "$state")
            assertEquals(1, zero.winOrLossOnlyMoves)
        }
    }

    /** Decision 0011: with no time limit, the computer holds out after a pebble as on every other board. */
    @Test
    fun withNoTimeLimitTheComputerHoldsOutAfterAPebble() {
        var losing = 0
        var shorter = 0
        for (seed in 0L until 20L) {
            val state = pebbledPosition(seed, linesBefore = 6 + seed.toInt() % 6)
            val computer = Computer(ComputerSettings(1.0, holdsOut = true), seed)
            val values = FoldedSolver(Board.of(7)).lineValues(state)
            val expected = holdingOutLines(state, values)
            val random = Random(Computer.mix(seed, state.history.size.toLong())).also { it.nextDouble() }
            assertEquals(Action.Draw(expected.random(random)), computer.move(state), "$state")
            assertEquals(expected, computer.bestLines(state))
            assertEquals(0, computer.winOrLossOnlyMoves)
            val safe = state.safeLines(state.toMove)
            if (safe.isNotEmpty() && safe.none { values.getValue(it).outcome != Outcome.LOSS }) {
                losing++
                if (expected.size < safe.size) shorter++
            }
        }
        assertTrue(losing >= 3 && shorter >= 1, "Losing in $losing positions, a sooner loss in $shorter")
    }

    /**
     * Decision 0011: a search stopped by the time limit keeps what it valued, so the computer holds
     * out again once enough moves have searched, here the same move asked again and again.
     */
    @Test
    fun aStoppedSearchCarriesOnAtTheNextMove() {
        val state = pebbledPosition(1, linesBefore = 3)
        val computer = Computer(ComputerSettings(1.0, holdsOut = true), 1, holdOutTimeLimit = 20.milliseconds)
        var asks = 0
        while (true) {
            val before = computer.winOrLossOnlyMoves
            val move = computer.move(state)
            asks++
            if (computer.winOrLossOnlyMoves == before) {
                assertEquals(Computer(ComputerSettings(1.0, holdsOut = true), 1).move(state), move)
                break
            }
            assertTrue(asks < 1_000, "The search never finished")
        }
        assertTrue(asks > 1, "The search finished within 20 ms; pick an earlier position")
    }

    @Test
    fun aTimeLimitIsZeroOrMore() {
        assertFailsWith<IllegalArgumentException> { Computer(perfect, 0, holdOutTimeLimit = (-1).milliseconds) }
    }

    /** Decision 0005 on 7 points: losing, a computer that holds out puts the loss off as long as possible. */
    @Test
    fun onSevenPointsHoldingOutPutsTheLossOffAsLongAsPossible() {
        val random = Random(15)
        val folded = FoldedSolver(Board.of(7))
        val computer = Computer(ComputerSettings(1.0, holdsOut = true), 15)
        // Moving first, the computer is losing from the start: it holds out until the 19th line.
        val empty = GameSettings(points = 7).newGame()
        assertEquals(Value(Outcome.LOSS, 19), folded.value(empty))
        val opening = computer.bestLines(empty)
        assertTrue(opening.isNotEmpty() && opening.all { folded.lineValues(empty).getValue(it) == Value(Outcome.LOSS, 19) })
        var losing = 0
        var shorter = 0
        while (losing < 200) {
            val state = randomPosition(7, random, pebbles = false)
            val value = folded.value(state)
            if (value.outcome != Outcome.LOSS) continue
            losing++
            val values = folded.lineValues(state)
            val safe = state.safeLines(state.toMove)
            val expected = safe.filter { values.getValue(it) == value }.ifEmpty { state.freeLines() }
            if (expected.size < safe.size) shorter++
            assertEquals(expected, computer.bestLines(state), "$state")
        }
        assertTrue(shorter >= 10, "Only $shorter of 200 losing positions had a sooner loss")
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

    /** Computers that share a memory play every game as computers with their own memory do. */
    @Test
    fun aSharedMemoryChangesNoMove() {
        val memory = ComputerMemory()
        for (points in 4..7) {
            for (game in 0L until if (points == 7) 4L else 20L) {
                val settings = ComputerSettings(0.8, 0.4, holdsOut = game % 2 == 0L)
                val shared = Computer(settings, game, memory)
                val own = Computer(settings, game)
                val random = Random(game)
                var state = GameSettings(points = points, first = Player.entries.random(random), pebbles = if (points < 7 && game % 3 == 0L) lines("0-1") else emptyList()).newGame()
                while (!state.isOver) {
                    val action = if (state.toMove == Player.RED) shared.move(state) else carefulMove(state, random)
                    if (state.toMove == Player.RED) assertEquals(own.move(state), action, "$state")
                    state = state.apply(action).state
                }
            }
        }
    }

    /**
     * Decision 0007: one computer keeps one 6-point folded solver for its life. Across many
     * positions its best lines stay the plain solver's, losses held out to the same length.
     */
    @Test
    fun oneComputerPlaysSixPointsAsTheSolverAcrossManyPositions() {
        val random = Random(10)
        val solver = Solver(Board.of(6))
        val computer = Computer(ComputerSettings(1.0, holdsOut = true), 0)
        repeat(500) {
            val state = randomPosition(6, random, pebbles = false)
            val values = solver.lineValues(state)
            val safe = state.safeLines(state.toMove)
            val best = safe.map(values::getValue).reduceOrNull { a, b -> if (b.betterThan(a)) b else a }
            val expected = if (best == null) state.freeLines() else safe.filter { line ->
                val value = values.getValue(line)
                if (best.outcome == Outcome.LOSS) value == best else value.outcome == best.outcome
            }
            assertEquals(expected, computer.bestLines(state), "$state")
        }
    }

    /**
     * G-16: with pebbles on 6 points the computer plays from the folded solver. For the same seed
     * it draws every line the plain solver would have it draw, holding out or not, on each of
     * start-here's 7 pebble layouts.
     */
    @Test
    fun withPebblesOnSixPointsTheComputerPlaysAsThePlainSolverWould() {
        val board = Board.of(6)
        val memory = ComputerMemory()
        var moves = 0
        for (layout in SIX_POINT_PEBBLE_LAYOUTS) {
            val pebbles = lines(layout)
            val solver = Solver(board)
            for (game in 0L until 20L) {
                val settings = ComputerSettings(0.8, 0.4, holdsOut = game % 2 == 0L)
                val computer = Computer(settings, game, memory)
                val random = Random(game)
                var state = GameSettings(points = 6, first = Player.entries.random(random), pebbles = pebbles).newGame()
                while (!state.isOver) {
                    val action = if (state.toMove == Player.RED) computer.move(state) else carefulMove(state, random)
                    if (state.toMove == Player.RED) {
                        assertEquals(plainMove(solver, settings, game, state), action, "$layout: $state")
                        moves++
                    }
                    state = state.apply(action).state
                }
            }
        }
        assertTrue(moves > 500, "Only $moves moves checked")
    }

    /** The computer's move as it was with the plain solver: the same seed, the same dial, the same best lines. */
    private fun plainMove(solver: Solver, settings: ComputerSettings, seed: Long, state: GameState): Action {
        val random = Random(Computer.mix(seed, state.history.size.toLong()))
        val safe = state.safeLines(state.toMove)
        if (random.nextDouble() >= settings.shareAt(state)) return Action.Draw(safe.ifEmpty { state.freeLines() }.random(random))
        if (safe.isEmpty()) return Action.Draw(state.freeLines().random(random))
        val values = solver.lineValues(state)
        val best = safe.map(values::getValue).reduce { a, b -> if (b.betterThan(a)) b else a }
        val lines = safe.filter { line ->
            val value = values.getValue(line)
            if (best.outcome == Outcome.LOSS && settings.holdsOut) value == best else value.outcome == best.outcome
        }
        return Action.Draw(lines.random(random))
    }

    /**
     * A position from a game of random safe lines on [points] points, with 1 to [mostPebbles]
     * pebbles if asked, after at least [atLeast] lines.
     */
    private fun randomPosition(points: Int, random: Random, pebbles: Boolean, atLeast: Int = 0, mostPebbles: Int = 2): GameState {
        val board = Board.of(points)
        while (true) {
            val blocked = if (pebbles) board.lines.shuffled(random).take(1 + random.nextInt(mostPebbles)) else emptyList()
            var state = GameSettings(points = points, first = Player.entries.random(random), pebbles = blocked).newGame()
            repeat(atLeast + random.nextInt(board.lineCount - atLeast)) {
                if (!state.isOver) state = state.apply(carefulMove(state, random)).state
            }
            if (!state.isOver) return state
        }
    }

    /**
     * A 7-point position after red, holding a Pebble, puts a pebble on a random free path, from a
     * game of careful random lines after [linesBefore] lines. Blue, the computer, is to move.
     */
    private fun pebbledPosition(seed: Long, linesBefore: Int): GameState {
        val random = Random(Computer.mix(seed, 11))
        while (true) {
            var state = GameSettings(
                points = 7,
                first = if (linesBefore % 2 == 0) Player.RED else Player.BLUE,
                charms = mapOf(Player.RED to listOf(Charm.PEBBLE)),
            ).newGame()
            repeat(linesBefore) { if (!state.isOver) state = state.apply(carefulMove(state, random)).state }
            if (state.isOver || state.freeLines().size < 2) continue
            check(state.toMove == Player.RED)
            state = state.apply(Action.Pebble(state.freeLines().random(random))).state
            if (!state.isOver) return state
        }
    }

    // The holding-out best lines from every free line's value, as the computer picks them.
    private fun holdingOutLines(state: GameState, values: Map<Line, Value>): List<Line> {
        val safe = state.safeLines(state.toMove).ifEmpty { return state.freeLines() }
        val best = safe.map(values::getValue).reduce { a, b -> if (b.betterThan(a)) b else a }
        return safe.filter { line ->
            val value = values.getValue(line)
            if (best.outcome == Outcome.LOSS) value == best else value.outcome == best.outcome
        }
    }

    private fun carefulMove(state: GameState, random: Random): Action =
        Action.Draw(state.safeLines(state.toMove).ifEmpty { state.freeLines() }.random(random))
}
