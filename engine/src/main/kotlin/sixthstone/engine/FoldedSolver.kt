package sixthstone.engine

/**
 * The exact solver with the relabellings of the points folded into one: a position and every
 * renumbering of it share one place in memory. It answers the same as [Solver] and
 * [OutcomeSearch] and remembers far fewer positions, which is what makes 7 points possible.
 *
 * Like [Solver], it sees through fog and ignores charms.
 */
class FoldedSolver(val board: Board) {
    private val folding = Folding(board)
    private val foldedKey = { mine: Int, theirs: Int, pebbles: Int -> folding.key(mine, theirs, pebbles) }
    private val outcomes = OutcomeSearch(board, foldedKey)
    private val values = Search(board, foldedKey)

    /** How many folded positions [outcome] has met so far. */
    val outcomePositions: Int get() = outcomes.positionsSearched

    /** How many folded positions [value] has valued so far. */
    val valuePositions: Int get() = values.size

    /** Win, loss or draw for the side to move, stopping at the first winning line, as [OutcomeSearch]. */
    fun outcome(mine: Int, theirs: Int, pebbles: Int = 0): Outcome = outcomes.outcome(mine, theirs, pebbles)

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
     * How many folded positions a table of every position without pebbles would hold: every way
     * to share lines between the two sides with no triangle in either colour, whatever the counts,
     * as the 6-point table holds them.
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

    private fun requireBoard(state: GameState) {
        require(state.board == board) { "This solver is for $board, not ${state.board}" }
        require(!state.isOver) { "The game is over: $state" }
    }
}
