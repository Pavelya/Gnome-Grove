package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** Folding the relabellings, and the 7-point facts in decision 0006. */
class FoldedSolverTest {
    @Test
    fun everyRenumberingOfAPositionHasTheSameKey() {
        val random = Random(1)
        for (points in 4..7) {
            val board = Board.of(points)
            val folding = Folding(board)
            val permutations = Relabelling.permutations(points)
            repeat(300) {
                val (mine, theirs, pebbles) = randomMasks(board, random)
                val key = folding.key(mine, theirs, pebbles)
                repeat(10) {
                    val p = permutations.random(random)
                    val moved = intArrayOf(mine, theirs, pebbles).map { renumber(board, p, it) }
                    assertEquals(key, folding.key(moved[0], moved[1], moved[2]), "$points points: $mine $theirs $pebbles")
                }
            }
        }
    }

    /**
     * The fold splits no set of renumberings (the test above) and joins none: every 6-point
     * position folds into 6,617 keys, the count found by trying all 720 renumberings of each.
     */
    @Test
    fun everySixPointPositionFoldsIntoAsManyKeysAsTryingEveryRenumbering() {
        assertEquals(6_617, FoldedSolver(Board.of(6)).everyPositionCount())
    }

    /** One folded solver, as the computer keeps one, values reachable 6-point positions as the solver does. */
    @Test
    fun onSixPointsTheFoldedSolverAgreesWithTheSolverOn10000ReachablePositions() {
        val board = Board.of(6)
        val solver = Solver(board)
        val folded = FoldedSolver(board)
        val random = Random(6)
        var checked = 0
        while (checked < 10_000) {
            val state = randomSafePosition(6, random)
            if (state.isOver) continue
            assertEquals(solver.value(state), folded.value(state), "$state")
            checked++
        }
    }

    /** Positions no game reaches by turns, as a level's start lines or a charm can make them. */
    @Test
    fun onSixPointsTheFoldedSolverAgreesWithTheSolverOn2000UnevenPositions() {
        val board = Board.of(6)
        val solver = Solver(board)
        val folded = FoldedSolver(board)
        val random = Random(7)
        repeat(2_000) {
            var mine = 0
            var theirs = 0
            for (line in board.lines.shuffled(random).take(random.nextInt(12))) {
                val i = board.index(line)
                if (random.nextBoolean()) {
                    if (!board.closes(i, mine)) mine = mine or (1 shl i)
                } else {
                    if (!board.closes(i, theirs)) theirs = theirs or (1 shl i)
                }
            }
            assertEquals(solver.value(mine, theirs), folded.value(mine, theirs), "${board.linesIn(mine)} / ${board.linesIn(theirs)}")
        }
    }

    /**
     * G-16: the computer values 6 points with pebbles through one folded solver. On positions from
     * games with each of start-here's 7 pebble layouts, one folded solver for all of them, as the
     * computer keeps one, values every line as the plain solver does.
     */
    @Test
    fun onSixPointsWithPebblesTheFoldedSolverAgreesWithTheSolverOnEveryLayout() {
        val board = Board.of(6)
        val folded = FoldedSolver(board)
        val random = Random(8)
        for (layout in SIX_POINT_PEBBLE_LAYOUTS) {
            val pebbles = lines(layout)
            val solver = Solver(board)
            val start = GameSettings(points = 6, pebbles = pebbles).newGame()
            assertEquals(solver.lineValues(start), folded.lineValues(start), layout)
            var checked = 0
            while (checked < 300) {
                var state = GameSettings(points = 6, first = Player.entries.random(random), pebbles = pebbles).newGame()
                repeat(random.nextInt(board.lineCount - pebbles.size)) {
                    val safe = state.safeLines(state.toMove)
                    if (!state.isOver && safe.isNotEmpty()) state = state.apply(Action.Draw(safe.random(random))).state
                }
                if (state.isOver) continue
                assertEquals(solver.value(state), folded.value(state), "$layout: $state")
                assertEquals(solver.lineValues(state), folded.lineValues(state), "$layout: $state")
                checked++
            }
        }
    }

