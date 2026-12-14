package sixthstone.engine

/**
 * The exact solver with charms in hand. A position here is the lines, the pebbles, the charms
 * each side holds, whether each side may still Snooze, and how many lines a Twin Spin has left the
 * side to move to draw. Each turn the side to move draws a line or uses a charm, by the rules of
 * [GameState]; the solver tries every legal choice and keeps the [Value] perfect play gives.
 *
 * - **Lines to the end** count lines drawn, as for [Solver]. Using a charm draws no line.
 * - **Firefly** changes nothing on the board, so the solver leaves it out: holding one is worth
 *   nothing to perfect play. [fireflyLines] gives what it shows.
 * - **Snooze** works once per game for each side, so a second one in hand is worth nothing.
 * - Once neither side holds a charm that counts and no Twin Spin is under way, the position is
 *   [plain]'s, and the solver asks it. Like [FoldedSolver], it keeps one entry for a position and
 *   every renumbering of its points, and it sees through fog.
 *
 * Its memory grows with each question. Not safe to use from two threads at once.
 */
class CharmSolver(val board: Board, private val plain: FoldedSolver = FoldedSolver(board)) {
    init {
        require(plain.board == board) { "The plain solver is for ${plain.board}, not $board" }
    }

    // One memory per hand: the charm counts of both sides and the Twin Spin lines, as [hands] packs them.
    private val memos = HashMap<Long, LongByteMap>()

    // The same for [outcome]: win, loss or draw only, as Outcome ordinals.
    private val outcomeMemos = HashMap<Long, LongByteMap>()

    /** How many positions with charms in hand the solver has valued so far, folded. */
    val charmPositions: Int get() = memos.values.sumOf { it.size }

    /** How many positions with charms in hand [outcome] has searched so far, folded. */
    val outcomePositions: Int get() = outcomeMemos.values.sumOf { it.size }

    /** The value of [state] for the side to move, charms included. The game must not be over. */
    fun value(state: GameState): Value {
        requireBoard(state)
        return Value.decode(search(state.mask(state.toMove), state.mask(state.toMove.opponent), state.pebbles, hands(state)))
    }

    /**
     * The value, for the side to move, of the legal [action] in [state]. A line that closes the
     * mover's own triangle is a loss in 1. In the first line of a turn a Twin Spin doubled, the
     * value is of the whole turn: the same side draws again.
     */
    fun actionValue(state: GameState, action: Action): Value {
        requireBoard(state)
        require(action != Action.Firefly) { "A Firefly changes nothing on the board, so it has no value of its own" }
        val result = state.apply(action)
        val drawn = if (action is Action.Draw) 1 else 0
        val after = result.state
        return when (val ending = after.ending) {
            is Ending.TriangleClosed -> Value(Outcome.LOSS, 1)
            Ending.Draw -> Value(Outcome.DRAW, drawn)
            null -> {
                val next = value(after)
                val outcome = if (after.toMove == state.toMove) next.outcome else next.outcome.flipped
                Value(outcome, next.linesToEnd + drawn)
            }
        }
    }

    /**
     * Win, loss or draw for the side to move in [state], charms included: [value]'s outcome,
     * without lines to the end. It stops at the first action that wins, and positions with no
     * charm left come from [FoldedSolver.outcome], so it searches far fewer positions. On 7 points
     * it is the one fast enough to measure charms with.
     */
    fun outcome(state: GameState): Outcome {
        requireBoard(state)
        return Outcome.entries[searchOutcome(state.mask(state.toMove), state.mask(state.toMove.opponent), state.pebbles, hands(state))]
    }

    /** [actionValue]'s outcome: win, loss or draw for the side to move after the legal [action], as [outcome] finds it. */
    fun actionOutcome(state: GameState, action: Action): Outcome {
        requireBoard(state)
        require(action != Action.Firefly) { "A Firefly changes nothing on the board, so it has no value of its own" }
        val after = state.apply(action).state
        return when (val ending = after.ending) {
            is Ending.TriangleClosed -> if (ending.loser == state.toMove) Outcome.LOSS else Outcome.WIN
            Ending.Draw -> Outcome.DRAW
            null -> outcome(after).let { if (after.toMove == state.toMove) it else it.flipped }
        }
    }

