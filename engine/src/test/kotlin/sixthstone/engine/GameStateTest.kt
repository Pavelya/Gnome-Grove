package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The rules of "A turn" and "Special lines" in docs/start-here.md. */
class GameStateTest {
    private val six = GameSettings(points = 6).newGame()

    @Test
    fun aGameStartsEmptyWithTheChosenStarter() {
        for (n in Board.POINT_COUNTS) {
            for (first in Player.entries) {
                val state = GameSettings(points = n, first = first).newGame()
                assertEquals(first, state.toMove)
                assertEquals(Board.of(n).lines, state.freeLines())
                assertFalse(state.isOver)
                assertTrue(state.history.isEmpty())
            }
        }
    }

    @Test
    fun aTurnDrawsOneLineInTheMoversColourThenTheOtherSideMoves() {
        val result = six.apply(Action.Draw(Line(0, 1)))
        assertIs<MoveResult.LineDrawn>(result)
        assertEquals(Player.RED, result.by)
        val state = result.state
        assertEquals(Player.RED, state.ownerOf(Line(0, 1)))
        assertEquals(Player.BLUE, state.toMove)
        assertEquals(listOf(Turn(Player.RED, Action.Draw(Line(0, 1)))), state.history)
        val next = state.play("2-3")
        assertEquals(Player.BLUE, next.ownerOf(Line(2, 3)))
        assertEquals(Player.RED, next.toMove)
        assertEquals(14, state.freeLines().size)
    }

    @Test
    fun onlyFreeLinesOnTheBoardCanBeDrawn() {
        val state = GameSettings(points = 6, pebbles = lines("4-5")).newGame().play("0-1")
        assertFalse(state.isLegal(Action.Draw(Line(0, 1))), "already drawn")
        assertFalse(state.isLegal(Action.Draw(Line(4, 5))), "under a pebble")
        assertFalse(state.isLegal(Action.Draw(Line(0, 6))), "not on a 6-point board")
        assertFailsWith<IllegalArgumentException> { state.apply(Action.Draw(Line(0, 1))) }
        assertTrue(state.isLegal(Action.Draw(Line(1, 2))))
    }

    @Test
    fun closingYourOwnTriangleLoses() {
        // Red 0-1, 0-2; Blue elsewhere; Red closes 0-1-2.
        val result = six.play("0-1 3-4 0-2 4-5").apply(Action.Draw(Line(1, 2)))
        assertIs<MoveResult.TriangleClosed>(result)
        assertEquals(Player.RED, result.loser)
        assertEquals(Player.BLUE, result.winner)
        assertEquals(Triangle(0, 1, 2), result.triangle)
        assertEquals(Ending.TriangleClosed(Player.RED, Line(1, 2), Triangle(0, 1, 2)), result.state.ending)
        assertEquals(Player.BLUE, result.state.winner)
        assertTrue(result.state.isOver)
        assertTrue(result.state.freeLines().isNotEmpty(), "the game ends at once, lines left or not")
        assertFalse(result.state.isLegal(Action.Draw(Line(3, 5))), "nothing can be played after the end")
    }

    @Test
    fun aTriangleOfMixedColoursDoesNotCount() {
        // Red 0-1, Blue 0-2, Red 1-2: the triangle 0-1-2 is complete but not in one colour.
        val state = six.play("0-1 0-2 1-2")
        assertFalse(state.isOver)
        // Blue closing a triangle with two red lines is fine too.
        val after = state.play("3-4 1-5 0-5")
        assertFalse(after.isOver)
    }

    @Test
    fun linesThatCrossOnScreenMakeNoCorners() {
        // Red draws the three long diagonals, which all cross in the middle; Blue plays around the rim.
        val state = six.play("0-3 0-1 1-4 2-3 2-5")
        assertFalse(state.isOver)
        assertEquals(lines("0-3 1-4 2-5"), state.linesOf(Player.RED))
    }

