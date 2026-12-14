package sixthstone.engine

import kotlin.time.TimeMark

/** How a game ends with perfect play, for the side to move. */
enum class Outcome {
    WIN,
    LOSS,
    DRAW;

    /** The same result seen by the other side. */
    val flipped: Outcome get() = when (this) {
        WIN -> LOSS
        LOSS -> WIN
        DRAW -> DRAW
    }
}

/**
 * A position's value with perfect play, for the side to move: its [outcome], and how many more
 * lines are drawn before the game ends ([linesToEnd]), counting the last one. The winner ends the
 * game as soon as it can, and the loser puts it off as long as it can, so the computer wins fast
 * and loses slowly. A draw ends only when every free line is drawn, so its [linesToEnd] is the
 * number of free lines.
 */
data class Value(val outcome: Outcome, val linesToEnd: Int) {
    /** True if this is better for the side it belongs to than [other]. */
    fun betterThan(other: Value): Boolean = rank > other.rank

    // Wins sooner beat wins later, a draw beats any loss, and losses later beat losses sooner.
    private val rank: Int get() = when (outcome) {
        Outcome.WIN -> 100 - linesToEnd
        Outcome.DRAW -> 0
        Outcome.LOSS -> linesToEnd - 100
    }

    override fun toString(): String = "${outcome.name.lowercase()} in $linesToEnd"

    internal fun encode(): Int = (outcome.ordinal shl 5) or linesToEnd

    companion object {
        private val all = Array(3 * 32) { Value(Outcome.entries[it shr 5], it and 31) }

        internal fun decode(code: Int): Value = all[code]
    }
}

/**
 * The exact solver. It searches every position that perfect play could pass through, remembers
 * each one's [Value], and answers from memory when it meets a position again. One solver can
 * answer many questions about one board; its memory grows with each.
 *
 * The solver sees every line as it is: fog doesn't hide anything from it, and it ignores charms.
 */
class Solver(val board: Board) {
    private val search = Search(board, ::rawKey)

    /** How many different positions the solver has valued so far. */
    val positionsSearched: Int get() = search.size

    /** The value of [state] for the side to move. The game must not be over. */
    fun value(state: GameState): Value {
        requireBoard(state)
        return value(state.mask(state.toMove), state.mask(state.toMove.opponent), state.pebbles)
    }

    /**
     * The value for the side to move of the position where it owns the lines [mine], the other
     * side owns [theirs], and [pebbles] block lines. Neither side may hold a triangle.
     */
    fun value(mine: Int, theirs: Int, pebbles: Int = 0): Value {
        checkPosition(board, mine, theirs, pebbles)
        return Value.decode(search.search(mine, theirs, pebbles))
    }

    /**
     * Every free line of [state] and the value, for the side to move, of drawing it. A line that
     * closes the mover's own triangle loses at once: a loss in 1.
     */
    fun lineValues(state: GameState): Map<Line, Value> {
        requireBoard(state)
        val mine = state.mask(state.toMove)
        val theirs = state.mask(state.toMove.opponent)
        return state.freeLines().associateWith { line ->
            val i = board.index(line)
            if (board.closes(i, mine)) {
                Value(Outcome.LOSS, 1)
            } else {
                val after = Value.decode(search.search(theirs, mine or (1 shl i), state.pebbles))
                Value(after.outcome.flipped, after.linesToEnd + 1)
            }
        }
    }

    /** The free lines of [state] that perfect play would draw: every line with the best value. */
    fun bestLines(state: GameState): List<Line> {
        val values = lineValues(state)
        val best = values.values.reduce { a, b -> if (b.betterThan(a)) b else a }
        return values.filterValues { it == best }.keys.toList()
    }

    private fun requireBoard(state: GameState) {
        require(state.board == board) { "This solver is for $board, not ${state.board}" }
        require(!state.isOver) { "The game is over: $state" }
    }
}

/**
 * The reference solver on start-here, as written: it knows only win, loss or draw, tries lines in
 * index order and stops at the first one that wins. It searches far fewer positions than
 * [Solver], and its counts are the ones start-here quotes as positions searched.
 *
 * [FoldedSolver]'s copy tries lines in a better order instead ([ordered]), which finds a winning
 * line sooner and so searches fewer positions; the results are the same.
 */
