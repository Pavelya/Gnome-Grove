package sixthstone.cli

import sixthstone.engine.Board
import sixthstone.engine.Charm
import sixthstone.engine.CharmSolver
import sixthstone.engine.FoldedSolver
import sixthstone.engine.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals

class TricksTest {
    private val plain = FoldedSolver(Board.of(6))
    private val solver = CharmSolver(plain.board, plain)

    private fun row(trick: Trick, vararg hand: Charm) = measureTrick(trick, hand.toList(), plain, solver)

    @Test
    fun handsFollowTheWorlds() {
        assertEquals(listOf(emptyList(), listOf(Charm.SNIP)), Trick.THISTLE.hands)
        assertEquals(listOf(emptyList(), listOf(Charm.SNIP), listOf(Charm.GNOME)), Trick.MAGPIE.hands)
        // From World 5 the player brings two charms: every pair of those owned.
        assertEquals(1 + 3 + 6, Trick.MOSSBACK.hands.size)
        // No hand holds two Snoozes: the second would be worth nothing.
        assertEquals(1 + 5 + 14, Trick.TWIN_SQUIRRELS.hands.size)
    }

    /** G-05: with no charm, Thistle's announced Snip leaves no answer in 97.5% of the player's wins. */
    @Test
    fun thistleWithoutACharm() {
        val none = row(Trick.THISTLE)
        assertEquals(840_180, none.won)
        assertEquals(819_120, none.noAnswer.getValue(BrokenMark.FIZZLES))
        assertEquals(819_120, none.noAnswer.getValue(BrokenMark.RETARGETS))
        val snip = row(Trick.THISTLE, Charm.SNIP)
        assertEquals(1_345_371, snip.won)
        assertEquals(161_172, snip.noAnswer.getValue(BrokenMark.FIZZLES))
    }

    /** G-05: the Gnome Gang and Magpie are answered by breaking their mark, if a broken mark fizzles. */
    @Test
    fun brokenMarksDecideTheGnomeGangAndMagpie() {
        val gang = row(Trick.GNOME_GANG, Charm.SNIP)
        assertEquals(13_680, gang.noAnswer.getValue(BrokenMark.FIZZLES))
        assertEquals(173_160, gang.noAnswer.getValue(BrokenMark.RETARGETS))
        val magpie = row(Trick.MAGPIE, Charm.GNOME)
        assertEquals(1_344_021, magpie.won)
        assertEquals(20_850, magpie.noAnswer.getValue(BrokenMark.FIZZLES))
        assertEquals(348_567, magpie.noAnswer.getValue(BrokenMark.RETARGETS))
    }

    /** G-05: tricks without a target read the same either way; two charms answer the Sleepy Owl everywhere. */
    @Test
    fun sleepyOwlAndTwinSquirrels() {
        val owl = row(Trick.SLEEPY_OWL, Charm.SNIP, Charm.GNOME)
        assertEquals(0, owl.noAnswer.getValue(BrokenMark.FIZZLES))
        val twins = row(Trick.TWIN_SQUIRRELS, Charm.SNIP, Charm.SNIP)
        assertEquals(5_220, twins.noAnswer.getValue(BrokenMark.FIZZLES))
        assertEquals(5_220, twins.noAnswer.getValue(BrokenMark.RETARGETS))
    }

    /**
     * G-18: on 7 points, where Worlds 6 and 7 are played, a Snooze or a Twin Spin without an
     * answer is rarer than on 6 points, and two Snips answer almost every Twin Spin.
     */
    @Test
    fun sleepyOwlAndTwinSquirrelsOnSevenPoints() {
        val plain = FoldedSolver(Board.of(7))
        val solver = CharmSolver(plain.board, plain)
        val owl = measureTrick(Trick.SLEEPY_OWL, emptyList(), plain, solver)
        assertEquals(215_419_767, owl.won)
        assertEquals(65_846_739, owl.noAnswer.getValue(BrokenMark.FIZZLES))
        assertEquals(65_846_739, owl.noAnswer.getValue(BrokenMark.RETARGETS))
        val twins = measureTrick(Trick.TWIN_SQUIRRELS, listOf(Charm.SNIP, Charm.SNIP), plain, solver)
        assertEquals(359_417_099, twins.won)
        assertEquals(179_910, twins.noAnswer.getValue(BrokenMark.FIZZLES))
    }

    /**
     * G-05: the bound on a whole round. Without a charm the player loses every round; with one
     * charm against one use, they win moving second; against one use more, the boss wins either way.
     */
    @Test
    fun roundBounds() {
        val bounds = measureRounds(plain, solver).associateBy { Triple(it.charm, it.uses, it.hand) }
        fun result(charm: Charm, uses: Int, vararg hand: Charm) = bounds.getValue(Triple(charm, uses, hand.toList())).let { it.first to it.second }
        for (trick in Trick.entries) assertEquals(Outcome.LOSS to Outcome.LOSS, result(trick.charm, 1), "${trick.charm} against no charm")
        assertEquals(Outcome.LOSS to Outcome.WIN, result(Charm.SNIP, 1, Charm.SNIP))
        assertEquals(Outcome.LOSS to Outcome.LOSS, result(Charm.GNOME, 2, Charm.SNIP))
        assertEquals(Outcome.LOSS to Outcome.LOSS, result(Charm.MAGPIE, 2, Charm.GNOME))
        assertEquals(Outcome.LOSS to Outcome.LOSS, result(Charm.MAGPIE, 1, Charm.GNOME))
        assertEquals(Outcome.WIN to Outcome.WIN, result(Charm.SNOOZE, 1, Charm.SNIP))
        assertEquals(Outcome.WIN to Outcome.WIN, result(Charm.GNOME, 2, Charm.SNIP, Charm.SNIP))
    }
}
