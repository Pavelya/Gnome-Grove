package sixthstone.engine

import kotlin.time.TimeMark

/**
 * The exact solver with the relabellings of the points folded into one: a position and every
 * renumbering of it share one place in memory. It answers the same as [Solver] and
 * [OutcomeSearch] and remembers far fewer positions, which is what makes 7 points possible.
 * Positions fold through [Folding], or, with pebbles that keep few renumberings, through
 * [PebbleFolding], which tries only the renumberings that keep the pebbles in place.
 *
 * Like [Solver], it sees through fog and ignores charms; [CharmSolver] searches with them.
 */
class FoldedSolver(val board: Board) {
    private val folding = Folding(board)
    private val pebbleFoldings = HashMap<Int, PebbleFolding?>()
    private var lastPebbles = 0
    private var lastPebbleFolding: PebbleFolding? = null
    internal val foldedKey = { mine: Int, theirs: Int, pebbles: Int ->
        (if (pebbles == 0) null else pebbleFolding(pebbles))?.key(mine, theirs) ?: folding.key(mine, theirs, pebbles)
    }
    internal val values = Search(board, foldedKey)

    // Both searches use one key, so the outcome search takes the result of any position the
    // value search has valued, instead of searching it again. It tries the most promising lines
    // first, which on the slowest 7-point positions with a pebble searches well under half as many
    // positions as index order (docs/engine.md, "Line order").
    private val outcomes = OutcomeSearch(board, foldedKey, values::known, ordered = true)

    /**
     * How many folded positions [outcome] has searched so far. Positions [value] had already
     * valued don't count: the outcome search takes their result from it.
     */
    val outcomePositions: Int get() = outcomes.positionsSearched

    /** How many folded positions [value] has valued so far. */
    val valuePositions: Int get() = values.size

    /** Win, loss or draw for the side to move, stopping at the first winning line, as [OutcomeSearch]. */
    fun outcome(mine: Int, theirs: Int, pebbles: Int = 0): Outcome = outcomes.outcome(mine, theirs, pebbles)

    // [outcome] without checking the position, for searches that only make legal ones.
    internal fun outcomeOf(mine: Int, theirs: Int, pebbles: Int): Outcome = outcomes.outcomeOf(mine, theirs, pebbles)

    /** The value for the side to move, with lines to the end, as [Solver.value]. */
    fun value(mine: Int, theirs: Int, pebbles: Int = 0): Value {
        checkPosition(board, mine, theirs, pebbles)
        return Value.decode(values.search(mine, theirs, pebbles))
    }

    /** The value of [state] for the side to move, as [Solver.value]. The game must not be over. */
    fun value(state: GameState): Value {
        requireBoard(state)
        return value(state.mask(state.toMove), state.mask(state.toMove.opponent), state.pebbles)
    }

    /** Every free line of [state] and the value of drawing it, as [Solver.lineValues]. */
    fun lineValues(state: GameState): Map<Line, Value> {
        requireBoard(state)
        val mine = state.mask(state.toMove)
        val theirs = state.mask(state.toMove.opponent)
        return state.freeLines().associateWith { line ->
            val i = board.index(line)
            if (board.closes(i, mine)) {
                Value(Outcome.LOSS, 1)
            } else {
                val after = Value.decode(values.search(theirs, mine or (1 shl i), state.pebbles))
                Value(after.outcome.flipped, after.linesToEnd + 1)
            }
        }
    }

    /**
     * [lineValues], or null if [deadline] passes before the search behind it finishes. Every
     * position valued before then stays in memory, so asking again carries on where this stopped.
     */
    fun lineValues(state: GameState, deadline: TimeMark): Map<Line, Value>? = values.within(deadline) { lineValues(state) }

    /**
     * Every free line of [state] and the result of drawing it, for the side to move: win, loss or
     * draw only, from the search behind [outcome]. It answers what [lineValues] answers without
     * lines to the end, and searches far fewer positions: with pebbles on 7 points it is the only
     * one fast enough to play with (decision 0006).
     */
    fun lineOutcomes(state: GameState): Map<Line, Outcome> {
        requireBoard(state)
        return state.freeLines().associateWith { lineOutcome(state, it) }
    }

    /** The result for the side to move of drawing the free [line] in [state], as [lineOutcomes]. */
    fun lineOutcome(state: GameState, line: Line): Outcome {
        requireBoard(state)
        require(state.isFree(line)) { "$line is not free in $state" }
        val mine = state.mask(state.toMove)
        val i = board.index(line)
        if (board.closes(i, mine)) return Outcome.LOSS
        return outcomes.outcome(state.mask(state.toMove.opponent), mine or (1 shl i), state.pebbles).flipped
    }

    /** The free lines of [state] that perfect play would draw, as [Solver.bestLines]. */
    fun bestLines(state: GameState): List<Line> {
        val values = lineValues(state)
        val best = values.values.reduce { a, b -> if (b.betterThan(a)) b else a }
        return values.filterValues { it == best }.keys.toList()
    }

