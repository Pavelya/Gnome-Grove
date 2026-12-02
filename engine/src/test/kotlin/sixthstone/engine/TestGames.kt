package sixthstone.engine

import kotlin.random.Random

/** Lines written as `0-1 0-2`. */
fun lines(text: String): List<Line> = text.split(' ').filter { it.isNotEmpty() }.map(Line::parse)

/** Draws [moves] (`0-1 0-2 …`) one after another, the sides taking turns. */
fun GameState.play(moves: String): GameState = lines(moves).fold(this) { state, line -> state.apply(Action.Draw(line)).state }

/** Plays random free lines until the game ends. */
fun GameState.playRandomly(random: Random): GameState {
    var state = this
    while (!state.isOver) state = state.apply(Action.Draw(state.freeLines().random(random))).state
    return state
}

/** Settings with random start lines, pebbles, fog and charms on [points] points. */
fun randomSettings(points: Int, random: Random): GameSettings {
    val board = Board.of(points)
    while (true) {
        val shuffled = board.lines.shuffled(random)
        val red = shuffled.take(random.nextInt(3))
        val blue = shuffled.drop(2).take(random.nextInt(3))
        val pebbles = shuffled.drop(4).take(random.nextInt(2))
        val fogged = (red + blue).filter { random.nextBoolean() }
        val settings = GameSettings(
            points = points,
            first = Player.entries.random(random),
            seed = random.nextLong(),
            // Empty lists are left out, as a parsed record leaves them out.
            lines = mapOf(Player.RED to red, Player.BLUE to blue).filterValues { it.isNotEmpty() },
            pebbles = pebbles,
            fogged = fogged,
            charms = mapOf(Player.RED to Charm.entries.shuffled(random).take(random.nextInt(3))).filterValues { it.isNotEmpty() },
        )
        if (runCatching { settings.newGame() }.isSuccess) return settings
    }
}

/**
 * The 7 pebble layouts on 6 points that start-here's "Pebbles and draws" measures: 1 pebble, 2
 * sharing a point, 2 not touching, 3 at one point, in a path, in a triangle, not touching.
 */
val SIX_POINT_PEBBLE_LAYOUTS: List<String> =
    listOf("0-1", "0-1 0-2", "0-1 2-3", "0-1 0-2 0-3", "0-1 1-2 2-3", "0-1 1-2 0-2", "0-1 2-3 4-5")
