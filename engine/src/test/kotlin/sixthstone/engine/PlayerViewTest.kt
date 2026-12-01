package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Fog: "Settled gaps" and "Special lines" in docs/start-here.md. */
class PlayerViewTest {
    // Red is the player, Blue the computer. Blue's 0-1 and 0-2 are fogged, its 3-4 is not; Red's
    // own 2-5 is fogged too, and 4-5 holds a pebble.
    private val state = GameSettings(
        points = 6,
        lines = mapOf(Player.RED to lines("1-3 2-5"), Player.BLUE to lines("0-1 0-2 3-4")),
        pebbles = lines("4-5"),
        fogged = lines("0-1 0-2 2-5"),
    ).newGame()

    @Test
    fun fogHidesTheOwnerOfTheOpponentsLinesOnly() {
        val view = state.view(Player.RED)
        assertEquals(Seen.FOGGED, view.seen(Line(0, 1)))
        assertEquals(Seen.FOGGED, view.seen(Line(0, 2)))
        assertEquals(Seen.THEIRS, view.seen(Line(3, 4)))
        assertEquals(Seen.MINE, view.seen(Line(1, 3)))
        assertEquals(Seen.MINE, view.seen(Line(2, 5)), "the player sees their own fogged lines")
        assertEquals(Seen.PEBBLE, view.seen(Line(4, 5)))
        assertEquals(Seen.FREE, view.seen(Line(1, 2)))
    }

    @Test
    fun eachSideSeesItsOwnLines() {
        val view = state.view(Player.BLUE)
        assertEquals(Seen.MINE, view.seen(Line(0, 1)))
        assertEquals(Seen.FOGGED, view.seen(Line(2, 5)))
        assertEquals(Seen.THEIRS, view.seen(Line(1, 3)))
    }

    @Test
    fun theDangerCheckDoesNotSeeThroughFog() {
        // Blue's fogged 0-1 and 0-2 make 1-2 deadly for Blue, but Red can't see that.
        assertTrue(state.closesTriangle(Player.BLUE, Line(1, 2)))
        val view = state.view(Player.RED)
        assertFalse(view.isDanger(Line(1, 2), Player.BLUE))
        assertFalse(Line(1, 2) in view.dangerLines(Player.BLUE))
        assertTrue(Line(1, 2) in view.safeLines(Player.BLUE))
        // Blue itself sees it.
        assertTrue(state.view(Player.BLUE).isDanger(Line(1, 2)))
    }

    @Test
    fun theDangerCheckSeesOnlyVisibleLines() {
        // Red draws 0-5, then Blue draws 0-3 (not fogged): with Blue's visible 3-4, 0-4 is now deadly for Blue.
        val after = state.play("0-5 0-3")
        val view = after.view(Player.RED)
        assertTrue(view.isDanger(Line(0, 4), Player.BLUE), "0-3 and 3-4 are both visible")
        assertFalse(view.isDanger(Line(1, 2), Player.BLUE), "0-1 and 0-2 are fogged")
        // A fogged line isn't free in anyone's view.
        assertFalse(Line(0, 1) in view.safeLines(Player.RED))
    }

    /** The viewer sees all of their own lines, so their own danger warning is exact. */
    @Test
    fun theViewersOwnDangerWarningIsExact() {
        val random = Random(3)
        repeat(300) {
            var game = randomSettings(6, random).newGame()
            while (!game.isOver) {
                for (viewer in Player.entries) {
                    val view = game.view(viewer)
                    assertEquals(game.freeLines().filter { game.closesTriangle(viewer, it) }, view.dangerLines())
                    assertEquals(game.safeLines(viewer), view.safeLines())
                }
                game = game.apply(Action.Draw(game.freeLines().random(random))).state
            }
        }
    }
}