class OutcomeSearch internal constructor(
    val board: Board,
    private val key: (mine: Int, theirs: Int, pebbles: Int) -> Long,
    // A value search's memory under the same key, read before searching: a value's code
    // ([Value.encode]) for a position it has valued, or -1.
    private val known: ((key: Long) -> Int)? = null,
    // Try the side to move's lines in [order]'s order, not index order.
    private val ordered: Boolean = false,
) {
    constructor(board: Board) : this(board, ::rawKey)

    private val memo = LongByteMap()

    // One list of lines per number of lines drawn, so the search allocates nothing.
    private val orders = Array(board.lineCount + 1) { IntArray(board.lineCount) }

    /** How many different positions the search has met so far. */
    val positionsSearched: Int get() = memo.size

    /** Who wins with perfect play from the empty board: the result for the first player. */
    fun fromEmpty(): Outcome = outcome(0, 0)

    /** The result for the side to move, as in [Solver.value]. */
    fun outcome(mine: Int, theirs: Int, pebbles: Int = 0): Outcome {
        checkPosition(board, mine, theirs, pebbles)
        return Outcome.entries[search(mine, theirs, pebbles)]
    }

    // [outcome] without checking the position.
    internal fun outcomeOf(mine: Int, theirs: Int, pebbles: Int): Outcome = Outcome.entries[search(mine, theirs, pebbles)]

    private fun search(mine: Int, theirs: Int, pebbles: Int): Int {
        val key = key(mine, theirs, pebbles)
        val remembered = memo[key]
        if (remembered >= 0) return remembered
        val valued = known?.invoke(key) ?: -1
        if (valued >= 0) return valued shr 5
        val free = board.allLines and (mine or theirs or pebbles).inv()
        var result = Outcome.LOSS.ordinal
        if (free == 0) {
            result = Outcome.DRAW.ordinal
        } else {
            var draw = false
            if (ordered) {
                val lines = orders[(mine or theirs).countOneBits()]
                val count = order(mine, theirs, free, lines)
                for (j in 0 until count) {
                    val child = search(theirs, mine or (1 shl (lines[j] and 31)), pebbles)
                    if (child == Outcome.LOSS.ordinal) {
                        result = Outcome.WIN.ordinal
                        break
                    }
                    if (child == Outcome.DRAW.ordinal) draw = true
                }
            } else {
                var rest = free
                while (rest != 0) {
                    val bit = rest and -rest
                    rest = rest xor bit
                    if (board.closes(bit.countTrailingZeroBits(), mine)) continue
                    val child = search(theirs, mine or bit, pebbles)
                    if (child == Outcome.LOSS.ordinal) {
                        result = Outcome.WIN.ordinal
                        break
                    }
                    if (child == Outcome.DRAW.ordinal) draw = true
                }
            }
            if (result != Outcome.WIN.ordinal && draw) result = Outcome.DRAW.ordinal
        }
        memo[key] = result
        return result
    }

    /**
     * Puts the side to move's safe lines into [out], most promising first, and returns how many
     * there are. A Sim player runs out of safe lines and loses, so a good line keeps its own safe
     * lines and uses up the other side's. First come the lines the other side could draw too, then
     * those that only the side to move can draw, which keep. Within each, the fewer of the mover's
     * free lines a line would make unsafe, the sooner it is tried; equal lines go in index order.
     * Each entry is the line's score times 32 plus its index.
     */
    private fun order(mine: Int, theirs: Int, free: Int, out: IntArray): Int {
        var count = 0
        var rest = free
        while (rest != 0) {
            val bit = rest and -rest
            rest = rest xor bit
            val i = bit.countTrailingZeroBits()
            var safe = true
            var onlyMine = false
            var madeUnsafe = 0
            for (pair in board.closers[i]) {
                val own = pair and mine
                if (own == pair) {
                    safe = false
                    break
                }
                if (pair and theirs == pair) onlyMine = true
                // One of the two is the mover's and the other free: that one becomes unsafe.
                if (own != 0 && pair and free != 0) madeUnsafe++
            }
            if (!safe) continue
            val entry = (((if (onlyMine) ONLY_MINE else 0) + madeUnsafe) shl 5) or i
            var j = count++
            while (j > 0 && out[j - 1] > entry) {
                out[j] = out[j - 1]
                j--
            }
            out[j] = entry
        }
        return count
    }

    private companion object {
        // Above any count of lines made unsafe: at most one per third point.
        const val ONLY_MINE = 8
    }
}

