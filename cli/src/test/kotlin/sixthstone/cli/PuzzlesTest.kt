package sixthstone.cli

import sixthstone.engine.Puzzle
import sixthstone.engine.PuzzleChecker
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PuzzlesTest {
    /** As start-here's appendix counts: 114,840 positions, 167 puzzles once relabellings are folded. */
    @Test
    fun sixPointsHold167Puzzles() {
        val six = plainPuzzles(6)
        assertEquals(114_840, six.positions)
        assertEquals(167, six.puzzles.size)
        val checker = PuzzleChecker()
        assertEquals(167, six.puzzles.map(checker::shape).toSet().size)
    }

    @Test
    fun fivePointsHold17Puzzles() {
        val five = plainPuzzles(5)
        assertEquals(1_920, five.positions)
        assertEquals(17, five.puzzles.size)
    }

    /**
     * The list in the engine is exactly what the search makes, so it can be made again from the
     * code. If this fails after a change to the search, the released part of the list must stay
     * as it is: see docs/engine.md, "The daily puzzles".
     */
    @Test
    fun theShippedListIsWhatTheSearchMakes() {
        val made = puzzleListText(puzzleList(puzzleSupplies()))
        val shipped = Puzzle::class.java.getResource(Puzzle.LIST_RESOURCE)!!.readText()
        assertEquals(shipped, made)
    }

    @Test
    fun theReportCountsEveryKind() {
        val text = puzzles()
        assertContains(text, "| 6 points                  |     167 |                  114,840 |         167 |")
        assertContains(text, "| 7 points                  |   2,297 |               11,135,040 |         328 |")
        assertContains(text, "| 6 points, 1 or 2 pebbles  |   4,174 |                        - |         328 |")
        assertContains(text, "| 6 points, a charm in hand |     255 |                        - |         255 |")
        assertContains(text, "Charm puzzles by charm: snip 8, gnome 23, magpie 217, pebble 5, snooze 0, twin-spin 2.")
        assertContains(text, "The list: 1,095 puzzles.")
    }

    /** SplitMix64's published outputs for seed 0, so the list never depends on a library's generator. */
    @Test
    fun splitMixMatchesItsTestVectors() {
        val random = SplitMix64(0)
        assertEquals(listOf(-0x1ddf57c684e23251L, 0x6e789e6aa1b965f4L, 0x06c45d188009454fL), List(3) { random.next() })
    }

    @Test
    fun renumberingKeepsThePuzzle() {
        val checker = PuzzleChecker()
        val random = SplitMix64(3)
        for (text in listOf(
            "points=6 move=B red=1-5,2-5,3-4,4-5 blue=0-1,0-3,0-5 charm=gnome answer=gnome:3-4>3-5",
            "points=6 move=B red=0-1,0-4,1-5,2-3,4-5 blue=0-3,1-3,2-4,3-5 pebbles=2-5,3-4 answer=0-2",
            "points=7 move=R red=0-4,0-6,1-4,1-6,2-5,3-6,4-5 blue=0-1,1-2,1-3,2-4,3-4,3-5,4-6 answer=5-6",
        )) {
            val puzzle = Puzzle.parse(text)
            repeat(5) {
                val renumbered = renumber(puzzle, random.permutation(puzzle.points))
                assertEquals(checker.shape(puzzle), checker.shape(renumbered))
                assertTrue(checker.check(renumbered), "$renumbered")
            }
        }
    }
}
