package sixthstone.engine

import sixthstone.engine.CharmSolver.Companion.GNOME
import sixthstone.engine.CharmSolver.Companion.MAGPIE
import sixthstone.engine.CharmSolver.Companion.PEBBLE
import sixthstone.engine.CharmSolver.Companion.SIDE_MASK
import sixthstone.engine.CharmSolver.Companion.SLOTS
import sixthstone.engine.CharmSolver.Companion.SNIP
import sixthstone.engine.CharmSolver.Companion.SNOOZE
import sixthstone.engine.CharmSolver.Companion.TWIN_SPIN
import sixthstone.engine.CharmSolver.Companion.count
import sixthstone.engine.CharmSolver.Companion.forEachBit
import sixthstone.engine.CharmSolver.Companion.hands
import sixthstone.engine.CharmSolver.Companion.spend
import sixthstone.engine.CharmSolver.Companion.swap
import sixthstone.engine.CharmSolver.Companion.twin
import sixthstone.engine.CharmSolver.Companion.withTwin

/**
 * A boss's trick in one round: the charm it uses, how often, and how far apart. The boss announces
 * every use one turn ahead ("Charms" in docs/start-here.md). The script is a limit: the boss may
 * use the trick less often or later, and picks its moments and targets.
 *
 * The trick is not a charm in the boss's hand: the boss can hold ordinary charms besides, used
 * without announcing them, but none of the trick's kind.
 */
data class BossScript(
    val charm: Charm,
    /** How many times a round the boss may use the trick, or null for as often as [every] allows. */
    val uses: Int?,
    /**
     * Counted in the boss's own turns: the trick comes on the boss's [every]th turn of the round at
     * the earliest, and each later use at least [every] turns after the one before. 1: any turn.
     */
    val every: Int = 1,
    /** For a Gnome: it moves only the opponent's lines, as the Gnome Gang's does. */
    val opponentsLinesOnly: Boolean = false,
) {
    init {
        require(charm != Charm.FIREFLY) { "A Firefly changes nothing on the board, so it is no trick" }
        require(uses == null || uses in 0 until UNLIMITED) { "Uses must be 0 to ${UNLIMITED - 1}, or null for no limit: $uses" }
        require(every in 1 until MAX_WAIT) { "The trick's spacing must be 1 to ${MAX_WAIT - 1} turns: $every" }
        require(!opponentsLinesOnly || charm == Charm.GNOME) { "Only a Gnome can be limited to the opponent's lines" }
        require(charm != Charm.SNOOZE || (uses != null && uses <= 1)) { "A Snooze works once per game" }
    }

    internal companion object {
        // Uses left, as the search keeps them: this many means no limit.
        const val UNLIMITED = 7
        const val MAX_WAIT = 7
    }
}

/**
 * The exact solver for a boss round: [CharmSolver]'s search, with the boss's trick announced one
 * turn ahead and limited by [script]. It gives win, loss or draw only, not lines to the end.
 *
 * - **Announcing.** On a turn the boss draws a line, it may announce the trick with a mark on a
 *   target that is legal once its line is drawn. Using any other charm announces nothing. On its
 *   next turn the boss must use the trick on the marked target, instead of a line.
 * - **A broken mark fizzles** (decision 0009): if the player's answer makes the mark illegal, or
 *   the player's Twin Spin doubles the boss's turn, the trick is spent and the boss draws a line
 *   instead. It may announce again with that line if the script allows.
 * - **The script.** [BossScript.uses] limits the uses a round, [BossScript.every] how close
 *   together they come. A use that fizzles counts as a use.
 * - Ordinary charms in either hand are used as [CharmSolver] uses them, unannounced.
 *
 * Positions without a pending mark are remembered, folded over renumberings of the points as
 * [CharmSolver] folds them. Not safe to use from two threads at once.
 */
class AnnouncedSolver(val board: Board, val script: BossScript, private val plain: FoldedSolver = FoldedSolver(board)) {
    init {
        require(plain.board == board) { "The plain solver is for ${plain.board}, not $board" }
    }

    // One memory per hand and trick state, packed as [memoKey] does.
    private val memos = HashMap<Long, LongByteMap>()

