package sixthstone.engine

/**
 * One level, as the [LevelBench] plays it and proves it: the Sim fields of "Level fields" in
 * docs/start-here.md. It is a plain value, not a file format: the core's level format, after
 * G-30, is read into it.
 *
 * The player draws in [PLAYER]'s colour and the computer in [COMPUTER]'s. Rounds, boss scripts
 * and stars are the core's, so they are not here; a level here is one game.
 */
data class LevelSetup(
    /** `points`: 4 to 7. */
    val points: Int = 6,
    /** `firstPlayer`: true if the player draws first, false if the computer does. */
    val playerFirst: Boolean = true,
    /** `start`: the player's lines already drawn. */
    val playerLines: List<Line> = emptyList(),
    /** `start`: the computer's lines already drawn. */
    val computerLines: List<Line> = emptyList(),
    /** `start`: the free paths under a pebble. */
    val pebbles: List<Line> = emptyList(),
    /** `fogged`: computer lines whose owner the player can't see. */
    val fogged: List<Line> = emptyList(),
    /** `computer.bestMoveShare`, `computer.earlyBestMoveShare` and `computer.holdsOut`. */
    val computer: ComputerSettings = ComputerSettings(0.5),
    /** The charms the player holds: the ones they bring and any the level hands over. */
    val playerCharms: List<Charm> = emptyList(),
    /** `computer.charms`: the charms the computer holds. */
    val computerCharms: List<Charm> = emptyList(),
    /** `drawCountsAsPass`: whether a draw passes the level. */
    val drawCountsAsPass: Boolean = false,
) {
    init {
        require(points in Board.POINT_COUNTS) { "A board has 4 to 7 points, not $points" }
        require(fogged.all { it in computerLines }) { "Only the computer's start lines can be fogged: $fogged" }
        // Holding out needs lines to the end, which take seconds to search with pebbles on 7 points (decision 0006).
        val pebblesCanCome = pebbles.isNotEmpty() || Charm.PEBBLE in playerCharms + computerCharms
        require(!(computer.holdsOut && points == 7 && pebblesCanCome)) {
            "A computer that holds out can't play 7 points with pebbles (decision 0006), nor with a Pebble charm in play"
        }
        val start = start(0)
        require(!start.isOver) { "The level is over before it starts: no free line is left" }
    }

    /** The settings of one game of this level, with [seed] for what is random in it. */
    fun gameSettings(seed: Long): GameSettings = GameSettings(
        points = points,
        first = if (playerFirst) PLAYER else COMPUTER,
        seed = seed,
        lines = mapOf(PLAYER to playerLines, COMPUTER to computerLines).filterValues { it.isNotEmpty() },
        pebbles = pebbles,
        fogged = fogged,
        charms = mapOf(PLAYER to playerCharms, COMPUTER to computerCharms).filterValues { it.isNotEmpty() },
    )

    /** The level's first position. Throws if the start lines break the rules ([GameState.start]). */
    fun start(seed: Long = 0): GameState = gameSettings(seed).newGame()

    /** True if a finished game of this level is a pass for the player: a win, or a draw where [drawCountsAsPass]. */
    fun passes(end: GameState): Boolean {
        require(end.isOver) { "The game isn't over: $end" }
        return when (val ending = end.ending) {
            is Ending.TriangleClosed -> ending.winner == PLAYER
            else -> drawCountsAsPass
        }
    }

    companion object {
        /** The player's side, red. */
        val PLAYER: Player = Player.RED

        /** The computer's side, blue. */
        val COMPUTER: Player = Player.BLUE
    }
}
