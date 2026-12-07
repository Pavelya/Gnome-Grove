package sixthstone.engine

/**
 * What makes a position a daily puzzle, "win in 2" ("The daily puzzle" in docs/start-here.md):
 *
 * - Each side has drawn at least 2 lines.
 * - The side to move has at least 3 safe lines.
 * - Exactly one action wins with perfect play: a line, or a use of a charm in hand. Firefly
 *   changes nothing on the board, so it doesn't count.
 * - That action wins within 2 of the mover's own turns, whatever the opponent does: after it, and
 *   after any reply, the mover has a move after which every reply closes the opponent's triangle.
 * - Holding a charm, the answer is the charm: a puzzle doesn't hand over a charm it doesn't need.
 *
 * On 6 points without pebbles or charms, 114,840 reachable positions pass, 167 once the
 * relabellings of the points are folded into one (start-here's appendix).
 *
 * It keeps one set of solvers per board, and their memory grows with each question. Not safe to
 * use from two threads at once.
 */
class PuzzleChecker {
    private val plain = HashMap<Int, FoldedSolver>()
    private val withCharms = HashMap<Int, CharmSolver>()
    private val foldings = HashMap<Int, Folding>()

    private fun plain(board: Board) = plain.getOrPut(board.points) { FoldedSolver(board) }

    private fun withCharms(board: Board) = withCharms.getOrPut(board.points) { CharmSolver(board, plain(board)) }

    /** The one action that wins [state] as a puzzle, or null if [state] is not a puzzle. */
    fun answer(state: GameState): Action? {
        if (state.isOver || state.twinSpinLines != 0) return null
        val me = state.toMove
        if (state.mask(me).countOneBits() < MIN_LINES || state.mask(me.opponent).countOneBits() < MIN_LINES) return null
        if (state.safeLines(me).size < MIN_SAFE_LINES) return null
        fun holdsCharm(player: Player) = state.charmsInHand(player).any { it != Charm.FIREFLY }
        val winning = if (Player.entries.any(::holdsCharm)) {
            withCharms(state.board).actionValues(state).filterValues { it.outcome == Outcome.WIN }.keys
        } else {
            val solver = plain(state.board)
            state.freeLines().filter { solver.lineOutcome(state, it) == Outcome.WIN }.map(Action::Draw)
        }
        if (holdsCharm(me)) {
            val answer = winning.filter { winsWithin(state, it, MOVES) }.singleOrNull() ?: return null
            return answer.takeIf { it is Action.UseCharm }
        }
        val answer = winning.singleOrNull() ?: return null
        return answer.takeIf { winsWithin(state, it, MOVES) }
    }

    /** True if [puzzle] is a puzzle and its answer is the one winning action. */
    fun check(puzzle: Puzzle): Boolean = answer(puzzle.start()) == puzzle.answer

    /**
     * The same text for two puzzles exactly when one is the other with the points renumbered:
     * the board, the charm, and the position with its relabellings folded into one.
     */
    fun shape(puzzle: Puzzle): String = shape(puzzle.start())

    /** [shape] of a position. */
    fun shape(state: GameState): String {
        val folding = foldings.getOrPut(state.points) { Folding(state.board) }
        val key = folding.key(state.mask(state.toMove), state.mask(state.toMove.opponent), state.pebbles)
        val charms = state.charmsInHand(state.toMove).map { it.text }.sorted().joinToString(",")
        return "${state.points}/$key/$charms"
    }

    companion object {
        /** Each side has drawn at least this many lines. */
        const val MIN_LINES = 2

        /** The side to move has at least this many safe lines. */
        const val MIN_SAFE_LINES = 3

        /** The answer wins within this many of the mover's own turns. */
        const val MOVES = 2

        /**
         * True if the side to move in [state], taking [action], wins within [moves] of its own
         * turns whatever the opponent does. Each turn is one action, a line or a charm (Firefly
         * left out); a turn a Twin Spin doubled is both its lines.
         */
        fun winsWithin(state: GameState, action: Action, moves: Int): Boolean {
            val me = state.toMove
            val after = state.apply(action).state
            return when {
                after.isOver -> after.winner == me
                // The second line of a turn the opponent's Twin Spin doubled.
                after.toMove == me -> actions(after).any { winsWithin(after, it, moves) }
                else -> everyReplyLoses(after, me, moves - 1)
            }
        }

        // The opponent of [me] is to move: true if every reply leaves [me] winning within [moves]
        // more turns of its own.
        private fun everyReplyLoses(state: GameState, me: Player, moves: Int): Boolean = actions(state).all { reply ->
            val after = state.apply(reply).state
            when {
                after.isOver -> after.winner == me
                // The first line of a turn [me]'s Twin Spin doubled: the opponent draws again.
                after.toMove != me -> everyReplyLoses(after, me, moves)
                else -> moves > 0 && actions(after).any { winsWithin(after, it, moves) }
            }
        }

        // Every action of the side to move but a Firefly: its free lines, then its charm uses.
        private fun actions(state: GameState): List<Action> =
            state.freeLines().map(Action::Draw) +
                state.charmsInHand(state.toMove).distinct().filter { it != Charm.FIREFLY }.flatMap(state::charmUses)
    }
}
