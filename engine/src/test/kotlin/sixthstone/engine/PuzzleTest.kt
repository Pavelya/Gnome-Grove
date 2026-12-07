package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PuzzleTest {
    @Test
    fun textRoundTrips() {
        for (text in listOf(
            "points=6 move=R red=0-1,0-5,1-3,1-4,3-5 blue=0-3,1-2,1-5,2-3,2-4 answer=4-5",
            "points=6 move=B red=0-1,0-4,1-5,2-3,4-5 blue=0-3,1-3,2-4,3-5 pebbles=2-5,3-4 answer=0-2",
            "points=6 move=B red=1-5,2-5,3-4,4-5 blue=0-1,0-3,0-5 charm=gnome answer=gnome:3-4>3-5",
            "points=6 move=R red=0-1 answer=twin-spin",
        )) {
            assertEquals(text, Puzzle.parse(text).toText())
        }
        val puzzle = Puzzle.parse("points=6 move=B red=1-5,2-5,3-4,4-5 blue=0-1,0-3,0-5 charm=gnome answer=gnome:3-4>3-5")
        assertEquals(Player.BLUE, puzzle.toMove)
        assertEquals(Charm.GNOME, puzzle.charm)
        assertEquals(Action.Gnome(Line(3, 4), Line(3, 5)), puzzle.answer)
        val state = puzzle.start()
        assertEquals(Player.BLUE, state.toMove)
        assertEquals(listOf(Charm.GNOME), state.charmsInHand(Player.BLUE))
        assertEquals(emptyList(), state.charmsInHand(Player.RED))
    }

    @Test
    fun badTextIsRefused() {
        assertFailsWith<IllegalArgumentException> { Puzzle.parse("points=6 move=R red=0-1") }
        assertFailsWith<IllegalArgumentException> { Puzzle.parse("points=6 move=R red=0-1 answer=0-2 colour=red") }
        assertFailsWith<IllegalArgumentException> { Puzzle.parse("move=R points=6 red=0-1 answer=0-2") }
        assertFailsWith<IllegalArgumentException> { Puzzle.parse("points=6 move=X answer=0-2") }
    }

    @Test
    fun aListSkipsCommentsAndEmptyLines() {
        val list = Puzzle.parseList("# a comment\n\npoints=6 move=R red=0-1 answer=0-2\n  \npoints=5 move=B answer=1-2\n")
        assertEquals(listOf(6, 5), list.map { it.points })
    }

    /**
     * On positions from random games, "wins within 2 of its own turns" is exactly what the plain
     * solver calls a win in 4 lines or fewer: the mover's line, a reply, the mover's line, and the
     * opponent's forced triangle.
     */
    @Test
    fun winningWithinTwoTurnsIsAWinInFourLines() {
        val board = Board.of(6)
        val solver = Solver(board)
        val random = Random(5)
        var checked = 0
        repeat(300) {
            var state = GameSettings(6).newGame()
            val stop = random.nextInt(3, 12)
            while (!state.isOver && state.history.size < stop) {
                val safe = state.safeLines(state.toMove).ifEmpty { state.freeLines() }
                state = state.apply(Action.Draw(safe.random(random))).state
            }
            if (state.isOver) return@repeat
            for ((line, value) in solver.lineValues(state)) {
                val quick = value.outcome == Outcome.WIN && value.linesToEnd <= 4
                assertEquals(quick, PuzzleChecker.winsWithin(state, Action.Draw(line), 2), "$state, $line: $value")
                checked++
            }
        }
        assertTrue(checked > 1_000, "only $checked lines checked")
    }

    @Test
    fun positionsThatAreNoPuzzle() {
        val checker = PuzzleChecker()
        // Too few lines.
        assertNull(checker.answer(GameSettings(6).newGame()))
        val puzzle = Puzzle.parse("points=6 move=R red=0-1,0-5,1-3,1-4,3-5 blue=0-3,1-2,1-5,2-3,2-4 answer=4-5")
        assertEquals(puzzle.answer, checker.answer(puzzle.start()))
        assertFalse(checker.check(puzzle.copy(answer = Action.Draw(Line(0, 2)))))
        // A line wins in 2 without the charm, so a puzzle doesn't hand it over.
        assertNull(checker.answer(puzzle.copy(charm = Charm.SNIP).start()))
    }

    @Test
    fun aShapeIgnoresHowThePointsAreNumbered() {
        val checker = PuzzleChecker()
        val puzzle = Puzzle.parse("points=6 move=B red=0-1,0-4,1-5,2-3,4-5 blue=0-3,1-3,2-4,3-5 pebbles=2-5,3-4 answer=0-2")
        val turned = puzzle.copy(
            lines = puzzle.lines.mapValues { (_, lines) -> lines.map { turn(it) } },
            pebbles = puzzle.pebbles.map { turn(it) },
            answer = Action.Draw(turn((puzzle.answer as Action.Draw).line)),
        )
        assertEquals(checker.shape(puzzle), checker.shape(turned))
        assertTrue(checker.check(turned))
        val withCharm = puzzle.copy(charm = Charm.SNIP)
        assertTrue(checker.shape(puzzle) != checker.shape(withCharm))
    }

    // Each point one place clockwise on 6 points.
    private fun turn(line: Line) = Line.between((line.a + 1) % 6, (line.b + 1) % 6)
}