    @Test
    fun theFoldedSolverAgreesWithTheSolver() {
        val random = Random(2)
        for (points in 4..6) {
            val board = Board.of(points)
            val solver = Solver(board)
            val folded = FoldedSolver(board)
            repeat(1_000) {
                val (mine, theirs, pebbles) = randomMasks(board, random)
                assertEquals(solver.value(mine, theirs, pebbles), folded.value(mine, theirs, pebbles), "$points points")
                assertEquals(solver.value(mine, theirs, pebbles).outcome, folded.outcome(mine, theirs, pebbles))
            }
        }
    }

    /** On 7 points the unfolded solver fits in memory only late in a game, with few free lines. */
    @Test
    fun theFoldedSolverAgreesWithTheSolverLateOnSevenPoints() {
        val random = Random(3)
        val board = Board.of(7)
        val solver = Solver(board)
        val folded = FoldedSolver(board)
        var checked = 0
        while (checked < 300) {
            var state = GameSettings(points = 7).newGame()
            repeat(9 + random.nextInt(4)) {
                val safe = state.safeLines(state.toMove)
                if (!state.isOver && safe.isNotEmpty()) state = state.apply(Action.Draw(safe.random(random))).state
            }
            if (state.isOver) continue
            assertEquals(solver.lineValues(state), folded.lineValues(state), "$state")
            checked++
        }
    }

    /** lineOutcomes is lineValues without lines to the end, on every board, with and without pebbles. */
    @Test
    fun lineOutcomesAreTheOutcomesOfLineValues() {
        val random = Random(4)
        for (points in 4..6) {
            val board = Board.of(points)
            val solver = Solver(board)
            val folded = FoldedSolver(board)
            repeat(300) {
                val state = lateState(points, random, pebbles = it % 2 == 0, atLeast = 0)
                assertEquals(solver.lineValues(state).mapValues { (_, value) -> value.outcome }, folded.lineOutcomes(state), "$state")
            }
        }
        val board = Board.of(7)
        val solver = Solver(board)
        repeat(150) {
            val state = lateState(7, random, pebbles = true, atLeast = 9)
            assertEquals(solver.lineValues(state).mapValues { (_, value) -> value.outcome }, FoldedSolver(board).lineOutcomes(state), "$state")
        }
    }

    @Test
    fun pebbleFoldingKeepsOnlyTheRenumberingsThatLeaveThePebbles() {
        val board = Board.of(7)
        val counts = mapOf("0-1" to 240, "0-1 1-2 2-3" to 12, "0-1 2-3 4-5" to 48, "0-1 1-2 0-2" to 144, "0-1 0-2 0-3 0-4" to 48)
        for ((layout, count) in counts) assertEquals(count, PebbleFolding(board, board.maskOf(lines(layout))).renumberings, layout)
    }

    /**
     * Every renumbering that leaves the pebbles in place gives the same key, and positions with
     * the same pebbles share a pebble-folding key exactly when they share a [Folding] key.
     */
    @Test
    fun pebbleFoldingJoinsWhatFoldingJoins() {
        val random = Random(5)
        for (points in 4..7) {
            val board = Board.of(points)
            val permutations = Relabelling.permutations(points)
            repeat(20) {
                val pebbles = board.maskOf(board.lines.shuffled(random).take(1 + random.nextInt(3)))
                val byPebbles = PebbleFolding(board, pebbles)
                val folding = Folding(board)
                val keeping = permutations.filter { renumber(board, it, pebbles) == pebbles }
                val positions = mutableListOf<Pair<Int, Int>>()
                repeat(100) {
                    val (mine, theirs, _) = randomMasks(board, random, free = pebbles.inv())
                    positions += mine to theirs
                    val key = byPebbles.key(mine, theirs)
                    repeat(3) {
                        val p = keeping.random(random)
                        val moved = renumber(board, p, mine) to renumber(board, p, theirs)
                        assertEquals(key, byPebbles.key(moved.first, moved.second), "$points points")
                        positions += moved
                    }
                }
                // Positions from a few lines each, so many of them are renumberings of each other.
                repeat(200) {
                    val (mine, theirs, _) = randomMasks(board, random, free = pebbles.inv(), most = 4)
                    positions += mine to theirs
                }
                val byFolding = positions.groupBy { (m, t) -> folding.key(m, t, pebbles) }.values.map { it.toSet() }.toSet()
                val byPebbleFolding = positions.groupBy { (m, t) -> byPebbles.key(m, t) }.values.map { it.toSet() }.toSet()
                assertEquals(byFolding, byPebbleFolding, "$points points, pebbles $pebbles")
            }
        }
    }

