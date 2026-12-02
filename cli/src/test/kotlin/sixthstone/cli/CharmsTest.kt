package sixthstone.cli

import sixthstone.engine.Charm
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharmsTest {
    /**
     * G-08: re-measured as start-here's appendix describes, on the same 508,251 lost positions,
     * Snip, Gnome, Magpie and Snooze are each within 1 point of the "Charms" table.
     */
    @Test
    fun theCharmsMatchTheTable() {
        val rows = measureCharms()
        assertEquals(listOf(Charm.SNIP, Charm.GNOME, Charm.MAGPIE, Charm.SNOOZE), rows.map { it.charm })
        for (row in rows) {
            assertEquals(CHARM_LOST_POSITIONS, row.lost)
            assertTrue(row.withinTolerance, "${row.charm}: ${row.share}%, the table says ${row.target}%")
        }
    }

    @Test
    fun theReportShowsEveryCharm() {
        val text = benchCharms()
        assertContains(text, "Lost positions: 508,251 (start-here: 508,251).")
        for (charm in listOf("snip", "gnome", "magpie", "snooze")) assertContains(text, "| %-6s |".format(charm))
        assertContains(text, "Every charm is within 1.0 point of the table.")
    }
}
