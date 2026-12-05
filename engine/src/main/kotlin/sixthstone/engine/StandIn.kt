package sixthstone.engine

import kotlin.random.Random

/**
 * The difficulty bench's three stand-in players ("The difficulty dial" in docs/start-here.md):
 * each plays a best move with probability [bestMoveShare] and a random safe line otherwise, and
 * none closes its own triangle on purpose. [player] gives one to play with; [BenchPlayer] says how
 * it plays, charms included.
 */
enum class StandIn(val bestMoveShare: Double) {
    WEAK(0.0),
    AVERAGE(0.5),
    STRONG(0.9);

    val text: String get() = name.lowercase()

    /** A stand-in of this strength, playing with [seed]. */
    fun player(seed: Long, memory: BenchMemory = BenchMemory()): BenchPlayer =
        BenchPlayer(ComputerSettings(bestMoveShare), seed, memory)
}

/**
 * The solvers the bench's players and its proof search with, and every position they have
 * valued. Values never change, so players that share one memory play exactly as they would with
 * their own, and only the first pays for each search. Not safe to use from two threads at once.
 */
class BenchMemory {
    internal val computer = ComputerMemory()
    private val charmSolvers = HashMap<Board, CharmSolver>()

    /** The charm solver for [board], sharing its plain positions with the computers' memory on 6 and 7 points. */
    internal fun charmSolver(board: Board): CharmSolver = charmSolvers.getOrPut(board) {
        when (board.points) {
            6 -> CharmSolver(board, computer.sixPoints)
            7 -> CharmSolver(board, computer.sevenPoints)
            else -> CharmSolver(board)
        }
    }
}

/**
 * A simulated player for the bench: a [StandIn], or the computer when a level gives it charms
 * (boss scripts come from the core later). It plays the side to move.
 *
 * **Lines.** Each turn, with probability k ([ComputerSettings.shareAt]) it plays a best move,
 * otherwise a random safe line. When it holds no charm, a best move is the [Computer]'s best line,
 * at the same k, holding out if [ComputerSettings.holdsOut] says so.
 *
 * **Charms.** The rule for when it uses one:
 * - A best move, while it holds a charm other than Firefly (and a Snooze still counts), is the
 *   best action of the [CharmSolver], counting both sides' charms, by result only: a win, else a
 *   draw, else a loss. A safe line comes first; a charm is used only when it keeps a result no
 *   safe line keeps. Losing, a computer that holds out picks the action that puts the loss off
 *   longest.
 * - On a random move with no safe line left, it uses a random charm it can, on a random target.
 *   Only with no such charm does it draw a line that closes its own triangle.
 * - A Firefly is spent on the first turn it would play a random line, if the Firefly would mark
 *   fewer lines than the safe lines it has. It then draws one of the marked lines.
 *
 * **Fog.** It sees through fog, as the proof does. Fog hides only the computer's lines, and a
 * player always sees their own, so a player who reasons knows every grey line is the computer's:
 * fog takes away quick reading of the board, not facts. A simulated player can't measure that;
 * the closed test with people does.
 *
 * Everything random comes from [seed] and the turn number, so the same seed and the same
 * opponent's moves give the same game.
 */
class BenchPlayer(
    val settings: ComputerSettings,
    val seed: Long,
    private val memory: BenchMemory = BenchMemory(),
) {
    // The best line when no charm is in hand: the computer at full strength, with its own seed.
    private val bestLine = Computer(
        ComputerSettings(1.0, holdsOut = settings.holdsOut),
        Computer.mix(seed, -2),
        memory.computer,
    )

    /** The action for the side to move in [state]. The game must not be over. */
    fun move(state: GameState): Action {
        require(!state.isOver) { "The game is over: $state" }
        val me = state.toMove
        val random = Random(Computer.mix(seed, state.history.size.toLong()))
        // Its own Firefly this turn: a line the Firefly marked.
        if (state.history.lastOrNull() == Turn(me, Action.Firefly)) {
            return Action.Draw(charmSolver(state).fireflyLines(state).random(random))
        }
        val best = random.nextDouble() < settings.shareAt(state)
        return if (best) bestAction(state, random) else randomAction(state, random)
    }

    private fun bestAction(state: GameState, random: Random): Action {
        val me = state.toMove
        // Without a charm that counts, the computer's best line. A doubled turn needs the charm
        // solver too: only it knows the same side draws again.
        if (!holdsCharmThatCounts(state) && state.twinSpinLines == 0) return bestLine.move(state)
        val values = charmSolver(state).actionValues(state)
        val top = values.values.maxOf { rank(it.outcome) }
        val keeping = values.filterValues { rank(it.outcome) == top }
        val safe = keeping.keys.filter { it is Action.Draw && !state.closesTriangle(me, it.line) }
        val charms = keeping.keys.filterIsInstance<Action.UseCharm>()
        var pool = safe.ifEmpty { charms }.ifEmpty { keeping.keys.toList() }
        if (top == rank(Outcome.LOSS) && settings.holdsOut) {
            val longest = pool.maxOf { keeping.getValue(it).linesToEnd }
            pool = pool.filter { keeping.getValue(it).linesToEnd == longest }
        }
        return pool.random(random)
    }

    private fun randomAction(state: GameState, random: Random): Action {
        val me = state.toMove
        val safe = state.safeLines(me)
        if (safe.isNotEmpty()) {
            if (state.unusable(Charm.FIREFLY) == null && charmSolver(state).fireflyLines(state).size < safe.size) {
                return Action.Firefly
            }
            return Action.Draw(safe.random(random))
        }
        val usable = state.charmsInHand(me).distinct().filter { it != Charm.FIREFLY && state.unusable(it) == null }
        if (usable.isNotEmpty()) return state.charmUses(usable.random(random)).random(random)
        return Action.Draw(state.freeLines().random(random))
    }

    // A charm the charm solver counts: any but Firefly, and a Snooze only if it can still be used.
    private fun holdsCharmThatCounts(state: GameState): Boolean = state.charmsInHand(state.toMove).any {
        it != Charm.FIREFLY && !(it == Charm.SNOOZE && state.hasSnoozed(state.toMove))
    }

    private fun charmSolver(state: GameState): CharmSolver = memory.charmSolver(state.board)

    private fun rank(outcome: Outcome): Int = when (outcome) {
        Outcome.WIN -> 2
        Outcome.DRAW -> 1
        Outcome.LOSS -> 0
    }
}