    @Test
    fun withNoSafeLineAPlayerMustStillDrawAndLose() {
        // 4 points. Red holds 0-1, 0-2, 1-3 and Blue 2-3: both free lines, 0-3 and 1-2, close a red triangle.
        val settings = GameSettings(
            points = 4,
            lines = mapOf(Player.RED to lines("0-1 0-2 1-3"), Player.BLUE to lines("2-3")),
        )
        val state = settings.newGame()
        assertEquals(lines("0-3 1-2"), state.freeLines())
        assertTrue(state.safeLines(Player.RED).isEmpty())
        assertFalse(state.isOver, "having no safe line doesn't end the game")
        for (line in state.freeLines()) {
            assertTrue(state.isLegal(Action.Draw(line)))
            val result = state.apply(Action.Draw(line))
            assertIs<MoveResult.TriangleClosed>(result)
            assertEquals(Player.BLUE, result.state.winner)
        }
    }

    @Test
    fun safeLinesAreFreeLinesThatCloseNoOwnTriangle() {
        val state = six.play("0-1 3-4 0-2 3-5")
        assertEquals(Player.RED, state.toMove)
        assertTrue(state.closesTriangle(Player.RED, Line(1, 2)))
        assertFalse(state.closesTriangle(Player.BLUE, Line(1, 2)))
        assertEquals(state.freeLines() - Line(1, 2), state.safeLines(Player.RED))
        assertEquals(state.freeLines() - Line(4, 5), state.safeLines(Player.BLUE))
    }

    @Test
    fun fourPointsCanEndInADraw() {
        // Red draws the path 0-1-2-3 and Blue the rest; neither holds a triangle.
        val state = GameSettings(points = 4).newGame().play("0-1 0-2 1-2 1-3 2-3")
        val result = state.apply(Action.Draw(Line(0, 3)))
        assertIs<MoveResult.Draw>(result)
        assertEquals(Ending.Draw, result.state.ending)
        assertNull(result.state.winner)
        assertTrue(result.state.isOver)
    }

    @Test
    fun fivePointsCanEndInADraw() {
        // Red draws the pentagon, Blue the star inside it.
        val state = GameSettings(points = 5).newGame().play("0-1 0-2 1-2 0-3 2-3 1-3 3-4 1-4 0-4 2-4")
        assertEquals(Ending.Draw, state.ending)
    }

    /** Every full colouring of 6 or 7 points holds a triangle (RamseyTest), so these games never draw. */
    @Test
    fun sixAndSevenPointsNeverEndInADraw() {
        val random = Random(67)
        for (n in listOf(6, 7)) {
            repeat(2_000) {
                val end = GameSettings(points = n).newGame().playRandomly(random)
                assertIs<Ending.TriangleClosed>(end.ending, "n=$n: $end")
            }
        }
    }

    @Test
    fun fourAndFivePointGamesEndInAWinOrADraw() {
        val random = Random(45)
        for (n in listOf(4, 5)) {
            val endings = (1..2_000).map { GameSettings(points = n).newGame().playRandomly(random).ending }
            assertTrue(endings.any { it == Ending.Draw }, "n=$n")
            assertTrue(endings.any { it is Ending.TriangleClosed }, "n=$n")
        }
    }

    @Test
    fun aPebbleBelongsToNobodyAndNeverCountsTowardATriangle() {
        // A pebble on 1-2; Red holds 0-1 and 0-2, which would make 0-1-2 with it.
        val settings = GameSettings(points = 6, pebbles = lines("1-2"), lines = mapOf(Player.RED to lines("0-1 0-2")))
        val state = settings.newGame()
        assertNull(state.ownerOf(Line(1, 2)))
        assertTrue(state.isPebble(Line(1, 2)))
        assertFalse(state.isFree(Line(1, 2)))
        assertFalse(Line(1, 2) in state.safeLines(Player.RED))
        assertFalse(Line(1, 2) in state.freeLines())
        // Pebbles stay put for the whole game.
        val end = state.playRandomly(Random(1))
        assertTrue(end.isPebble(Line(1, 2)))
        assertNull(end.ownerOf(Line(1, 2)))
    }

