package sixthstone.cli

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
    fun sevenPointsIsRefused() {
        assertFailsWith<IllegalArgumentException> { solve(7) }
    }

    @Test
    fun theTableIsMeasured() {
        val text = measureTable(lookups = 20_000)
        assertContains(text, "File size:")
        assertContains(text, "Lookup time:")
    }
}