    /**
     * How many positions, before folding, the folded positions [value] has valued stand for. After
     * [value] of the empty board, it is every position both sides can reach without closing their
     * own triangle.
     */
    fun unfoldedValuePositions(): Long {
        val relabellings = (1..board.points).fold(1L) { product, k -> product * k }
        var total = 0L
        values.forEach { key, _ ->
            folding.key(folding.mine(key), folding.theirs(key), folding.pebbles(key))
            total += relabellings / folding.symmetries
        }
        return total
    }

    /**
     * Every position the two sides can reach from the empty board by taking turns, neither
     * closing their own triangle, folded: one per family of renumberings, with how many positions
     * it stands for. Positions where the side to move has no safe line left count too. On 6 points
     * the counts add up to 1,350,022, on 7 points to 359,421,531.
     */
    fun reachablePositions(): List<FoldedPosition> {
        val seen = LongByteMap()
        val queue = ArrayDeque<Long>()
        val found = ArrayList<FoldedPosition>()
        val relabellings = (1..board.points).fold(1L) { product, k -> product * k }
        fun visit(key: Long) {
            if (seen[key] >= 0) return
            seen[key] = 0
            queue.add(key)
        }
        visit(folding.key(0, 0))
        while (queue.isNotEmpty()) {
            val key = queue.removeFirst()
            val mine = folding.mine(key)
            val theirs = folding.theirs(key)
            folding.key(mine, theirs)
            found.add(FoldedPosition(mine, theirs, relabellings / folding.symmetries))
            var rest = board.allLines and (mine or theirs).inv()
            while (rest != 0) {
                val bit = rest and -rest
                rest = rest xor bit
                if (!board.closes(bit.countTrailingZeroBits(), mine)) visit(folding.key(theirs, mine or bit))
            }
        }
        return found
    }

    /**
     * How many folded positions a table of every position without pebbles would hold: every way
     * to share lines between the two sides with no triangle in either colour, whatever the counts.
     * Start lines and charms can make positions no game reaches by turns, so they count too.
     */
    fun everyPositionCount(): Int = everyPosition().size

    /**
     * Values every position [everyPositionCount] counts, as building a table would, and returns
     * how many there are. Afterwards [value] answers any position without pebbles from memory.
     */
    fun valueEveryPosition(): Int {
        val keys = everyPosition()
        for (key in keys) values.search(folding.mine(key), folding.theirs(key), 0)
        return keys.size
    }

    // Every folded position without pebbles, found by adding one line at a time to either side,
    // never closing a triangle. Any position with no triangle is reached this way.
    private fun everyPosition(): LongArray {
        val seen = LongByteMap()
        val queue = ArrayDeque<Long>()
        val found = ArrayList<Long>()
        fun visit(key: Long) {
            if (seen[key] >= 0) return
            seen[key] = 0
            queue.add(key)
        }
        visit(folding.key(0, 0))
        while (queue.isNotEmpty()) {
            val key = queue.removeFirst()
            found.add(key)
            val mine = folding.mine(key)
            val theirs = folding.theirs(key)
            var rest = board.allLines and (mine or theirs).inv()
            while (rest != 0) {
                val bit = rest and -rest
                rest = rest xor bit
                val i = bit.countTrailingZeroBits()
                if (!board.closes(i, mine)) visit(folding.key(mine or bit, theirs))
                if (!board.closes(i, theirs)) visit(folding.key(mine, theirs or bit))
            }
        }
        return found.toLongArray()
    }

    // The pebble folding for these pebbles, or null where [Folding] is faster: pebbles that keep
    // many renumberings (up to 240 on 7 points) leave symmetries its fingerprints find quickly. A
    // search keeps its pebbles, so the last layout is almost always the one asked for.
    private fun pebbleFolding(pebbles: Int): PebbleFolding? {
        if (pebbles == lastPebbles) return lastPebbleFolding
        val found = if (pebbles in pebbleFoldings) {
            pebbleFoldings[pebbles]
        } else {
            PebbleFolding(board, pebbles).takeIf { it.renumberings <= MAX_PEBBLE_RENUMBERINGS }.also { pebbleFoldings[pebbles] = it }
        }
        lastPebbles = pebbles
        lastPebbleFolding = found
        return found
    }

    private fun requireBoard(state: GameState) {
        require(state.board == board) { "This solver is for $board, not ${state.board}" }
        require(!state.isOver) { "The game is over: $state" }
    }

    private companion object {
        /** Up to this many renumberings, [PebbleFolding] is faster than [Folding] (docs/engine.md). */
        const val MAX_PEBBLE_RENUMBERINGS = 48
    }
}

/**
 * One position of [FoldedSolver.reachablePositions]: the side to move's lines ([mine]), the other
 * side's ([theirs]), and how many positions it stands for before folding ([count]).
 */
data class FoldedPosition(val mine: Int, val theirs: Int, val count: Long)
