package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The seven charms and "Rules for every charm", docs/start-here.md. */
class CharmRulesTest {
    private val red = Player.RED
    private val blue = Player.BLUE

    private fun game(
        red: String = "",
        blue: String = "",
        pebbles: String = "",
        fog: String = "",
        redCharms: List<Charm> = emptyList(),
        blueCharms: List<Charm> = emptyList(),
        points: Int = 6,
    ): GameState = GameSettings(
        points = points,
        lines = mapOf(Player.RED to lines(red), Player.BLUE to lines(blue)),
        pebbles = lines(pebbles),
        fogged = lines(fog),
        charms = mapOf(Player.RED to redCharms, Player.BLUE to blueCharms),
    ).newGame()

    private fun GameState.use(action: Action.UseCharm): GameState {
        val result = apply(action)
        assertIs<MoveResult.CharmUsed>(result)
        assertEquals(action, result.action)
        return result.state
    }

    // Snip

    @Test
    fun snipErasesOneOfYourLinesAndFreesThePath() {
        val state = game(red = "0-1 0-2", blue = "3-4", redCharms = listOf(Charm.SNIP)).use(Action.Snip(Line(0, 1)))
        assertNull(state.ownerOf(Line(0, 1)))
        assertTrue(state.isFree(Line(0, 1)))
        assertEquals(lines("0-2"), state.linesOf(red))
        assertEquals(blue, state.toMove, "the charm used up the turn")
        assertEquals(emptyList(), state.charmsInHand(red), "the charm is spent")
    }

    @Test
    fun snipCantTargetTheOpponentsLinesPebblesOrFreePaths() {
        val state = game(red = "0-1", blue = "2-3", pebbles = "4-5", redCharms = listOf(Charm.SNIP))
        assertEquals(listOf(Action.Snip(Line(0, 1))), state.charmUses(Charm.SNIP))
        for (line in lines("2-3 4-5 1-2")) assertFalse(state.isLegal(Action.Snip(line)), "$line")
        assertEquals(Unusable.NO_OWN_LINE, game(blue = "2-3", redCharms = listOf(Charm.SNIP)).unusable(Charm.SNIP))
    }

    @Test
    fun aSnippedFoggedLineIsNoLongerFogged() {
        val state = game(red = "0-1", fog = "0-1", redCharms = listOf(Charm.SNIP)).use(Action.Snip(Line(0, 1)))
        assertFalse(state.isFogged(Line(0, 1)))
        assertEquals(0, state.fog)
    }

    @Test
    fun withNoSafeLineLeftACharmStillSavesYou() {
        // Red owns every line from point 0, so any other line closes a red triangle.
        val state = game(red = "0-1 0-2 0-3 0-4 0-5", blue = "1-2 1-3 2-4", redCharms = listOf(Charm.SNIP))
        assertTrue(state.safeLines(red).isEmpty())
        assertNull(state.unusable(Charm.SNIP))
        val after = state.use(Action.Snip(Line(0, 5)))
        assertFalse(after.isOver)
    }

    // Firefly

    @Test
    fun fireflyDoesntUseYourTurn() {
        val state = game(red = "0-1", redCharms = listOf(Charm.FIREFLY, Charm.SNIP))
        assertEquals(listOf(Action.Firefly), state.charmUses(Charm.FIREFLY))
        val after = state.use(Action.Firefly)
        assertEquals(red, after.toMove)
        assertEquals(listOf(Charm.SNIP), after.charmsInHand(red))
        assertEquals(state.mask(red), after.mask(red))
        // The same turn goes on: a line or another charm.
        assertTrue(after.isLegal(Action.Draw(Line(2, 3))))
        assertTrue(after.isLegal(Action.Snip(Line(0, 1))))
    }

    // Gnome

    @Test
    fun gnomeMovesAnyLineToAFreePathAndItKeepsItsOwner() {
        val state = game(red = "0-1", blue = "2-3", redCharms = listOf(Charm.GNOME, Charm.GNOME))
        val mine = state.use(Action.Gnome(Line(0, 1), Line(4, 5)))
        assertEquals(lines("4-5"), mine.linesOf(red))
        assertTrue(mine.isFree(Line(0, 1)))
        assertEquals(blue, mine.toMove)
        val theirs = state.use(Action.Gnome(Line(2, 3), Line(0, 5)))
        assertEquals(lines("0-5"), theirs.linesOf(blue))
        assertEquals(lines("0-1"), theirs.linesOf(red))
        assertEquals(listOf(Charm.GNOME), theirs.charmsInHand(red), "one of the two is spent")
    }