/**
 * The search behind [Solver] and [FoldedSolver]. [key] names a position in the memory; the folded
 * solver's key folds the relabellings of the points into one.
 *
 * A search can be given a time limit ([within]). It stops when the limit passes, and every
 * position it valued before then stays in memory: a position is stored only once its value is
 * known, so the next search carries on from there and values nothing twice.
 */
internal class Search(val board: Board, private val key: (mine: Int, theirs: Int, pebbles: Int) -> Long) {
    private val memo = LongByteMap()
    private var deadline: TimeMark? = null
    private var sinceCheck = 0

    val size: Int get() = memo.size

    /** The value's code ([Value.decode]) for the position with this key, if in memory, else -1. */
    fun known(key: Long): Int = memo[key]

    /** Calls [action] with every key in memory and its value's code ([Value.decode]). */
    inline fun forEach(action: (key: Long, code: Int) -> Unit) = memoForIteration().forEach(action)

    @PublishedApi internal fun memoForIteration(): LongByteMap = memo

    /**
     * Runs [block], which searches, until [deadline] passes: its result, or null if time ran out
     * first. Positions already in memory cost no time, so with a deadline already passed the
     * block still answers from memory, but values nothing new.
     */
    fun <T> within(deadline: TimeMark, block: () -> T): T? {
        this.deadline = deadline
        sinceCheck = 0
        return try {
            block()
        } catch (_: OutOfTime) {
            null
        } finally {
            this.deadline = null
        }
    }

    /** The value's code ([Value.decode]) for the side to move. */
    fun search(mine: Int, theirs: Int, pebbles: Int): Int {
        val k = key(mine, theirs, pebbles)
        val known = memo[k]
        if (known >= 0) return known
        // The clock is read at the first new position, then once every CHECK_EVERY, so reading
        // it costs next to nothing.
        val deadline = deadline
        if (deadline != null && sinceCheck++ % CHECK_EVERY == 0 && deadline.hasPassedNow()) throw OutOfTime
        val free = board.allLines and (mine or theirs or pebbles).inv()
        val result = if (free == 0) {
            Value(Outcome.DRAW, 0).encode()
        } else {
            var soonestWin = Int.MAX_VALUE
            var latestLoss = 0
            var draw = false
            var safe = false
            var rest = free
            while (rest != 0) {
                val bit = rest and -rest
                rest = rest xor bit
                if (board.closes(bit.countTrailingZeroBits(), mine)) continue
                safe = true
                val child = search(theirs, mine or bit, pebbles)
                val lines = (child and 31) + 1
                when (child shr 5) {
                    Outcome.LOSS.ordinal -> if (lines < soonestWin) soonestWin = lines
                    Outcome.DRAW.ordinal -> draw = true
                    else -> if (lines > latestLoss) latestLoss = lines
                }
            }
            when {
                !safe -> Value(Outcome.LOSS, 1)
                soonestWin != Int.MAX_VALUE -> Value(Outcome.WIN, soonestWin)
                draw -> Value(Outcome.DRAW, free.countOneBits())
                else -> Value(Outcome.LOSS, latestLoss)
            }.encode()
        }
        memo[k] = result
        return result
    }

    // Thrown through the search when time runs out; without a stack trace, which would cost more.
    private object OutOfTime : RuntimeException(null, null, false, false)

    private companion object {
        const val CHECK_EVERY = 256
    }
}

/** A position's key in a memory that doesn't fold relabellings. */
internal fun rawKey(mine: Int, theirs: Int, pebbles: Int): Long =
    mine.toLong() or (theirs.toLong() shl 21) or (pebbles.toLong() shl 42)

/** Checks that a position is on [board], with its lines in one place each and no triangle. */
internal fun checkPosition(board: Board, mine: Int, theirs: Int, pebbles: Int) {
    val all = board.allLines
    require(mine and all.inv() == 0 && theirs and all.inv() == 0 && pebbles and all.inv() == 0) {
        "A line is not on $board"
    }
    require(mine and theirs == 0 && (mine or theirs) and pebbles == 0) { "A line is in two places" }
    require(board.triangleIn(mine) == null && board.triangleIn(theirs) == null) {
        "A side holds a triangle: the game is over"
    }
}
