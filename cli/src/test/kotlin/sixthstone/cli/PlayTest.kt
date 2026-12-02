package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.ComputerSettings
import sixthstone.engine.GameRecord
import sixthstone.engine.GameState
import sixthstone.engine.Line
import sixthstone.engine.Player
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayTest {
    /**
     * A person who types every line of the board in order, each one twice, over and over. Asked
     * whether to close their own triangle, the repeat answers no; after a line is drawn, the
     * repeat is "already drawn". So each turn they draw a free safe line while one is left.
     */
    private fun typist(points: Int): String {
        val lines = Board.of(points).lines.joinToString("\n") { "${it.a} ${it.b}\n${it.a} ${it.b}" }
        return List(10) { lines }.joinToString("\n") + "\n"
    }

    private fun game(options: PlayOptions, input: String): Pair<String, GameState> {
        val out = StringBuilder()
        val state = play(options, input.reader().buffered(), out)
        return out.toString() to state
    }

    @Test
    fun aPersonPlaysAWholeGameOnFiveAndSixPoints() {
        for (points in listOf(5, 6)) {
            for (personFirst in listOf(true, false)) {
                val (text, state) = game(PlayOptions(points = points, personFirst = personFirst, seed = 11), typist(points))
                assertTrue(state.isOver, text)
                assertContains(text, "Record: sim/1 points=$points")
                assertTrue(listOf("You win!", "The computer wins.", "a draw.").any { it in text }, text)
            }
        }
    }

    @Test
    fun aPersonPlaysAWholeGameAgainstAComputerThatHoldsOut() {
        val options = PlayOptions.parse(listOf("--first", "computer", "--k", "1", "--hold-out", "--seed", "15"), defaultSeed = 1)
        val (text, state) = game(options, typist(6))
        assertTrue(state.isOver, text)
        assertContains(text, "Computer: best-move share 100%, holds out when losing. Seed 15.")
    }

    @Test
    fun aPersonPlaysAWholeGameOnSevenPoints() {
        val (text, state) = game(PlayOptions(points = 7, seed = 12), typist(7))
        assertTrue(state.isOver, text)
        assertContains(text, "Computer: best-move share 50%. Seed 12.")
    }

    @Test
    fun theRecordReplaysTheGame() {
        val options = PlayOptions(points = 6, seed = 13)
        val (text, state) = game(options, typist(6))
        val record = GameRecord.parse(text.lines().single { it.startsWith("Record: ") }.removePrefix("Record: "))
        assertEquals(state, record.replay())
        assertEquals(13, record.settings.seed)
    }

    @Test
    fun theSameSeedAndLinesGiveTheSameGame() {
        val options = PlayOptions(points = 6, computer = ComputerSettings(0.5, 0.2), seed = 14)
        assertEquals(game(options, typist(6)).first, game(options, typist(6)).first)
        val games = (1L..5L).map { game(options.copy(seed = it), typist(6)).second.history }.toSet()
        assertTrue(games.size > 1, "Five seeds gave the same game")
    }

    @Test
    fun thePersonIsAskedBeforeClosingTheirOwnTriangle() {
        // Red has 0-1 and 0-2; 1-2 would close 0-1-2.
        val input = "0 1\n0 2\n1 2\nn\nq\n"
        // The computer's lines depend on the seed; keep the games where it left 0-2 and 1-2 free.
        val games = (1L..20L).map { game(PlayOptions(points = 6, computer = ComputerSettings(0.0), seed = it), input) }
            .filter { (_, state) -> state.linesOf(Player.RED) == listOf(Line(0, 1), Line(0, 2)) && state.isFree(Line(1, 2)) }
        assertTrue(games.isNotEmpty())
        for ((text, state) in games) {
            assertContains(text, "1-2 closes your triangle 0-1-2 and loses. Draw it anyway?")
            assertFalse(state.isOver)
        }
    }

    @Test
    fun badInputIsExplainedAndQuittingStops() {
        val (text, state) = game(PlayOptions(seed = 1), "hello\n0 9\n2 2\nq\n")
        assertEquals(3, text.split("Type two different points from 0 to 5").size - 1)
        assertContains(text, "Game stopped.")
        assertFalse(state.isOver)
    }

    @Test
    fun linesAreReadInSeveralForms() {
        val board = Board.of(6)
        for (text in listOf("0 3", "3 0", "0-3", "0,3", "03", " 0  3 ")) assertEquals(Line(0, 3), parseLine(text, board), text)
        for (text in listOf("", "0", "0 0", "0 6", "a b", "0 1 2", "033")) assertNull(parseLine(text, board), text)
    }

    @Test
    fun optionsAreRead() {
        val options = PlayOptions.parse(listOf("--points", "5", "--first", "computer", "--k", "0.75", "--seed", "9"), defaultSeed = 1)
        assertEquals(PlayOptions(points = 5, personFirst = false, computer = ComputerSettings(0.75), seed = 9), options)
        assertEquals(ComputerSettings(0.5, 0.1), PlayOptions.parse(listOf("--early-k", "0.1"), defaultSeed = 1).computer)
        assertEquals(PlayOptions(seed = 3), PlayOptions.parse(emptyList(), defaultSeed = 3))
        assertEquals(
            ComputerSettings(0.9, 0.9, holdsOut = true),
            PlayOptions.parse(listOf("--k", "0.9", "--hold-out"), defaultSeed = 1).computer,
        )
        assertEquals(ComputerSettings(0.5, holdsOut = true), PlayOptions.parse(listOf("--hold-out"), defaultSeed = 1).computer)
        for (bad in listOf(listOf("--points"), listOf("--hold-out", "--k"), listOf("--points", "8"), listOf("--first", "me"), listOf("--k", "2"), listOf("--speed", "1"))) {
            assertFailsWith<IllegalArgumentException>(bad.toString()) { PlayOptions.parse(bad, defaultSeed = 1) }
        }
    }

    @Test
    fun theBoardShowsDangerAndSafeLines() {
        val state = PlayOptions(computer = ComputerSettings(0.0)).gameSettings.newGame()
            .apply(Action.Draw(Line(0, 1))).state
            .apply(Action.Draw(Line(3, 4))).state
            .apply(Action.Draw(Line(0, 2))).state
            .apply(Action.Draw(Line(4, 5))).state
        val text = drawBoard(state, Inks(false))
        assertContains(text, "1-2!")
        assertContains(text, "Safe lines left: you 10, computer 10")
        assertNotEquals(-1, text.indexOf("You x:           0-1  0-2"))
    }
}
