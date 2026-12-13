package sixthstone.cli

import sixthstone.engine.Charm
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharmsTest {
    /**
     * Measured as start-here's appendix describes, on the same 508,251 lost positions, every
     * charm but Firefly is within 1 point of the "Charms" table: Snip, Gnome, Magpie and Snooze
     * from G-08, Pebble and Twin Spin from G-05.
     */
    @Test
    fun theCharmsMatchTheTable() {
        val rows = measureCharms()
        assertEquals(listOf(Charm.SNIP, Charm.GNOME, Charm.MAGPIE, Charm.PEBBLE, Charm.SNOOZE, Charm.TWIN_SPIN), rows.map { it.charm })
        for (row in rows) {
            assertEquals(CHARM_LOST_POSITIONS, row.lost)
            assertTrue(row.withinTolerance, "${row.charm}: ${row.share}%, the table says ${row.target}%")
        }
    }

    @Test
    fun theReportShowsEveryCharm() {
        val text = benchCharms()
        assertContains(text, "Lost positions: 508,251 (start-here: 508,251).")
        for (charm in listOf("snip", "gnome", "magpie", "pebble", "snooze", "twin-spin")) assertContains(text, "| %-9s |".format(charm))
        assertContains(text, "Every charm is within 1.0 point of the table.")
    }

    /**
     * G-18: the same measurement on 7 points, where World 6 is played. Every charm saves fewer lost
     * positions there than on 6 points but Gnome and Magpie.
     */
    @Test
    fun theCharmsOnSevenPoints() {
        val rows = measureCharms(7).associateBy { it.charm }
        for (row in rows.values) assertEquals(143_997_332, row.lost)
        assertEquals(137_729_102, rows.getValue(Charm.SNIP).wins)
        assertEquals(142_686_992, rows.getValue(Charm.GNOME).wins)
        assertEquals(138_318_194, rows.getValue(Charm.MAGPIE).wins)
        assertEquals(97_668_137, rows.getValue(Charm.PEBBLE).wins)
        assertEquals(48_689_312, rows.getValue(Charm.SNOOZE).wins)
        assertEquals(62_451_578, rows.getValue(Charm.TWIN_SPIN).wins)
    }

    /**
     * G-05: as a free extra action in won positions, Pebble and Twin Spin can throw the win away,
     * but neither does so with every use as often as Steal did (89% in start-here's table).
     */
    @Test
    fun freeUsesOfPebbleAndTwinSpin() {
        val rows = measureFreeUse(charms = listOf(Charm.PEBBLE, Charm.TWIN_SPIN, Charm.MAGPIE)).associateBy { it.charm }
        val pebble = rows.getValue(Charm.PEBBLE)
        assertEquals(840_180, pebble.won)
        assertEquals(5_414_460, pebble.uses)
        assertEquals(1_085_310, pebble.thrownUses)
        assertEquals(1_260, pebble.everyUseThrows)
        val twin = rows.getValue(Charm.TWIN_SPIN)
        assertEquals(840_180, twin.won)
        assertEquals(45_240, twin.everyUseThrows)
        // Giving a line away never hurts the giver.
        assertEquals(0, rows.getValue(Charm.MAGPIE).thrownUses)
    }
}
