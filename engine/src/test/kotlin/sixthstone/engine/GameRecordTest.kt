package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GameRecordTest {
    @Test
    fun aRecordIsOneLineOfText() {
        val settings = GameSettings(
            points = 6,
            first = Player.RED,
            seed = 42,
            lines = mapOf(Player.RED to lines("0-1"), Player.BLUE to lines("2-3")),
            pebbles = lines("4-5"),
            fogged = lines("2-3"),
            charms = mapOf(Player.RED to listOf(Charm.SNIP)),
        )
        val record = GameRecord(settings, lines("0-2 1-3").map(Action::Draw))
        val text = "sim/1 points=6 first=R seed=42 red=0-1 blue=2-3 pebbles=4-5 fog=2-3 red-charms=snip | 0-2 1-3"
        assertEquals(text, record.toText())
        assertEquals(record, GameRecord.parse(text))
    }

    @Test
    fun aPlainGameLeavesEmptyFieldsOut() {
        val record = GameRecord(GameSettings(points = 5, first = Player.BLUE, seed = 7), emptyList())
        assertEquals("sim/1 points=5 first=B seed=7 |", record.toText())
        assertEquals(record, GameRecord.parse(record.toText()))
    }

    @Test
    fun aRecordReplaysToTheSameState() {
        val random = Random(2026)
        for (n in Board.POINT_COUNTS) {
            repeat(300) {
                val settings = randomSettings(n, random)
                val played = settings.newGame().playRandomly(random)
                val record = GameRecord.of(settings, played)
                val text = record.toText()
                val parsed = GameRecord.parse(text)
                assertEquals(record, parsed, text)
                assertEquals(played, parsed.replay(), text)
                assertEquals(text, parsed.toText())
            }
        }
    }

    @Test
    fun aRecordOfAnUnfinishedGameReplaysToo() {
        val settings = GameSettings(points = 7, seed = 3)
        val state = settings.newGame().play("0-1 2-3 4-5")
        assertEquals(state, GameRecord.parse(GameRecord.of(settings, state).toText()).replay())
    }

    @Test
    fun badRecordsAreRefused() {
        for (text in listOf(
            "dots/1 points=6 first=R seed=0 |",
            "sim/1 first=R seed=0 |",
            "sim/1 points=6 first=X seed=0 |",
            "sim/1 points=6 first=R seed=0 red-charms=wand |",
            "sim/1 points=6 first=R seed=0 | 0-0",
            "sim/1 points=6 first=R seed=0 oops |",
        )) {
            assertFailsWith<IllegalArgumentException>(text) { GameRecord.parse(text) }
        }
        // A record whose moves break the rules fails on replay.
        assertFailsWith<IllegalArgumentException> { GameRecord.parse("sim/1 points=6 first=R seed=0 | 0-1 0-1").replay() }
    }
}