    @Test
    fun gnomeCantMovePebblesOrMoveOntoATakenPath() {
        val state = game(red = "0-1", blue = "2-3", pebbles = "4-5", redCharms = listOf(Charm.GNOME))
        assertFalse(state.isLegal(Action.Gnome(Line(4, 5), Line(0, 5))), "a pebble")
        assertFalse(state.isLegal(Action.Gnome(Line(1, 2), Line(0, 5))), "a free path isn't a line")
        assertFalse(state.isLegal(Action.Gnome(Line(0, 1), Line(2, 3))), "onto a drawn line")
        assertFalse(state.isLegal(Action.Gnome(Line(0, 1), Line(4, 5))), "onto a pebble")
        assertFalse(state.isLegal(Action.Gnome(Line(0, 1), Line(0, 1))), "onto itself")
        val uses = state.charmUses(Charm.GNOME).map { it as Action.Gnome }
        assertEquals(setOf(Line(0, 1), Line(2, 3)), uses.map { it.from }.toSet())
        assertTrue(uses.all { state.isFree(it.to) })
    }

    @Test
    fun gnomeCantCloseATriangleForTheLinesOwner() {
        // Red 0-1 0-2: moving red's 3-4 onto 1-2 would close red's 0-1-2. Moving blue's 3-4 there is fine.
        val reds = game(red = "0-1 0-2 3-4", redCharms = listOf(Charm.GNOME))
        assertFalse(reds.isLegal(Action.Gnome(Line(3, 4), Line(1, 2))))
        val blues = game(red = "0-1 0-2", blue = "3-4", redCharms = listOf(Charm.GNOME))
        assertTrue(blues.isLegal(Action.Gnome(Line(3, 4), Line(1, 2))))
        // Red 0-1 1-2: moving 0-1 to 0-2 leaves 0-2 1-2, no triangle, because the moved line leaves 0-1.
        val slide = game(red = "0-1 1-2", redCharms = listOf(Charm.GNOME))
        assertTrue(slide.isLegal(Action.Gnome(Line(0, 1), Line(0, 2))))
    }

    @Test
    fun aGnomedFoggedLineStaysFogged() {
        val state = game(red = "0-1", blue = "2-3", fog = "2-3", redCharms = listOf(Charm.GNOME)).use(Action.Gnome(Line(2, 3), Line(4, 5)))
        assertTrue(state.isFogged(Line(4, 5)))
        assertFalse(state.isFogged(Line(2, 3)))
        assertEquals(blue, state.ownerOf(Line(4, 5)))
    }

    @Test
    fun gnomeNeedsALineThatCanMove() {
        assertEquals(Unusable.NO_DRAWN_LINE, game(redCharms = listOf(Charm.GNOME)).unusable(Charm.GNOME))
        // 4 points, one free path, 2-3. Red's lines make two wedges on it, 0-2 0-3 and 1-2 1-3, so
        // whichever line moves there, the other wedge closes a red triangle.
        val blocked = game(red = "0-2 0-3 1-2 1-3", pebbles = "0-1", redCharms = listOf(Charm.GNOME), points = 4)
        assertEquals(lines("2-3"), blocked.freeLines())
        assertEquals(Unusable.EVERY_TARGET_CLOSES_A_TRIANGLE, blocked.unusable(Charm.GNOME))
        assertEquals(emptyList(), blocked.charmUses(Charm.GNOME))
    }

    // Magpie

    @Test
    fun magpieGivesOneOfYourLinesToTheOpponent() {
        val state = game(red = "0-1 2-3", blue = "4-5", redCharms = listOf(Charm.MAGPIE)).use(Action.Magpie(Line(0, 1)))
        assertEquals(blue, state.ownerOf(Line(0, 1)))
        assertEquals(lines("2-3"), state.linesOf(red))
        assertEquals(blue, state.toMove)
    }

    @Test
    fun magpieCantCloseTheOpponentsTriangleOrTakeTheirLines() {
        // Blue 0-2 1-2: red's 0-1 would close blue's 0-1-2.
        val state = game(red = "0-1 3-4", blue = "0-2 1-2", redCharms = listOf(Charm.MAGPIE))
        assertFalse(state.isLegal(Action.Magpie(Line(0, 1))))
        assertFalse(state.isLegal(Action.Magpie(Line(0, 2))), "the opponent's line")
        assertEquals(listOf(Action.Magpie(Line(3, 4))), state.charmUses(Charm.MAGPIE))
        val stuck = game(red = "0-1", blue = "0-2 1-2", redCharms = listOf(Charm.MAGPIE))
        assertEquals(Unusable.EVERY_TARGET_CLOSES_A_TRIANGLE, stuck.unusable(Charm.MAGPIE))
        assertEquals(Unusable.NO_OWN_LINE, game(blue = "0-2", redCharms = listOf(Charm.MAGPIE)).unusable(Charm.MAGPIE))
    }

