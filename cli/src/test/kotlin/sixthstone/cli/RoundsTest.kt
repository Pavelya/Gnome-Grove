package sixthstone.cli

import sixthstone.engine.Board
import sixthstone.engine.BossScript
import sixthstone.engine.Charm
import sixthstone.engine.FoldedSolver
import sixthstone.engine.Outcome
import sixthstone.engine.Outcome.LOSS
import sixthstone.engine.Outcome.WIN
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoundsTest {
    private val plain = FoldedSolver(Board.of(6))

    // The player's result in each launch round with each hand, moving first and moving second.
    private val results: Map<Pair<BossRound, String>, Pair<Outcome, Outcome>> =
        LAUNCH_ROUNDS.flatMap { proveRound(it, plain) }.associate { (it.round to it.handText) to (it.first to it.second) }

    private fun result(trick: Trick, rounds: String, hand: String) =
        results.getValue(LAUNCH_ROUNDS.single { it.trick == trick && it.rounds == rounds } to hand)

    @Test
    fun everyLaunchRoundIsProvedWithEveryHand() {
        for (round in LAUNCH_ROUNDS) {
            for (hand in round.trick.hands) {
                val text = if (hand.isEmpty()) "none" else hand.joinToString(" + ") { it.text }
                assertTrue((round to text) in results, "$round with $text")
            }
        }
        assertEquals(listOf(1, 3, 4), LAUNCH_ROUNDS.map { it.trick.world }.distinct())
    }

    /** G-17: without a charm, every launch boss wins its rounds from either side. */
    @Test
    fun withoutACharmEveryRoundIsLost() {
        for (round in LAUNCH_ROUNDS) assertEquals(LOSS to LOSS, result(round.trick, round.rounds, "none"), "$round")
    }

    /** G-17: Thistle with the Snip of decision 0008 is Sim again: the player wins moving second. */
    @Test
    fun thistleAgainstASnip() {
        assertEquals(LOSS to WIN, result(Trick.THISTLE, "Every round", "snip"))
    }

    /** G-17: the Gnome Gang moves only the player's lines, so a Snip wins every round from either side. */
    @Test
    fun theGnomeGangAgainstASnip() {
        assertEquals(WIN to WIN, result(Trick.GNOME_GANG, "Rounds 1 and 2", "snip"))
        assertEquals(WIN to WIN, result(Trick.GNOME_GANG, "Round 3", "snip"))
    }

    /** Decision 0010: a Gnome wins every Magpie round from either side. */
    @Test
    fun magpieAgainstAGnome() {
        assertEquals(WIN to WIN, result(Trick.MAGPIE, "Rounds 1 and 2", "gnome"))
        assertEquals(WIN to WIN, result(Trick.MAGPIE, "Round 3", "gnome"))
    }

    /** Decision 0010: a Snip wins Magpie's single line moving second, but not round 3's two. */
    @Test
    fun magpieAgainstASnip() {
        assertEquals(LOSS to WIN, result(Trick.MAGPIE, "Rounds 1 and 2", "snip"))
        assertEquals(LOSS to LOSS, result(Trick.MAGPIE, "Round 3", "snip"))
    }

    /** start-here's "Settled gaps": every launch round is won moving second with some hand the player can bring. */
    @Test
    fun everyLaunchRoundCanBeWonMovingSecond() {
        for (round in LAUNCH_ROUNDS) {
            val hands = round.trick.hands.map { if (it.isEmpty()) "none" else it.joinToString(" + ") { c -> c.text } }
            // Thistle's fights hand over a Snip (decision 0008), so its rounds are proved with one.
            assertTrue(hands.any { result(round.trick, round.rounds, it).second == WIN }, "$round")
        }
    }

    @Test
    fun scriptsInWords() {
        assertEquals("1 Snip", scriptText(BossScript(Charm.SNIP, uses = 1)))
        assertEquals("2 Magpies", scriptText(BossScript(Charm.MAGPIE, uses = 2)))
        assertEquals("a Gnome every 4th turn", scriptText(BossScript(Charm.GNOME, uses = null, every = 4, opponentsLinesOnly = true)))
        assertEquals("2 Magpies, every 3rd turn", scriptText(BossScript(Charm.MAGPIE, uses = 2, every = 3)))
    }

    @Test
    fun theBenchPrintsEveryRound() {
        val text = benchRounds()
        assertEquals(2 + 2 + 2 + 3 + 3, text.lines().count { it.startsWith("|     ") })
    }
}