    /** How many positions with a charm or a trick left the solver has valued so far, folded. */
    val positions: Int get() = memos.values.sumOf { it.size }

    /**
     * The outcome of [state] for the side to move, with perfect play, when [boss] starts a round of
     * [script]: none of its uses spent and nothing announced. The game must not be over.
     */
    fun outcome(state: GameState, boss: Player): Outcome {
        require(state.board == board) { "This solver is for $board, not ${state.board}" }
        require(!state.isOver) { "The game is over: $state" }
        require(script.charm !in state.charmsInHand(boss)) { "The boss's trick can't also be in its hand: $state" }
        require(script.charm != Charm.SNOOZE || !state.hasSnoozed(boss)) { "The boss has already used its one Snooze: $state" }
        val uses = script.uses ?: BossScript.UNLIMITED
        val trick = (if (state.toMove == boss) BOSS_MOVES else 0) or (uses shl USES_SHIFT) or ((script.every - 1) shl WAIT_SHIFT)
        val code = search(state.mask(state.toMove), state.mask(state.toMove.opponent), state.pebbles, hands(state), trick)
        return Outcome.entries[code]
    }

    // The outcome's ordinal for the side to move, with no mark pending.
    private fun search(mine: Int, theirs: Int, pebbles: Int, hands: Long, trick: Int): Int {
        val t = normal(trick, hands)
        if (hands == 0L && t == 0) return plain.outcome(mine, theirs, pebbles).ordinal
        val free = board.allLines and (mine or theirs or pebbles).inv()
        if (free == 0) return DRAW
        val memo = memos.getOrPut(memoKey(hands, t)) { LongByteMap() }
        val key = plain.foldedKey(mine, theirs, pebbles)
        val known = memo[key]
        if (known >= 0) return known
        return turn(mine, theirs, pebbles, hands, t, free).also { memo[key] = it }
    }

    // Every choice of the side to move in an ordinary turn, or a turn that must draw a line.
    private fun turn(mine: Int, theirs: Int, pebbles: Int, hands: Long, trick: Int, free: Int): Int {
        var draw = false
        val twin = twin(hands)
        val passed = swap(hands)
        val after = endTurn(trick)
        val announces = trick and BOSS_MOVES != 0 && twin != 2 && uses(trick) > 0 && wait(trick) <= 1
        forEachBit(free) { bit ->
            if (!board.closes(bit.countTrailingZeroBits(), mine)) {
                // The first line of a doubled turn: the same side draws again.
                val code = if (twin == 2) {
                    search(mine or bit, theirs, pebbles, withTwin(hands, 1), trick)
                } else {
                    flip(search(theirs, mine or bit, pebbles, passed, after))
                }
                if (code == WIN) return WIN
                if (code == DRAW) draw = true
                if (announces) {
                    forEachMark(mine or bit, theirs, pebbles) { mark ->
                        val answered = flip(answer(theirs, mine or bit, pebbles, passed, after, mark))
                        if (answered == WIN) return WIN
                        if (answered == DRAW) draw = true
                    }
                }
            }
        }
        if (twin == 0 && trick and MUST_DRAW == 0) {
            forEachCharmUse(mine, theirs, pebbles, hands, free) { m, t, p, h ->
                val code = flip(search(t, m, p, h, after))
                if (code == WIN) return WIN
                if (code == DRAW) draw = true
            }
        }
        return if (draw) DRAW else LOSS
    }

    // The player to move, knowing the boss's [mark]. The boss acts on it next turn.
    private fun answer(mine: Int, theirs: Int, pebbles: Int, hands: Long, trick: Int, mark: Int): Int {
        val free = board.allLines and (mine or theirs or pebbles).inv()
        if (free == 0) return DRAW
        var draw = false
        val passed = swap(hands)
        val after = endTurn(trick)
        forEachBit(free) { bit ->
            if (!board.closes(bit.countTrailingZeroBits(), mine)) {
                val code = flip(resolve(theirs, mine or bit, pebbles, passed, after, mark))
                if (code == WIN) return WIN
                if (code == DRAW) draw = true
            }
        }
        forEachCharmUse(mine, theirs, pebbles, hands, free) { m, t, p, h ->
            val code = flip(resolve(t, m, p, h, after, mark))
            if (code == WIN) return WIN
            if (code == DRAW) draw = true
        }
        return if (draw) DRAW else LOSS
    }