    @Test
    fun aMagpiedLineIsNoLongerFogged() {
        val state = game(red = "0-1", fog = "0-1", redCharms = listOf(Charm.MAGPIE)).use(Action.Magpie(Line(0, 1)))
        assertEquals(blue, state.ownerOf(Line(0, 1)))
        assertFalse(state.isFogged(Line(0, 1)))
    }

    // Pebble

    @Test
    fun pebbleBlocksAFreePath() {
        val state = game(red = "0-1", redCharms = listOf(Charm.PEBBLE))
        assertFalse(state.isLegal(Action.Pebble(Line(0, 1))), "a drawn line")
        val after = state.use(Action.Pebble(Line(2, 3)))
        assertTrue(after.isPebble(Line(2, 3)))
        assertFalse(after.isFree(Line(2, 3)))
        assertEquals(blue, after.toMove)
        assertFalse(after.isLegal(Action.Draw(Line(2, 3))))
        assertEquals(state.freeLines().map(Action::Pebble), state.charmUses(Charm.PEBBLE))
    }

    @Test
    fun aPebbleOnTheLastFreePathEndsInADraw() {
        // 4 points: 5 lines drawn, red can't draw 2-3 without closing 0-2-3 or 1-2-3.
        val state = game(red = "0-2 0-3", blue = "0-1 1-2 1-3", redCharms = listOf(Charm.PEBBLE), points = 4)
        assertEquals(lines("2-3"), state.freeLines())
        assertTrue(state.safeLines(red).isEmpty())
        val after = state.use(Action.Pebble(Line(2, 3)))
        assertEquals(Ending.Draw, after.ending)
    }

    // Snooze

    @Test
    fun snoozeSkipsYourTurnOncePerGame() {
        val state = game(red = "0-1", redCharms = listOf(Charm.SNOOZE, Charm.SNOOZE))
        val after = state.use(Action.Snooze)
        assertEquals(blue, after.toMove)
        assertEquals(state.mask(red), after.mask(red))
        assertEquals(state.mask(blue), after.mask(blue))
        assertTrue(after.hasSnoozed(red))
        val back = after.play("4-5")
        assertEquals(listOf(Charm.SNOOZE), back.charmsInHand(red))
        assertEquals(Unusable.SNOOZE_USED, back.unusable(Charm.SNOOZE))
        assertFalse(back.isLegal(Action.Snooze))
    }

    @Test
    fun eachSideHasItsOwnSnooze() {
        val state = game(redCharms = listOf(Charm.SNOOZE), blueCharms = listOf(Charm.SNOOZE)).use(Action.Snooze)
        assertNull(state.unusable(Charm.SNOOZE))
        assertEquals(red, state.use(Action.Snooze).toMove)
    }

    // Twin Spin

    @Test
    fun twinSpinMakesTheOpponentDrawTwoLines() {
        val state = game(redCharms = listOf(Charm.TWIN_SPIN)).use(Action.TwinSpin)
        assertEquals(blue, state.toMove)
        assertEquals(2, state.twinSpinLines)
        val first = state.play("0-1")
        assertEquals(blue, first.toMove, "blue draws again")
        assertEquals(1, first.twinSpinLines)
        val second = first.play("2-3")
        assertEquals(red, second.toMove)
        assertEquals(0, second.twinSpinLines)
        assertEquals(lines("0-1 2-3"), second.linesOf(blue))
    }

    @Test
    fun ifTheFirstOfTheTwoLinesClosesATriangleTheyLoseAtOnce() {
        val state = game(red = "3-4", blue = "0-1 0-2", redCharms = listOf(Charm.TWIN_SPIN)).use(Action.TwinSpin)
        val result = state.apply(Action.Draw(Line(1, 2)))
        assertIs<MoveResult.TriangleClosed>(result)
        assertEquals(blue, result.loser)
        assertTrue(result.state.isOver)
    }

