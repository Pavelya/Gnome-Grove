package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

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
     * position folds into exactly as many keys as the 6-point table, which tries all 720.
     */
    @Test
    fun theFoldMatchesTheSixPointTable() {
        assertEquals(SixPointTable.load().size, FoldedSolver(Board.of(6)).everyPositionCount())
        assertEquals(6_617, FoldedSolver(Board.of(6)).everyPositionCount())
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
    fun sevenPointsIsASecondPlayerWinInNineteenLines() {
        val folded = FoldedSolver(Board.of(7))
        assertEquals(Value(Outcome.LOSS, 19), folded.value(GameSettings(points = 7).newGame()))
        assertEquals(77_608, folded.valuePositions)
        assertEquals(359_421_531L, folded.unfoldedValuePositions())
        assertEquals(Outcome.LOSS, folded.outcome(0, 0))
        assertEquals(24_242, folded.outcomePositions)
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

    /** Masks of a position with no triangle: random lines for each side and up to two pebbles. */
    private fun randomMasks(board: Board, random: Random): Triple<Int, Int, Int> {
        var mine = 0
        var theirs = 0
        var pebbles = 0
        for (line in board.lines.shuffled(random).take(random.nextInt(board.lineCount - 2))) {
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

    private fun renumber(board: Board, permutation: IntArray, mask: Int): Int =
        board.maskOf(board.linesIn(mask).map { Line.between(permutation[it.a], permutation[it.b]) })
}
