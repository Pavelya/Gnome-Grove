package sixthstone.engine

import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.TimeSource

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
 * On 7 points with pebbles, holding out has a time limit ([Computer.holdOutTimeLimit]).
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
 * The solvers a [Computer] searches with, and every position they have valued. Values never
 * change, so computers that share one memory play exactly as they would with their own, and
 * only the first of them pays for the search: a bench that plays thousands of games, each with a
 * new computer, shares one. Not safe to use from two threads at once.
 */
class ComputerMemory {
    // The plain solvers, on 4 and 5 points only.
    private val solvers = HashMap<Board, Solver>()
    internal val sixPoints: FoldedSolver by lazy { FoldedSolver(Board.of(6)) }
    internal val sevenPoints: FoldedSolver by lazy { FoldedSolver(Board.of(7)) }

    internal fun solver(board: Board): Solver = solvers.getOrPut(board) { Solver(board) }
}

/**
 * The computer opponent. Each turn, with probability k ([ComputerSettings.shareAt]), it draws a
 * [best line][bestLines], picked at random among equal ones. Otherwise it draws a random safe
 * line. It closes its own triangle only when every free line does.
 *
 * Values come from one [FoldedSolver] on 6 points, with or without pebbles (decision 0007), and
 * one on 7 points (decision 0006), and from the [Solver] on 4 and 5 points, where a whole game is
 * 11,793 positions or fewer. The solvers live in [memory], which lasts as long as the computer:
 * its first move on a board solves the whole game, about 20 ms on 6 points and 0.3 s on 7, and
 * later moves read memory, so the app keeps one computer for the session. Computers given the
 * same [ComputerMemory] share what it has solved.
 * The computer sees through fog and doesn't use charms.
 *
 * **7 points with pebbles.** A computer that doesn't hold out knows only win, loss or draw there,
 * which is fast (decision 0006). One that holds out needs lines to the end, which can take seconds
 * after a pebble lands early in the game, so it searches for at most [holdOutTimeLimit] per move
 * (decision 0011). If the search hasn't finished by then, it plays that move win or loss only, as
 * a computer that doesn't hold out would, and counts it in [winOrLossOnlyMoves]. The search keeps
 * every position it has valued, so the next move carries on from there, and the computer holds
 * out again as soon as the search is done. A new pebble starts a new search under the same rule.
 * A 7-point level that holds out still has no start pebbles (decision 0006, [LevelSetup]): this
 * is for pebbles a Pebble charm puts down during the game.
 *
 * Everything random comes from [seed] and the turn number, so the same seed and the same
 * opponent's lines give the same game, and asking twice in one position gives the same answer.
 * The one exception is the time limit: on 7 points with pebbles, a computer that holds out with a
 * limit can play differently on a slower machine, or when asked again with more in memory. With no
 * limit, the default, it never does.
 * The computer answers at once, or within [holdOutTimeLimit]; showing it "thinking" is the app's
 * job.
 */
