package sixthstone.cli

import sixthstone.engine.Charm
import sixthstone.engine.ComputerSettings
import sixthstone.engine.Line
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BenchLevelTest {
    @Test
    fun theOptionsBecomeTheLevel() {
        val options = BenchLevelOptions.parse(
            listOf(
                "--points", "6", "--first", "computer", "--you", "0-1", "--computer", "2-3,0-4", "--pebbles", "1-2",
                "--fog", "2-3", "--k", "0.4", "--early-k", "0.2", "--hold-out", "--your-charms", "snip,gnome",
                "--computer-charms", "magpie", "--draw-passes", "--games", "50", "--seed", "9",
            ),
        )
        val level = options.level
        assertEquals(6, level.points)
        assertEquals(false, level.playerFirst)
        assertEquals(listOf(Line(0, 1)), level.playerLines)
        assertEquals(listOf(Line(2, 3), Line(0, 4)), level.computerLines)
        assertEquals(listOf(Line(1, 2)), level.pebbles)
        assertEquals(listOf(Line(2, 3)), level.fogged)
        assertEquals(ComputerSettings(0.4, 0.2, holdsOut = true), level.computer)
        assertEquals(listOf(Charm.SNIP, Charm.GNOME), level.playerCharms)
        assertEquals(listOf(Charm.MAGPIE), level.computerCharms)
        assertEquals(true, level.drawCountsAsPass)
        assertEquals(50, options.games)
        assertEquals(9L, options.seed)
    }

    @Test
    fun theDefaultsAreAnEmptySixPointBoard() {
        val options = BenchLevelOptions.parse(emptyList())
        assertEquals(6, options.level.points)
        assertEquals(true, options.level.playerFirst)
        assertEquals(1000, options.games)
        assertEquals(1L, options.seed)
    }

    @Test
    fun badOptionsAreRefused() {
        for (args in listOf(
            listOf("--points", "8"),
            listOf("--first", "me"),
            listOf("--you", "0-6"),
            listOf("--your-charms", "wand"),
            listOf("--games", "0"),
            listOf("--colour", "red"),
            listOf("--k"),
            listOf("--you", "0-1", "--fog", "0-1"),
            listOf("--first", "you", "--first", "computer"),
        )) {
            assertFailsWith<IllegalArgumentException>(args.joinToString(" ")) { BenchLevelOptions.parse(args) }
        }
    }

    @Test
    fun theReportShowsTheProofAndEveryStandIn() {
        val text = benchLevel(BenchLevelOptions.parse(listOf("--first", "computer", "--games", "20", "--seed", "2")))
        assertContains(text, "the level can be won: the player wins in 15 lines with perfect play")
        assertContains(text, "20 games per stand-in, seed 2")
        for (name in listOf("weak (k = 0%)", "average (k = 50%)", "strong (k = 90%)")) assertContains(text, "| $name")
        val first = benchLevel(BenchLevelOptions.parse(listOf("--games", "5")))
        assertContains(first, "the level can't be won: the computer wins in 15 lines with perfect play")
    }

    @Test
    fun theSameSeedPrintsTheSameTable() {
        val args = listOf("--your-charms", "snip", "--fog", "0-1", "--computer", "0-1", "--games", "30", "--seed", "4")
        fun table(text: String) = text.lines().filter { it.startsWith("| ") }
        assertEquals(table(benchLevel(BenchLevelOptions.parse(args))), table(benchLevel(BenchLevelOptions.parse(args))))
    }
}