    @Test
    fun unfoldingGivesTheReachableCounts() {
        val counts = mapOf(4 to 247L, 5 to 11_793L, 6 to 1_350_022L)
        for ((points, count) in counts) {
            val folded = FoldedSolver(Board.of(points))
            folded.value(0, 0)
            assertEquals(count, folded.unfoldedValuePositions(), "$points points")
        }
    }

    @Test
    fun theReachablePositionsAddUpToTheReachableCounts() {
        val counts = mapOf(4 to 247L, 5 to 11_793L, 6 to 1_350_022L, 7 to 359_421_531L)
        for ((points, count) in counts) {
            val reachable = FoldedSolver(Board.of(points)).reachablePositions()
            assertEquals(count, reachable.sumOf { it.count }, "$points points")
        }
        // Folded, 6 points is the 2,250 positions the folded search values from the empty board.
        assertEquals(2_250, FoldedSolver(Board.of(6)).reachablePositions().size)
    }

    @Test
    fun sevenPointsIsASecondPlayerWinInNineteenLines() {
        val folded = FoldedSolver(Board.of(7))
        assertEquals(Value(Outcome.LOSS, 19), folded.value(GameSettings(points = 7).newGame()))
        assertEquals(77_608, folded.valuePositions)
        assertEquals(359_421_531L, folded.unfoldedValuePositions())
        // A new solver: the outcome search takes what the value search has valued, so after it, it searches nothing.
        val outcomes = FoldedSolver(Board.of(7))
        assertEquals(Outcome.LOSS, outcomes.outcome(0, 0))
        assertEquals(9_664, outcomes.outcomePositions)
        assertEquals(Outcome.LOSS, folded.outcome(0, 0))
        assertEquals(0, folded.outcomePositions)
        assertEquals(243_895, folded.everyPositionCount())
    }

    /** start-here's reference search, with no folding, finds the same result on its own. */
    @Test
    fun theUnfoldedReferenceSearchAgreesOnSevenPoints() {
        val search = OutcomeSearch(Board.of(7))
        assertEquals(Outcome.LOSS, search.fromEmpty())
        assertEquals(10_355_867, search.positionsSearched)
    }

    @Test
    fun sevenPointsWithPebblesAroundOnePointIsASecondPlayerWin() {
        val board = Board.of(7)
        val pebbles = board.maskOf(lines("0-1 0-2 0-3 0-4"))
        assertEquals(Value(Outcome.LOSS, 17), FoldedSolver(board).value(0, 0, pebbles))
    }

    /** A position from a game of random safe lines, after at least [atLeast] lines, with a pebble or two if asked. */
    private fun lateState(points: Int, random: Random, pebbles: Boolean, atLeast: Int): GameState {
        val board = Board.of(points)
        while (true) {
            val blocked = if (pebbles) board.lines.shuffled(random).take(1 + random.nextInt(2)) else emptyList()
            var state = GameSettings(points = points, pebbles = blocked).newGame()
            repeat(atLeast + random.nextInt(board.lineCount - blocked.size - atLeast)) {
                val safe = state.safeLines(state.toMove)
                if (!state.isOver && safe.isNotEmpty()) state = state.apply(Action.Draw(safe.random(random))).state
            }
            if (!state.isOver) return state
        }
    }

