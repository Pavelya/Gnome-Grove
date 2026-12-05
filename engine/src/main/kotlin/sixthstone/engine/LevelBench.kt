package sixthstone.engine

/**
 * The proof that a level can be won ("Settled gaps" in docs/start-here.md): the level's value for
 * the player when both sides play perfectly, each with the charms the level gives it, and the fog
 * lifted. The computer plays at full strength: its best move every time, its charms included,
 * and without announcing them, which is harder for the player than the game is.
 */
data class LevelProof(val value: Value) {
    /** True if the player has a winning strategy. */
    val canBeWon: Boolean get() = value.outcome == Outcome.WIN

    /** True if the player can at least draw. */
    val canDraw: Boolean get() = value.outcome != Outcome.LOSS

    override fun toString(): String = when (value.outcome) {
        Outcome.WIN -> "can be won: the player wins in ${value.linesToEnd} lines with perfect play"
        Outcome.DRAW -> "can't be won: perfect play draws"
        Outcome.LOSS -> "can't be won: the computer wins in ${value.linesToEnd} lines with perfect play"
    }
}

/** How one stand-in did in [games] games of a level: its wins, draws and losses, and how many passed. */
data class StandInResult(
    val standIn: StandIn,
    val games: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val passes: Int,
) {
    /** The share of games passed, in percent. */
    val passShare: Double get() = 100.0 * passes / games
}

/**
 * Sim's part of the level checker and the difficulty bench: it [proves][prove] whether [level] can
 * be won, and [plays][run] it with each [StandIn] against the computer. Games are seeded: the
 * same seed plays the same games.
 *
 * The computer is the [Computer] at the level's settings, the same opponent the app plays. When
 * the level gives the computer charms, it plays as a [BenchPlayer] at the same settings, until
 * boss scripts come from the core. Both sides see through fog ([BenchPlayer] says why).
 *
 * All games share [memory], so each search is paid for once. Not safe to use from two threads at once.
 */
class LevelBench(val level: LevelSetup, private val memory: BenchMemory = BenchMemory()) {
    private val board = Board.of(level.points)

    /** The proof: the level's value for the player with perfect play, charms in hand, fog lifted. */
    fun prove(): LevelProof {
        val start = level.start()
        val value = memory.charmSolver(board).value(start)
        return LevelProof(if (start.toMove == LevelSetup.PLAYER) value else Value(value.outcome.flipped, value.linesToEnd))
    }

    /** One game of [standIn] against the computer, with [seed]. Returns the finished game. */
    fun play(standIn: StandIn, seed: Long): GameState {
        val player = standIn.player(Computer.mix(seed, 0), memory)
        val computerSeed = Computer.mix(seed, 1)
        val computer: (GameState) -> Action = if (level.computerCharms.isEmpty()) {
            Computer(level.computer, computerSeed, memory.computer)::move
        } else {
            BenchPlayer(level.computer, computerSeed, memory)::move
        }
        var state = level.start(seed)
        while (!state.isOver) {
            val action = if (state.toMove == LevelSetup.PLAYER) player.move(state) else computer(state)
            state = state.apply(action).state
        }
        return state
    }

    /** [games] games of [standIn] against the computer. Each stand-in has its own seeds, from [seed]. */
    fun run(standIn: StandIn, games: Int, seed: Long): StandInResult {
        require(games > 0) { "The bench plays at least one game, not $games" }
        val standInSeed = Computer.mix(seed, standIn.ordinal.toLong())
        var wins = 0
        var draws = 0
        var passes = 0
        repeat(games) { game ->
            val end = play(standIn, Computer.mix(standInSeed, game.toLong()))
            when (end.winner) {
                LevelSetup.PLAYER -> wins++
                null -> draws++
                else -> {}
            }
            if (level.passes(end)) passes++
        }
        return StandInResult(standIn, games, wins, draws, games - wins - draws, passes)
    }

    /** Every stand-in, weak to strong, [games] games each. */
    fun runAll(games: Int, seed: Long): List<StandInResult> = StandIn.entries.map { run(it, games, seed) }
}
