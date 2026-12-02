package sixthstone.cli

import sixthstone.engine.Line
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class SolveTest {
    @Test
    fun fivePointsIsADraw() {
        val text = solve(5)
        assertContains(text, "5 points, 10 lines: a draw with perfect play")
        assertContains(text, "10,758 positions")
    }

    @Test
    fun sixPointsIsASecondPlayerWin() {
        val text = solve(6)
        assertContains(text, "the second player wins")
        assertContains(text, "112,096 positions")
        assertContains(text, "1,350,022 positions")
    }

    @Test
    fun sixPointsFolds() {
        assertContains(solve(6), "2,250 positions (1,350,022 before folding)")
    }

    @Test
    fun sevenPointsWithPebblesIsSolvedFolded() {
        val text = solve(7, lines("0-1 0-2 0-3 0-4"))
        assertContains(text, "with pebbles on 0-1 0-2 0-3 0-4: the second player wins with perfect play")
        assertContains(text, "loss in 17 lines")
        assertContains(text, "Full search, relabellings folded:")
    }

    @Test
    fun eightPointsIsRefused() {
        assertFailsWith<IllegalArgumentException> { solve(8) }
    }

    @Test
    fun sevenPointsIsMeasured() {
        val text = measureSevenPoints(games = 4, lookups = 2_000)
        assertContains(text, "First move, computer first:")
        assertContains(text, "Positions:     243,895")
        assertContains(text, "File size:     1,707,273 bytes")
    }

    @Test
    fun sixPointsIsMeasuredBesideTheTable() {
        val text = measureSixPoints(games = 4)
        assertContains(text, "First move, computer first:")
        assertContains(text, "Valuing every position:       6,617 positions")
        assertContains(text, "A computer turn's lookups:")
        assertContains(text, "0-1          570,839 positions")
        assertContains(text, "0-1 2-3 4-5  102,357 positions")
        assertContains(text, "2,299 positions")
    }

    @Test
    fun theTableIsMeasured() {
        val text = measureTable(lookups = 20_000)
        assertContains(text, "File size:")
        assertContains(text, "Lookup time:")
    }
}

private fun lines(text: String): List<Line> = text.split(' ').map(Line::parse)
