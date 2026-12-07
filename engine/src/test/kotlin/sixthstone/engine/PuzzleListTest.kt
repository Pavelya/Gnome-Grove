package sixthstone.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The daily puzzle list shipped with the engine ("The daily puzzles" in docs/engine.md). */
class PuzzleListTest {
    private val list = Puzzle.load()

    @Test
    fun theListLastsTwoYearsWithNoShapeTwice() {
        assertTrue(list.size >= 730, "only ${list.size} puzzles")
        val checker = PuzzleChecker()
        val shapes = list.map(checker::shape)
        val twice = shapes.groupingBy { it }.eachCount().filterValues { it > 1 }
        assertTrue(twice.isEmpty(), "${twice.size} shapes appear more than once")
    }

    /** Every puzzle is a puzzle, and its answer is the one action that wins in 2. */
    @Test
    fun theSolverReChecksEveryPuzzle() {
        val checker = PuzzleChecker()
        for ((i, puzzle) in list.withIndex()) assertTrue(checker.check(puzzle), "Puzzle ${i + 1} fails: $puzzle")
    }

    /**
     * The same, without the puzzle checker, for puzzles without a charm: the plain solver, which
     * doesn't fold relabellings, finds exactly one winning line, and it wins in 4 lines or fewer.
     */
    @Test
    fun thePlainSolverAgrees() {
        val solvers = HashMap<Int, Solver>()
        for (puzzle in list.filter { it.charm == null && it.points < 7 }) {
            val state = puzzle.start()
            val values = solvers.getOrPut(puzzle.points) { Solver(state.board) }.lineValues(state)
            val wins = values.filterValues { it.outcome == Outcome.WIN }
            assertEquals(listOf(puzzle.answer), wins.keys.map(Action::Draw), "$puzzle")
            assertTrue(wins.values.single().linesToEnd <= 4, "$puzzle: ${wins.values.single()}")
            assertTrue(state.safeLines(state.toMove).size >= 3, "$puzzle")
        }
    }

    @Test
    fun theListMixesBoardsAndKinds() {
        assertEquals(setOf(5, 6, 7), list.map { it.points }.toSet())
        assertTrue(list.any { it.pebbles.isNotEmpty() })
        assertTrue(list.any { it.charm != null })
        // No kind runs for long: any 10 puzzles in a row hold at least 3 kinds.
        val kinds = list.map { p -> "${p.points}/${p.pebbles.isNotEmpty()}/${p.charm != null}" }
        for (start in 0..kinds.size - 10) assertTrue(kinds.subList(start, start + 10).toSet().size >= 3, "puzzles ${start + 1} to ${start + 10}")
    }

    /** The first 30 entries never change: once released, a date's puzzle stays the same. */
    @Test
    fun theFirstThirtyArePinned() {
        assertEquals(FIRST_THIRTY, list.take(30).map(Puzzle::toText))
    }