    /** Every legal action of [state] but a Firefly, and its [value][actionValue]. Lines come first, then charms. */
    fun actionValues(state: GameState): Map<Action, Value> {
        requireBoard(state)
        val actions = state.freeLines().map(Action::Draw) +
            state.charmsInHand(state.toMove).distinct().filter { it != Charm.FIREFLY }.flatMap(state::charmUses)
        return actions.associateWith { actionValue(state, it) }
    }

    /** The actions perfect play would take: every one with the best value. */
    fun bestActions(state: GameState): List<Action> {
        val values = actionValues(state)
        val best = values.values.reduce { a, b -> if (b.betterThan(a)) b else a }
        return values.filterValues { !best.betterThan(it) }.keys.toList()
    }

    /**
     * The lines a Firefly marks in [state]: every free line that still wins for the side to move,
     * charms in hand included. If none wins, every line that draws. If none draws either, the
     * lines that put the loss off longest. A charm that would win is not a line, so a Firefly
     * doesn't mark it.
     */
    fun fireflyLines(state: GameState): List<Line> {
        requireBoard(state)
        val values = state.freeLines().associateWith { actionValue(state, Action.Draw(it)) }
        for (outcome in listOf(Outcome.WIN, Outcome.DRAW)) {
            val lines = values.filterValues { it.outcome == outcome }.keys
            if (lines.isNotEmpty()) return lines.toList()
        }
        val longest = values.values.maxOf { it.linesToEnd }
        return values.filterValues { it.linesToEnd == longest }.keys.toList()
    }

    // The value's code (Value.decode) for the side to move, with [hands] packed as [hands] does.
    private fun search(mine: Int, theirs: Int, pebbles: Int, hands: Long): Int {
        if (hands == 0L) return plain.values.search(mine, theirs, pebbles)
        val free = board.allLines and (mine or theirs or pebbles).inv()
        if (free == 0) return DRAW_IN_0
        val memo = memos.getOrPut(hands) { LongByteMap() }
        val key = plain.foldedKey(mine, theirs, pebbles)
        val known = memo[key]
        if (known >= 0) return known

        var best = -1
        fun consider(code: Int) {
            if (best < 0 || rank(code) > rank(best)) best = code
        }
        fun afterTurn(child: Int, lines: Int) = consider(flip(child, lines))

        val twin = twin(hands)
        val passed = swap(hands)
        var rest = free
        while (rest != 0) {
            val bit = rest and -rest
            rest = rest xor bit
            when {
                board.closes(bit.countTrailingZeroBits(), mine) -> consider(LOSS_IN_1)
                // The first line of a doubled turn: the same side draws again.
                twin == 2 -> consider(add(search(mine or bit, theirs, pebbles, withTwin(hands, 1)), 1))
                else -> afterTurn(search(theirs, mine or bit, pebbles, passed), 1)
            }
        }
        if (twin == 0) {
            for (slot in 0 until SLOTS) {
                if (count(hands, slot) == 0) continue
                val next = swap(spend(hands, slot))
                when (slot) {
                    SNIP -> forEachBit(mine) { afterTurn(search(theirs, mine xor it, pebbles, next), 0) }
                    GNOME -> {
                        forEachBit(mine) { from ->
                            forEachBit(CharmRules.gnomeTargets(board, from.countTrailingZeroBits(), mine, free)) { to ->
                                afterTurn(search(theirs, mine xor from or to, pebbles, next), 0)
                            }
                        }
                        forEachBit(theirs) { from ->
                            forEachBit(CharmRules.gnomeTargets(board, from.countTrailingZeroBits(), theirs, free)) { to ->
                                afterTurn(search(theirs xor from or to, mine, pebbles, next), 0)
                            }
                        }
                    }
                    MAGPIE -> forEachBit(CharmRules.magpieTargets(board, mine, theirs)) {
                        afterTurn(search(theirs or it, mine xor it, pebbles, next), 0)
                    }
                    PEBBLE -> forEachBit(free) { afterTurn(search(theirs, mine, pebbles or it, next), 0) }
                    SNOOZE -> afterTurn(search(theirs, mine, pebbles, next), 0)
                    TWIN_SPIN -> if (free.countOneBits() >= CharmRules.TWIN_SPIN_FREE_LINES) {
                        afterTurn(search(theirs, mine, pebbles, withTwin(next, 2)), 0)
                    }
                }
            }
        }
        memo[key] = best
        return best
    }