    // The boss to move, with its [mark] pending: it uses the trick there, or the trick fizzles.
    private fun resolve(mine: Int, theirs: Int, pebbles: Int, hands: Long, trick: Int, mark: Int): Int {
        val free = board.allLines and (mine or theirs or pebbles).inv()
        if (free == 0) return DRAW
        // The end of this turn takes one off the wait, so it starts at [BossScript.every]: the
        // next use comes that many of the boss's turns after this one at the earliest.
        val spent = spentUse(trick) or (script.every shl WAIT_SHIFT)
        if (twin(hands) == 0 && isLegal(mark, mine, theirs, free)) {
            val passed = swap(hands)
            val after = endTurn(spent)
            return when (script.charm) {
                Charm.SNIP -> flip(search(theirs, mine xor (1 shl mark), pebbles, passed, after))
                Charm.GNOME -> {
                    val from = 1 shl (mark shr GNOME_SHIFT)
                    val to = 1 shl (mark and GNOME_MASK)
                    if (mine and from != 0) {
                        flip(search(theirs, mine xor from or to, pebbles, passed, after))
                    } else {
                        flip(search(theirs xor from or to, mine, pebbles, passed, after))
                    }
                }
                Charm.MAGPIE -> flip(search(theirs or (1 shl mark), mine xor (1 shl mark), pebbles, passed, after))
                Charm.PEBBLE -> flip(search(theirs, mine, pebbles or (1 shl mark), passed, after))
                Charm.SNOOZE -> flip(search(theirs, mine, pebbles, passed, after))
                Charm.TWIN_SPIN -> flip(search(theirs, mine, pebbles, withTwin(passed, 2), after))
                Charm.FIREFLY -> error("A Firefly is no trick")
            }
        }
        // The trick fizzles: it is spent, and the boss draws a line this turn.
        return search(mine, theirs, pebbles, hands, spent or MUST_DRAW)
    }

    // Every target the boss (the side to move) can mark now: a line index, or a Gnome's from and
    // to. Snooze and Twin Spin mark nothing, and give 0 when they can be used.
    private inline fun forEachMark(mine: Int, theirs: Int, pebbles: Int, action: (Int) -> Unit) {
        val free = board.allLines and (mine or theirs or pebbles).inv()
        when (script.charm) {
            Charm.SNIP -> forEachBit(mine) { action(it.countTrailingZeroBits()) }
            Charm.GNOME -> forEachBit(if (script.opponentsLinesOnly) theirs else mine or theirs) { from ->
                val i = from.countTrailingZeroBits()
                val owner = if (mine and from != 0) mine else theirs
                forEachBit(CharmRules.gnomeTargets(board, i, owner, free)) { action((i shl GNOME_SHIFT) or it.countTrailingZeroBits()) }
            }
            Charm.MAGPIE -> forEachBit(CharmRules.magpieTargets(board, mine, theirs)) { action(it.countTrailingZeroBits()) }
            Charm.PEBBLE -> forEachBit(free) { action(it.countTrailingZeroBits()) }
            Charm.SNOOZE -> action(0)
            Charm.TWIN_SPIN -> if (free.countOneBits() >= CharmRules.TWIN_SPIN_FREE_LINES) action(0)
            Charm.FIREFLY -> error("A Firefly is no trick")
        }
    }

    // Whether the boss (the side to move) can still use the trick on [mark].
    private fun isLegal(mark: Int, mine: Int, theirs: Int, free: Int): Boolean = when (script.charm) {
        Charm.SNIP -> mine and (1 shl mark) != 0
        Charm.GNOME -> {
            val i = mark shr GNOME_SHIFT
            val from = 1 shl i
            val to = 1 shl (mark and GNOME_MASK)
            val movable = if (script.opponentsLinesOnly) theirs else mine or theirs
            val owner = if (mine and from != 0) mine else theirs
            movable and from != 0 && CharmRules.gnomeTargets(board, i, owner, free) and to != 0
        }
        Charm.MAGPIE -> mine and (1 shl mark) != 0 && !board.closes(mark, theirs)
        Charm.PEBBLE -> free and (1 shl mark) != 0
        Charm.SNOOZE -> true
        Charm.TWIN_SPIN -> free.countOneBits() >= CharmRules.TWIN_SPIN_FREE_LINES
        Charm.FIREFLY -> false
    }

