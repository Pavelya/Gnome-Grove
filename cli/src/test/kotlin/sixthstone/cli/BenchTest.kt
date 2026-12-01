package sixthstone.cli

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BenchTest {
    /** The whole bench, as `cli bench dial` runs it: every cell within 3 points of start-here's table. */
    @Test
    fun theDialMatchesTheTable() {
        val cells = measureDial(games = 4000, seed = 1)
        assertEquals(12, cells.size)
        val off = cells.filterNot { it.withinTolerance }
        assertTrue(off.isEmpty(), "Cells more than $DIAL_TOLERANCE points from the table: $off")
    }

    @Test
    fun theSameSeedGivesTheSameBench() {
        assertEquals(measureDial(games = 50, seed = 7), measureDial(games = 50, seed = 7))
    }

    @Test
    fun theReportShowsEveryRow() {
        val text = benchDial(games = 20, seed = 2)
        for (k in listOf("0%", "25%", "50%", "75%", "90%", "100%")) assertContains(text, "| %5s |".format(k))
        assertContains(text, "20 games per cell, seed 2")
    }
}