    /**
     * Masks of a position with no triangle: random lines for each side and up to two pebbles,
     * drawn from the lines in [free] only, at most [most] lines in all.
     */
    private fun randomMasks(board: Board, random: Random, free: Int = -1, most: Int = board.lineCount - 3): Triple<Int, Int, Int> {
        var mine = 0
        var theirs = 0
        var pebbles = 0
        val lines = board.lines.filter { free and (1 shl board.index(it)) != 0 }
        for (line in lines.shuffled(random).take(random.nextInt(minOf(most, lines.size) + 1))) {
            val i = board.index(line)
            val bit = 1 shl i
            when (random.nextInt(9)) {
                0 -> if (pebbles.countOneBits() < 2) pebbles = pebbles or bit
                in 1..4 -> if (!board.closes(i, mine)) mine = mine or bit
                else -> if (!board.closes(i, theirs)) theirs = theirs or bit
            }
        }
        return Triple(mine, theirs, pebbles)
    }

    /**
     * The folded solver's outcome search tries the most promising lines first. On early 7-point
     * positions with a pebble, the slowest it meets during play (G-22), that answers what index
     * order answers and searches under half as many positions. A pebble on 5-6 of the empty
     * board, the slowest in index order, is among them.
     */
    @Test
    fun theOrderedOutcomeSearchAgreesWithIndexOrderAndSearchesLess() {
        val board = Board.of(7)
        val positions = listOf(
            GameSettings(points = 7, pebbles = lines("5-6")).newGame(),
            GameSettings(points = 7, pebbles = lines("3-4")).newGame().play("0-6 1-5"),
            GameSettings(points = 7, pebbles = lines("0-1 2-3 4-5")).newGame(),
        )
        var ordered = 0
        var indexOrder = 0
        for (state in positions) {
            val folded = FoldedSolver(board)
            val plain = OutcomeSearch(board, folded.foldedKey)
            val mine = state.mask(state.toMove)
            val theirs = state.mask(state.toMove.opponent)
            val outcomes = folded.lineOutcomes(state)
            for ((line, outcome) in outcomes) {
                val i = board.index(line)
                val expected = if (board.closes(i, mine)) Outcome.LOSS else plain.outcome(theirs, mine or (1 shl i), state.pebbles).flipped
                assertEquals(expected, outcome, "$line in $state")
            }
            ordered += folded.outcomePositions
            indexOrder += plain.positionsSearched
        }
        assertTrue(2 * ordered < indexOrder, "Ordered $ordered positions, index order $indexOrder")
    }

    private fun renumber(board: Board, permutation: IntArray, mask: Int): Int =
        board.maskOf(board.linesIn(mask).map { Line.between(permutation[it.a], permutation[it.b]) })

    /** A search with a time limit stops when it passes, and keeps what it valued for the next one. */
    @Test
    fun aSearchStoppedByItsTimeLimitCarriesOn() {
        val state = GameSettings(points = 7, pebbles = lines("0-1")).newGame().play("2-3 0-2 4-5 1-6 3-5")
        val solver = FoldedSolver(Board.of(7))
        assertNull(solver.lineValues(state, TimeSource.Monotonic.markNow()))
        assertEquals(0, solver.valuePositions, "A passed limit values nothing new")
        var calls = 0
        var values: Map<Line, Value>? = null
        while (values == null) {
            val before = solver.valuePositions
            values = solver.lineValues(state, TimeSource.Monotonic.markNow() + 5.milliseconds)
            calls++
            assertTrue(values != null || solver.valuePositions > before, "No progress in call $calls")
        }
        assertTrue(calls > 1, "Finished within 5 ms")
        val fresh = FoldedSolver(Board.of(7))
        assertEquals(fresh.lineValues(state), values)
        assertEquals(fresh.valuePositions, solver.valuePositions)
        // Once finished, a passed limit answers from memory.
        assertEquals(values, solver.lineValues(state, TimeSource.Monotonic.markNow()))
    }
}