class Computer(
    val settings: ComputerSettings,
    val seed: Long,
    private val memory: ComputerMemory = ComputerMemory(),
    /**
     * How long a computer that holds out may search for one move on 7 points with pebbles. No
     * limit by default, so tests and benches play exactly; the app gives the top of the thinking
     * shown on screen, 1.2 s (decision 0011). Zero values nothing new: the computer then holds out
     * only from positions already in memory.
     */
    val holdOutTimeLimit: Duration = Duration.INFINITE,
) {
    init {
        require(!holdOutTimeLimit.isNegative()) { "The time limit is zero or more, not $holdOutTimeLimit" }
    }

    private val sevenPoints: FoldedSolver get() = memory.sevenPoints

    /**
     * How many of this computer's moves were best moves played win or loss only, because the
     * search for holding out ran past [holdOutTimeLimit]. Only a computer that holds out, on 7
     * points with pebbles, ever plays one.
     */
    var winOrLossOnlyMoves: Int = 0
        private set

    /** The computer's action for the side to move in [state]. The game must not be over. */
    fun move(state: GameState): Action {
        require(!state.isOver) { "The game is over: $state" }
        val random = turnRandom(state)
        val playBest = random.nextDouble() < settings.shareAt(state)
        val line = when {
            !playBest -> anySafeLine(state, random)
            state.points == 7 && state.pebbles != 0 && settings.holdsOut -> holdingOutLine(state, random)
            state.points == 7 && state.pebbles != 0 -> firstBestLine(state, random)
            else -> bestLines(state).random(random)
        }
        return Action.Draw(line)
    }

    /**
     * A best line holding out with pebbles on 7 points, from a search that stops at
     * [holdOutTimeLimit]. If it stops before it is done, the move is played win or loss only.
     *
     * The win-or-loss-only line can't be stopped part way, so the whole move keeps to the limit
     * this way: first the search, for a quarter of the limit, which is enough for most positions
     * and for any position already in memory; then, if it hasn't finished, the win-or-loss-only
     * line; then the search again, in the time left.
     */
    private fun holdingOutLine(state: GameState, random: Random): Line {
        val start = TimeSource.Monotonic.markNow()
        sevenPoints.lineValues(state, start + holdOutTimeLimit / 4)?.let { return best(state, it).random(random) }
        // Its own copy of the turn's random, so a search that finishes picks what it would with no limit.
        val winOrLossOnly = firstBestLine(state, turnRandom(state).also { it.nextDouble() })
        sevenPoints.lineValues(state, start + holdOutTimeLimit)?.let { return best(state, it).random(random) }
        winOrLossOnlyMoves++
        return winOrLossOnly
    }

    /**
     * A best line with pebbles on 7 points, found without listing them all. Listing every winning
     * line proves each one, which can take a few tenths of a second there. Trying the safe lines in a
     * random order and stopping at the first that wins picks each winning line as often as
     * `bestLines(state).random()` would, and proves only one. With no winning line, it is the
     * first that draws, else the first safe line.
     */
    private fun firstBestLine(state: GameState, random: Random): Line {
        val safe = state.safeLines(state.toMove).ifEmpty { return state.freeLines().random(random) }.shuffled(random)
        var draw: Line? = null
        for (line in safe) {
            when (sevenPoints.lineOutcome(state, line)) {
                Outcome.WIN -> return line
                Outcome.DRAW -> if (draw == null) draw = line
                Outcome.LOSS -> {}
            }
        }
        return draw ?: safe.first()
    }

    /**
     * The lines the computer counts as best in [state]. A best line is a safe line that keeps the
     * best result perfect play can reach: a win if any line wins, else a draw if any line draws,
     * else any safe line. When no line is safe, every free line is best.
     *
     * Winning and drawing, best lines care only about the result, not how soon the game ends.
     * Losing, every safe line is best, unless [ComputerSettings.holdsOut] is on: then only the
     * safe lines that put the loss off longest are. The dial table in docs/start-here.md was
     * measured with the switch off; with it on the computer is much harder to beat once it is
     * losing (docs/engine.md).
     *
     * With pebbles on 7 points a computer that doesn't hold out knows only win, loss or draw
     * (decision 0006), which is all a best line needs there. One that holds out searches lines to
     * the end with no time limit here, whatever [holdOutTimeLimit] says: listing every best line
     * is for tests and tools, not for a move.
     */
    fun bestLines(state: GameState): List<Line> {
        require(!state.isOver) { "The game is over: $state" }
        if (state.points == 7 && state.pebbles != 0 && !settings.holdsOut) {
            val outcomes = sevenPoints.lineOutcomes(state)
            val safe = outcomes.filterKeys { !state.closesTriangle(state.toMove, it) }.ifEmpty { return outcomes.keys.toList() }
            val best = safe.values.maxOf(::rank)
            return safe.filterValues { rank(it) == best }.keys.toList()
        }
        val values = when (state.points) {
            6 -> memory.sixPoints.lineValues(state)
            7 -> sevenPoints.lineValues(state)
            else -> memory.solver(state.board).lineValues(state)
        }
        return best(state, values)
    }

    // The best lines from every free line's value: see [bestLines].
    private fun best(state: GameState, values: Map<Line, Value>): List<Line> {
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

    // Everything random in a turn comes from the seed and the turn number.
    private fun turnRandom(state: GameState): Random = Random(mix(seed, state.history.size.toLong()))

    private fun anySafeLine(state: GameState, random: Random): Line =
        state.safeLines(state.toMove).ifEmpty { state.freeLines() }.random(random)

    companion object {
        /** Mixes two numbers into one seed (SplitMix64's finaliser), so nearby seeds give unrelated choices. */
        fun mix(a: Long, b: Long): Long {
            var z = a + (b + 1) * -0x61c8864680b583ebL
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }
    }
}
