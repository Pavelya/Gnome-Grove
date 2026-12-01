package sixthstone.engine

/**
 * Everything needed to set up a game: the board size, who starts, and the lines already on the
 * board ("Level fields" in docs/start-here.md: `points`, `firstPlayer`, `start`, `fogged`, and
 * the charms each side holds).
 *
 * The [seed] is for whatever is random in a game (the computer's choices, from G-03), so a game
 * replays the same from its record. The rules themselves use nothing random.
 */
data class GameSettings(
    val points: Int = 6,
    val first: Player = Player.RED,
    val seed: Long = 0,
    /** Lines already drawn, by owner. */
    val lines: Map<Player, List<Line>> = emptyMap(),
    /** Free lines blocked by a pebble. */
    val pebbles: List<Line> = emptyList(),
    /** Drawn lines whose owner the other side can't see. */
    val fogged: List<Line> = emptyList(),
    /** Charms each side holds at the start. */
    val charms: Map<Player, List<Charm>> = emptyMap(),
) {
    fun lines(player: Player): List<Line> = lines[player].orEmpty()

    fun charms(player: Player): List<Charm> = charms[player].orEmpty()

    fun newGame(): GameState = GameState.start(this)
}