    private companion object {
        val FIRST_THIRTY = listOf(
            "points=7 move=R red=0-4,0-6,1-4,1-6,2-5,3-6,4-5 blue=0-1,1-2,1-3,2-4,3-4,3-5,4-6 answer=5-6",
            "points=6 move=R red=0-1,2-3,3-5,4-5 blue=0-5,1-2,2-4,3-4 pebbles=1-3,2-5 answer=1-5",
            "points=6 move=B red=1-3,2-5,3-5,4-5 blue=0-3,0-5,1-4 charm=magpie answer=magpie:0-5",
            "points=6 move=R red=0-1,0-5,1-3,1-4,3-5 blue=0-3,1-2,1-5,2-3,2-4 answer=4-5",
            "points=7 move=R red=0-4,0-5,0-6,1-2,2-3,2-5,2-6 blue=0-2,0-3,1-3,1-4,1-5,3-6,5-6 answer=2-4",
            "points=6 move=R red=0-3,0-4,0-5 blue=1-3,1-4,1-5 pebbles=0-2,2-4 answer=0-1",
            "points=6 move=R red=0-4,1-2,1-4,2-3 blue=0-1,1-3,1-5,4-5 charm=magpie answer=magpie:1-2",
            "points=7 move=R red=0-3,0-4,0-5,0-6,1-4,1-6,2-3 blue=0-1,0-2,1-5,2-6,3-5,3-6,4-5 answer=2-5",
            "points=6 move=B red=0-5,1-3,2-3,2-5,3-4,4-5 blue=0-3,0-4,1-2,1-5,3-5 pebbles=0-2 answer=0-1",
            "points=6 move=R red=0-4,1-4,1-5,2-4,3-5 blue=0-2,0-3,0-5,1-2,1-3 answer=3-4",
            "points=6 move=B red=0-2,0-4,2-3,3-4,4-5 blue=0-3,1-2,1-5,2-4 charm=pebble answer=pebble:2-5",
            "points=7 move=B red=0-2,0-5,1-6,2-3,2-6,3-4,3-5,4-6 blue=0-3,0-4,0-6,1-3,2-4,2-5,5-6 answer=1-5",
            "points=6 move=B red=0-1,0-4,1-5,2-3,4-5 blue=0-3,1-3,2-4,3-5 pebbles=2-5,3-4 answer=0-2",
            "points=7 move=R red=0-3,0-6,2-3,2-6,3-4,3-5,4-6 blue=0-1,0-4,0-5,1-6,2-4,3-6,5-6 answer=1-2",
            "points=6 move=B red=0-2,0-3,1-5,2-5,3-4 blue=0-4,1-2,2-4,4-5 pebbles=0-1,0-5 answer=3-5",
            "points=6 move=B red=0-3,1-3,1-5,2-4,3-4 blue=0-2,0-4,2-3,2-5 charm=magpie answer=magpie:2-5",
            "points=6 move=B red=0-2,0-4,1-2,1-3,3-4,3-5 blue=0-1,0-3,1-5,2-3,2-4 answer=2-5",
            "points=7 move=B red=0-2,0-3,0-6,1-5,2-5,3-4,4-5 blue=0-1,0-5,1-2,2-6,3-6,4-6 answer=1-3",
            "points=6 move=R red=0-3,1-2,2-3,2-5 blue=0-2,0-5,1-3,1-5 pebbles=0-4,3-4 answer=2-4",
            "points=6 move=B red=0-2,0-3,1-3,2-4,4-5 blue=0-1,1-5,2-5,3-4 charm=magpie answer=magpie:1-5",
            "points=7 move=B red=0-1,0-2,1-6,2-3,2-4,3-6,4-6 blue=0-5,1-4,1-5,2-5,2-6,3-4 answer=3-5",
            "points=6 move=B red=0-2,0-5,1-2,3-4,3-5 blue=0-1,1-3,1-5,2-4 pebbles=0-3 answer=2-3",
            "points=6 move=R red=0-1,0-4,1-3,2-4,4-5 blue=0-3,0-5,1-5,2-5,3-4 answer=2-3",
            "points=6 move=R red=0-2,0-5,1-3,3-5 blue=0-4,1-2,1-5,2-4 charm=magpie answer=magpie:0-5",
            "points=7 move=R red=0-2,0-3,1-4,1-5,2-4,3-5,4-6 blue=0-5,1-3,1-6,2-6,3-4,4-5,5-6 answer=0-1",
            "points=6 move=B red=0-1,1-2,2-3,2-4,2-5 blue=0-2,0-5,1-4,3-5 pebbles=4-5 answer=0-4",
            "points=6 move=R red=0-2,0-4,2-5,3-4,3-5 blue=0-5,1-3,1-5,2-3,4-5 charm=snip answer=snip:0-4",
            "points=7 move=R red=0-2,0-3,1-6,2-4,2-6,3-4,3-6 blue=0-1,0-6,1-2,1-4,1-5,4-6,5-6 answer=3-5",
            "points=6 move=R red=0-1,1-4,2-5,3-4 blue=0-5,1-3,1-5,2-3 pebbles=0-3,0-4 answer=0-2",
            "points=6 move=B red=0-2,0-4,1-2,1-4,3-4,3-5 blue=1-3,1-5,2-3,2-5,4-5 answer=0-5",
        )
    }
}