    // The outcome's ordinal for the side to move, with [hands] packed as [hands] does. As [search],
    // but it returns at the first action that wins.
    private fun searchOutcome(mine: Int, theirs: Int, pebbles: Int, hands: Long): Int {
        if (hands == 0L) return plain.outcomeOf(mine, theirs, pebbles).ordinal
        val free = board.allLines and (mine or theirs or pebbles).inv()
        if (free == 0) return DRAW
        val key = plain.foldedKey(mine, theirs, pebbles)
        val valued = memos[hands]?.get(key) ?: -1
        if (valued >= 0) return valued shr 5
        val memo = outcomeMemos.getOrPut(hands) { LongByteMap() }
        val known = memo[key]
        if (known >= 0) return known
        return outcomeTurn(mine, theirs, pebbles, hands, free).also { memo[key] = it }
    }

    // Every action of the side to move: [WIN] at the first that wins, else [DRAW] if one draws, else [LOSS].
    private fun outcomeTurn(mine: Int, theirs: Int, pebbles: Int, hands: Long, free: Int): Int {
        var draw = false
        val twin = twin(hands)
        val passed = swap(hands)
        forEachBit(free) { bit ->
            if (!board.closes(bit.countTrailingZeroBits(), mine)) {
                // The first line of a doubled turn: the same side draws again.
                val code = if (twin == 2) {
                    searchOutcome(mine or bit, theirs, pebbles, withTwin(hands, 1))
                } else {
                    flipOutcome(searchOutcome(theirs, mine or bit, pebbles, passed))
                }
                if (code == WIN) return WIN
                if (code == DRAW) draw = true
            }
        }
        if (twin != 0) return if (draw) DRAW else LOSS
        for (slot in 0 until SLOTS) {
            if (count(hands, slot) == 0) continue
            val next = swap(spend(hands, slot))
            // The other side's outcome after the mover's charm use, seen by the mover.
            fun after(m: Int, t: Int, p: Int, h: Long): Int = flipOutcome(searchOutcome(t, m, p, h))
            when (slot) {
                SNIP -> forEachBit(mine) {
                    val code = after(mine xor it, theirs, pebbles, next)
                    if (code == WIN) return WIN
                    if (code == DRAW) draw = true
                }
                GNOME -> {
                    forEachBit(mine) { from ->
                        forEachBit(CharmRules.gnomeTargets(board, from.countTrailingZeroBits(), mine, free)) { to ->
                            val code = after(mine xor from or to, theirs, pebbles, next)
                            if (code == WIN) return WIN
                            if (code == DRAW) draw = true
                        }
                    }
                    forEachBit(theirs) { from ->
                        forEachBit(CharmRules.gnomeTargets(board, from.countTrailingZeroBits(), theirs, free)) { to ->
                            val code = after(mine, theirs xor from or to, pebbles, next)
                            if (code == WIN) return WIN
                            if (code == DRAW) draw = true
                        }
                    }
                }
                MAGPIE -> forEachBit(CharmRules.magpieTargets(board, mine, theirs)) {
                    val code = after(mine xor it, theirs or it, pebbles, next)
                    if (code == WIN) return WIN
                    if (code == DRAW) draw = true
                }
                PEBBLE -> forEachBit(free) {
                    val code = after(mine, theirs, pebbles or it, next)
                    if (code == WIN) return WIN
                    if (code == DRAW) draw = true
                }
                SNOOZE -> {
                    val code = after(mine, theirs, pebbles, next)
                    if (code == WIN) return WIN
                    if (code == DRAW) draw = true
                }
                TWIN_SPIN -> if (free.countOneBits() >= CharmRules.TWIN_SPIN_FREE_LINES) {
                    val code = after(mine, theirs, pebbles, withTwin(next, 2))
                    if (code == WIN) return WIN
                    if (code == DRAW) draw = true
                }
            }
        }
        return if (draw) DRAW else LOSS
    }

    private fun requireBoard(state: GameState) {
        require(state.board == board) { "This solver is for $board, not ${state.board}" }
        require(!state.isOver) { "The game is over: $state" }
    }

