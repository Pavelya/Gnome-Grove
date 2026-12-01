package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Why 6 and 7 points can't end in a draw: however the lines are shared between the two colours,
 * one colour holds a triangle.
 */
class RamseyTest {
    private fun oneColourTriangle(board: Board, red: Int): Triangle? =
        board.triangleIn(red) ?: board.triangleIn(board.allLines and red.inv())

    @Test
    fun everyFullColouringOfSixPointsHoldsATriangle() {
        val board = Board.of(6)
        assertEquals(1 shl 15, board.allLines + 1)
        for (red in 0..board.allLines) assertNotNull(oneColourTriangle(board, red), "colouring $red")
    }

    @Test
    fun randomFullColouringsOfSevenPointsHoldATriangle() {
        val board = Board.of(7)
        val random = Random(7)
        repeat(10_000) {
            val red = random.nextInt(1 shl board.lineCount)
            assertNotNull(oneColourTriangle(board, red), "colouring $red")
        }
    }

    /** Fewer points leave room for a draw: the pentagon and the star inside it. */
    @Test
    fun fourAndFivePointsHaveColouringsWithNoTriangle() {
        for (n in listOf(4, 5)) {
            val board = Board.of(n)
            val free = (0..board.allLines).count { oneColourTriangle(board, it) == null }
            assertTrue(free > 0, "n=$n")
        }
        val five = Board.of(5)
        val pentagon = five.maskOf(listOf(Line(0, 1), Line(1, 2), Line(2, 3), Line(3, 4), Line(0, 4)))
        assertEquals(null, oneColourTriangle(five, pentagon))
    }
}