    /**
     * With a pebble, 6 points can end in a draw: the pentagon colouring on points 0 to 4, point 5
     * copying point 0, and a pebble on 0-5. The rules page says 6 points never draws; that holds
     * only without pebbles.
     */
    @Test
    fun withAPebbleSixPointsCanEndInADraw() {
        val state = GameSettings(points = 6, pebbles = lines("0-5")).newGame()
            .play("0-1 0-2 1-2 0-3 2-3 1-3 3-4 1-4 0-4 2-4 1-5 2-5 4-5 3-5")
        assertEquals(Ending.Draw, state.ending)
    }

    @Test
    fun startLinesArePlacedForTheirOwners() {
        val settings = GameSettings(
            points = 5,
            first = Player.BLUE,
            lines = mapOf(Player.RED to lines("0-1"), Player.BLUE to lines("1-2 3-4")),
            pebbles = lines("0-4"),
        )
        val state = settings.newGame()
        assertEquals(Player.BLUE, state.toMove)
        assertEquals(lines("0-1"), state.linesOf(Player.RED))
        assertEquals(lines("1-2 3-4"), state.linesOf(Player.BLUE))
        assertEquals(6, state.freeLines().size)
    }

    @Test
    fun badStartsAreRefused() {
        fun start(settings: GameSettings) = assertFailsWith<IllegalArgumentException> { settings.newGame() }
        start(GameSettings(points = 3))
        start(GameSettings(points = 6, lines = mapOf(Player.RED to lines("0-6"))))
        start(GameSettings(points = 6, lines = mapOf(Player.RED to lines("0-1"), Player.BLUE to lines("0-1"))))
        start(GameSettings(points = 6, lines = mapOf(Player.RED to lines("0-1")), pebbles = lines("0-1")))
        start(GameSettings(points = 6, lines = mapOf(Player.RED to lines("0-1 0-2 1-2"))))
        start(GameSettings(points = 6, fogged = lines("0-1")))
    }

    @Test
    fun fogChangesNoRule() {
        // Blue's 0-1 and 0-2 are fogged; Blue drawing 1-2 still closes Blue's triangle.
        val settings = GameSettings(
            points = 6,
            first = Player.BLUE,
            lines = mapOf(Player.BLUE to lines("0-1 0-2")),
            fogged = lines("0-1 0-2"),
        )
        val state = settings.newGame()
        assertTrue(state.isFogged(Line(0, 1)))
        assertEquals(Player.BLUE, state.ownerOf(Line(0, 1)))
        assertTrue(state.closesTriangle(Player.BLUE, Line(1, 2)))
        val result = state.apply(Action.Draw(Line(1, 2)))
        assertIs<MoveResult.TriangleClosed>(result)
        assertEquals(Player.RED, result.winner)
    }

    @Test
    fun charmsInHandAreKeptButCantBeUsedYet() {
        val settings = GameSettings(points = 6, charms = mapOf(Player.RED to listOf(Charm.SNIP, Charm.FIREFLY)))
        val state = settings.newGame().play("0-1 2-3")
        assertEquals(listOf(Charm.SNIP, Charm.FIREFLY), state.charmsInHand(Player.RED))
        assertEquals(emptyList(), state.charmsInHand(Player.BLUE))
    }

    @Test
    fun everyGameEndsWithinOneLinePerTurn() {
        val random = Random(99)
        for (n in Board.POINT_COUNTS) {
            repeat(500) {
                val end = randomSettings(n, random).newGame().playRandomly(random)
                assertTrue(end.isOver)
                assertTrue(end.history.size <= Board.of(n).lineCount)
                // Turns alternate, starting with the starter.
                end.history.forEachIndexed { i, turn ->
                    assertEquals(if (i % 2 == 0) end.history[0].player else end.history[0].player.opponent, turn.player)
                }
            }
        }
    }
}