    // Every legal use of an ordinary charm in the mover's hand, as CharmSolver tries them: the
    // position after it from the other side's view (their lines, the mover's, the pebbles, the hands).
    private inline fun forEachCharmUse(mine: Int, theirs: Int, pebbles: Int, hands: Long, free: Int, action: (Int, Int, Int, Long) -> Unit) {
        for (slot in 0 until SLOTS) {
            if (count(hands, slot) == 0) continue
            val next = swap(spend(hands, slot))
            when (slot) {
                SNIP -> forEachBit(mine) { action(mine xor it, theirs, pebbles, next) }
                GNOME -> {
                    forEachBit(mine) { from ->
                        forEachBit(CharmRules.gnomeTargets(board, from.countTrailingZeroBits(), mine, free)) { to ->
                            action(mine xor from or to, theirs, pebbles, next)
                        }
                    }
                    forEachBit(theirs) { from ->
                        forEachBit(CharmRules.gnomeTargets(board, from.countTrailingZeroBits(), theirs, free)) { to ->
                            action(mine, theirs xor from or to, pebbles, next)
                        }
                    }
                }
                MAGPIE -> forEachBit(CharmRules.magpieTargets(board, mine, theirs)) { action(mine xor it, theirs or it, pebbles, next) }
                PEBBLE -> forEachBit(free) { action(mine, theirs, pebbles or it, next) }
                SNOOZE -> action(mine, theirs, pebbles, next)
                TWIN_SPIN -> if (free.countOneBits() >= CharmRules.TWIN_SPIN_FREE_LINES) action(mine, theirs, pebbles, withTwin(next, 2))
            }
        }
    }

    // One fewer use left, unless there is no limit, and the wait cleared for the caller to set.
    private fun spentUse(trick: Int): Int {
        val uses = uses(trick)
        val left = if (uses == BossScript.UNLIMITED) uses else uses - 1
        return (trick and BOSS_MOVES) or (left shl USES_SHIFT)
    }

    // The trick state at the end of the mover's turn, seen by the other side: a turn of the boss's
    // takes one off the wait.
    private fun endTurn(trick: Int): Int {
        val boss = trick and BOSS_MOVES != 0
        val wait = wait(trick)
        val waited = if (boss && wait > 0) wait - 1 else wait
        return (trick and (WAIT_MASK or MUST_DRAW).inv()) or (waited shl WAIT_SHIFT) xor BOSS_MOVES
    }

    // The same trick state with what can't matter cleared, so equal positions share one memory.
    private fun normal(trick: Int, hands: Long): Int {
        val mustDraw = if (trick and MUST_DRAW != 0 && hands and SIDE_MASK != 0L) MUST_DRAW else 0
        return if (uses(trick) == 0) mustDraw else (trick and MUST_DRAW.inv()) or mustDraw
    }

    private fun memoKey(hands: Long, trick: Int): Long = (hands shl TRICK_BITS) or trick.toLong()

    private companion object {
        // Outcome ordinals.
        val WIN = Outcome.WIN.ordinal
        val LOSS = Outcome.LOSS.ordinal
        val DRAW = Outcome.DRAW.ordinal

        // The trick state: whether the side to move is the boss, its uses left, how many more of
        // its turns must end before it may use the trick, and whether it must draw a line this turn.
        const val BOSS_MOVES = 1
        const val USES_SHIFT = 1
        const val WAIT_SHIFT = 4
        const val WAIT_MASK = 7 shl WAIT_SHIFT
        const val MUST_DRAW = 1 shl 7
        const val TRICK_BITS = 8

        // A Gnome's mark: the line it moves, then the path it moves to.
        const val GNOME_SHIFT = 5
        const val GNOME_MASK = (1 shl GNOME_SHIFT) - 1

        fun uses(trick: Int): Int = (trick shr USES_SHIFT) and 7

        fun wait(trick: Int): Int = (trick shr WAIT_SHIFT) and 7

        fun flip(code: Int): Int = if (code == DRAW) DRAW else WIN + LOSS - code
    }
}
