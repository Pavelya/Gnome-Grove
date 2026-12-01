package sixthstone.engine

import kotlin.random.Random

/**
 * How strong the computer plays: the best-move share k ("The difficulty dial" in
 * docs/start-here.md). Each turn the computer draws a best line with probability k, and a random
 * safe line otherwise. Mistakes cluster early, so the first third of the game uses
 * [earlyBestMoveShare] instead.
 *
 * Both are plain numbers from 0 to 1, as the level fields `computer.bestMoveShare` and
 * `computer.earlyBestMoveShare`.
 *
 * [holdsOut] is the level field `computer.holdsOut` (decision 0005): on for bosses and World 8.
 * With it on, a best line in a losing position is one that puts the loss off as long as possible.
 * With it off, any safe line is best there, as the dial table in docs/start-here.md was measured.
 */
data class ComputerSettings(
    val bestMoveShare: Double,
    val earlyBestMoveShare: Double = bestMoveShare,
    val holdsOut: Boolean = false,
) {
    init {
        require(bestMoveShare in 0.0..1.0) { "The best-move share is 0 to 1, not $bestMoveShare" }
        require(earlyBestMoveShare in 0.0..1.0) { "The early best-move share is 0 to 1, not $earlyBestMoveShare" }
    }

    /**
     * The share that applies in [state]. The first third of the game is its first turns, while
     * fewer than a third of the lines that were free when the game began have been drawn. On an
     * empty 6-point board those are the first 5 lines.
     */
    fun shareAt(state: GameState): Double {
        val turns = state.history.size
        val freeAtStart = state.freeMask.countOneBits() + turns
        return if (3 * turns < freeAtStart) earlyBestMoveShare else bestMoveShare
    }
}

/**
 * The computer opponent. Each turn, with probability k ([ComputerSettings.shareAt]), it draws a
 * [best line][bestLines], picked at random among equal ones. Otherwise it draws a random safe
 * line. It closes its own triangle only when every free line does.
 *
 * Values come from the 6-point table on 6 points without pebbles, and from the [Solver]
 * otherwise. 7 points has no values yet (G-04), so there the computer always draws a random safe
 * line. The computer sees through fog and doesn't use charms.
 *
 * Everything random comes from [seed] and the turn number, so the same seed and the same
 * opponent's lines give the same game, and asking twice in one position gives the same answer.
 * The computer answers at once; showing it "thinking" is the app's job.
 */
class Computer(val settings: ComputerSettings, val seed: Long) {
    private val solvers = HashMap<Board, Solver>()

    /** The computer's action for the side to move in [state]. The game must not be over. */
    fun move(state: GameState): Action {
        require(!state.isOver) { "The game is over: $state" }
        val random = Random(mix(seed, state.history.size.toLong()))
        val playBest = random.nextDouble() < settings.shareAt(state)
        val choices = if (playBest) bestLines(state) else null
        return Action.Draw(choices?.random(random) ?: anySafeLine(state, random))
    }

    /**
     * The lines the computer counts as best in [state], or null on 7 points, where it can't tell
     * yet. A best line is a safe line that keeps the best result perfect play can reach: a win if
     * any line wins, else a draw if any line draws, else any safe line. When no line is safe,
     * every free line is best.
     *
     * Winning and drawing, best lines care only about the result, not how soon the game ends.
     * Losing, every safe line is best, unless [ComputerSettings.holdsOut] is on: then only the
     * safe lines that put the loss off longest are. The dial table in docs/start-here.md was
     * measured with the switch off; with it on the computer is much harder to beat once it is
     * losing (docs/engine.md).
     */
    fun bestLines(state: GameState): List<Line>? {
        val values = when {
            state.points == 6 && state.pebbles == 0 -> sixPointTable.lineValues(state)
            state.points <= 6 -> solvers.getOrPut(state.board) { Solver(state.board) }.lineValues(state)
            else -> return null
        }
        val safe = values.filterKeys { !state.closesTriangle(state.toMove, it) }.ifEmpty { return values.keys.toList() }
        val best = safe.values.maxOf { rank(it.outcome) }
        val keeping = safe.filterValues { rank(it.outcome) == best }
        if (best != rank(Outcome.LOSS) || !settings.holdsOut) return keeping.keys.toList()
        val longest = keeping.values.maxOf { it.linesToEnd }
        return keeping.filterValues { it.linesToEnd == longest }.keys.toList()
    }

    private fun rank(outcome: Outcome): Int = when (outcome) {
        Outcome.WIN -> 2
        Outcome.DRAW -> 1
        Outcome.LOSS -> 0
    }

    private fun anySafeLine(state: GameState, random: Random): Line =
        state.safeLines(state.toMove).ifEmpty { state.freeLines() }.random(random)

    companion object {
        /** Read once, on the first 6-point game, and shared: the table never changes. */
        private val sixPointTable: SixPointTable by lazy { SixPointTable.load() }

        /** Mixes two numbers into one seed (SplitMix64's finaliser), so nearby seeds give unrelated choices. */
        fun mix(a: Long, b: Long): Long {
            var z = a + (b + 1) * -0x61c8864680b583ebL
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }
    }
}