    @Test
    fun noCharmsDuringATwinSpunTurn() {
        val hand = Charm.entries.toList()
        val state = game(red = "0-1", blue = "2-3", redCharms = listOf(Charm.TWIN_SPIN), blueCharms = hand).use(Action.TwinSpin)
        for (charm in hand) {
            assertEquals(Unusable.TWIN_SPIN_TURN, state.unusable(charm), "$charm")
            assertEquals(emptyList(), state.charmUses(charm))
        }
        val second = state.play("4-5")
        for (charm in hand) assertEquals(Unusable.TWIN_SPIN_TURN, second.unusable(charm), "$charm on the second line")
        val after = second.play("0-5")
        // Red's turn now, then blue's charms are back.
        assertEquals(red, after.toMove)
        assertNull(after.play("1-4").unusable(Charm.SNIP))
    }

    @Test
    fun twinSpinNeedsTwoFreeLines() {
        val state = game(red = "0-2 0-3", blue = "0-1 1-2 1-3", redCharms = listOf(Charm.TWIN_SPIN), points = 4)
        assertEquals(1, state.freeLines().size)
        assertEquals(Unusable.TOO_FEW_FREE_LINES, state.unusable(Charm.TWIN_SPIN))
    }

    // Every charm

    @Test
    fun aCharmYouDontHoldCantBeUsed() {
        val state = game(red = "0-1", redCharms = listOf(Charm.SNIP), blueCharms = listOf(Charm.GNOME))
        for (charm in Charm.entries - Charm.SNIP) assertEquals(Unusable.NOT_IN_HAND, state.unusable(charm), "$charm")
        assertFailsWith<IllegalArgumentException> { state.apply(Action.Gnome(Line(0, 1), Line(2, 3))) }
    }

    @Test
    fun noCharmsOnceTheGameIsOver() {
        val over = game(red = "0-1 0-2", blue = "3-4", redCharms = Charm.entries.toList()).play("1-2")
        assertTrue(over.isOver)
        for (charm in Charm.entries) assertEquals(Unusable.GAME_OVER, over.unusable(charm))
    }

    @Test
    fun everyCharmButFireflyEndsTheTurn() {
        val state = game(red = "0-1 2-3", blue = "4-5", redCharms = Charm.entries.toList())
        for (charm in Charm.entries) {
            for (use in state.charmUses(charm)) {
                val after = state.use(use)
                assertEquals(if (charm == Charm.FIREFLY) red else blue, after.toMove, "$use")
                assertEquals(Charm.entries - charm, after.charmsInHand(red), "$use spends only its charm")
                assertEquals(Turn(red, use), after.history.last())
            }
        }
    }

    /**
     * Over random games where both sides use charms at random: no charm ever closes a triangle, a
     * charm is usable exactly when it has a use, and every listed use is legal.
     */
    @Test
    fun noCharmEverClosesATriangle() {
        val random = Random(8)
        var charmsUsed = 0
        for (n in Board.POINT_COUNTS) {
            repeat(400) {
                var state = randomCharmSettings(n, random).newGame()
                while (!state.isOver) {
                    for (charm in Charm.entries) {
                        val uses = state.charmUses(charm)
                        assertEquals(state.unusable(charm) == null, uses.isNotEmpty(), "$charm in $state")
                        assertTrue(uses.all(state::isLegal))
                    }
                    val action = randomAction(state, random)
                    val result = state.apply(action)
                    if (action is Action.UseCharm) {
                        charmsUsed++
                        assertIs<MoveResult.CharmUsed>(result)
                        for (player in Player.entries) assertNull(state.board.triangleIn(result.state.mask(player)), "$action in $state")
                        assertEquals(0, result.state.fog and (result.state.mask(red) or result.state.mask(blue)).inv())
                    }
                    state = result.state
                }
            }
        }
        assertTrue(charmsUsed > 1000, "only $charmsUsed charms used")
    }
}

/** Random start settings where both sides hold a few charms. */
fun randomCharmSettings(points: Int, random: Random): GameSettings {
    val settings = randomSettings(points, random)
    fun hand() = List(random.nextInt(4)) { Charm.entries.random(random) }
    return settings.copy(charms = mapOf(Player.RED to hand(), Player.BLUE to hand()).filterValues { it.isNotEmpty() })
}

/** A random legal action: a charm use half the time when there is one, else a free line. */
fun randomAction(state: GameState, random: Random): Action {
    val uses = state.charmsInHand(state.toMove).distinct().flatMap(state::charmUses)
    return if (uses.isNotEmpty() && random.nextBoolean()) uses.random(random) else Action.Draw(state.freeLines().random(random))
}