    internal companion object {
        // The charm slots in a hand. Firefly has none: it changes nothing on the board.
        const val SNIP = 0
        const val GNOME = 1
        const val MAGPIE = 2
        const val PEBBLE = 3
        const val SNOOZE = 4
        const val TWIN_SPIN = 5
        const val SLOTS = 6
        const val COUNT_BITS = 3
        const val MAX_COUNT = (1 shl COUNT_BITS) - 1
        const val SIDE_BITS = SLOTS * COUNT_BITS
        const val SIDE_MASK = (1L shl SIDE_BITS) - 1
        const val TWIN_SHIFT = 2 * SIDE_BITS

        // Outcome ordinals, for [outcome].
        val WIN = Outcome.WIN.ordinal
        val LOSS = Outcome.LOSS.ordinal
        val DRAW = Outcome.DRAW.ordinal

        fun flipOutcome(code: Int): Int = if (code == DRAW) DRAW else WIN + LOSS - code

        val DRAW_IN_0 = Value(Outcome.DRAW, 0).encode()
        val LOSS_IN_1 = Value(Outcome.LOSS, 1).encode()

        // The hands of [state], seen from the side to move: 3 bits per charm count, the mover's from
        // bit 0, the other side's from bit SIDE_BITS, then the Twin Spin lines left at TWIN_SHIFT.
        fun hands(state: GameState): Long {
            var snips = 0
            var hands = 0L
            for ((side, player) in listOf(state.toMove, state.toMove.opponent).withIndex()) {
                val hand = state.charmsInHand(player)
                for (charm in Charm.entries) {
                    val slot = slotOf(charm) ?: continue
                    var count = hand.count { it == charm }
                    if (charm == Charm.SNOOZE) count = if (state.hasSnoozed(player)) 0 else minOf(count, 1)
                    require(count <= MAX_COUNT) { "The solver takes up to $MAX_COUNT of one charm in a hand, not $count" }
                    if (charm == Charm.SNIP) snips += count
                    hands = hands or (count.toLong() shl (side * SIDE_BITS + slot * COUNT_BITS))
                }
            }
            // Each Snip can add a line to draw, and lines to the end must stay under 32.
            require(state.freeMask.countOneBits() + snips < 32) { "Too many Snips to search: $snips" }
            return withTwin(hands, state.twinSpinLines)
        }

        fun slotOf(charm: Charm): Int? = when (charm) {
            Charm.SNIP -> SNIP
            Charm.GNOME -> GNOME
            Charm.MAGPIE -> MAGPIE
            Charm.PEBBLE -> PEBBLE
            Charm.SNOOZE -> SNOOZE
            Charm.TWIN_SPIN -> TWIN_SPIN
            Charm.FIREFLY -> null
        }

        fun count(hands: Long, slot: Int): Int = ((hands ushr (slot * COUNT_BITS)) and MAX_COUNT.toLong()).toInt()

        fun twin(hands: Long): Int = (hands ushr TWIN_SHIFT).toInt()

        fun withTwin(hands: Long, lines: Int): Long = (hands and (1L shl TWIN_SHIFT) - 1) or (lines.toLong() shl TWIN_SHIFT)

        // The mover spends one charm of [slot]. A Snooze spends them all: one per game.
        fun spend(hands: Long, slot: Int): Long =
            if (slot == SNOOZE) hands and (MAX_COUNT.toLong() shl (slot * COUNT_BITS)).inv() else hands - (1L shl (slot * COUNT_BITS))

        // The same hands seen by the other side, as their turn starts: no Twin Spin lines.
        fun swap(hands: Long): Long = ((hands and SIDE_MASK) shl SIDE_BITS) or ((hands ushr SIDE_BITS) and SIDE_MASK)

        // A child's value seen by the side that moved into it, with [lines] more lines drawn.
        fun flip(code: Int, lines: Int): Int {
            val outcome = Outcome.entries[code shr 5].flipped
            return (outcome.ordinal shl 5) or ((code and 31) + lines)
        }

        fun add(code: Int, lines: Int): Int = code + lines

        // Wins sooner beat wins later, a draw beats any loss, and losses later beat losses sooner, as Value.betterThan.
        fun rank(code: Int): Int = when (code shr 5) {
            Outcome.WIN.ordinal -> 100 - (code and 31)
            Outcome.DRAW.ordinal -> 0
            else -> (code and 31) - 100
        }

        inline fun forEachBit(mask: Int, action: (Int) -> Unit) {
            var rest = mask
            while (rest != 0) {
                val bit = rest and -rest
                rest = rest xor bit
                action(bit)
            }
        }
    }
}
