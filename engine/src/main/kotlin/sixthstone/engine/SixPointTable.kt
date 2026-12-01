package sixthstone.engine

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream

/**
 * The value of every 6-point position without pebbles, solved when the engine is built, so the
 * phone looks values up instead of searching.
 *
 * "Every position" means every way to share out lines between the two sides with no triangle in
 * either colour, whatever the counts, so a level's start lines and a charm's effects are covered
 * too. Positions that differ only in how the points are numbered play the same, so the table
 * keeps one of each: the one with the smallest key over the 720 relabellings.
 *
 * The file (`six-points.bin` beside this class) holds a header, then every kept position's key
 * in increasing order, then each one's value, one byte each:
 *
 * | Bytes | What |
 * | --- | --- |
 * | 4 | `SIX1`, the format |
 * | 4 | the number of positions, n |
 * | 4 × n | the keys: the mover's 15 lines above the other side's 15, as an int |
 * | n | the values: outcome × 32 + lines to the end (outcome 0 win, 1 loss, 2 draw) |
 */
class SixPointTable private constructor(private val keys: IntArray, private val values: ByteArray) {
    private val relabelling = Relabelling(BOARD)

    /** How many positions the table holds, after folding the relabellings. */
    val size: Int get() = keys.size

    /** The value of [state] for the side to move. The board has 6 points and no pebbles. */
    fun value(state: GameState): Value {
        require(state.board == BOARD && state.pebbles == 0) { "The table holds 6 points without pebbles: $state" }
        require(!state.isOver) { "The game is over: $state" }
        return value(state.mask(state.toMove), state.mask(state.toMove.opponent))
    }

    /**
     * Every free line of [state] and the value, for the side to move, of drawing it, as
     * [Solver.lineValues] gives them. The board has 6 points and no pebbles.
     */
    fun lineValues(state: GameState): Map<Line, Value> {
        require(state.board == BOARD && state.pebbles == 0) { "The table holds 6 points without pebbles: $state" }
        require(!state.isOver) { "The game is over: $state" }
        val mine = state.mask(state.toMove)
        val theirs = state.mask(state.toMove.opponent)
        return state.freeLines().associateWith { line ->
            val i = BOARD.index(line)
            if (BOARD.closes(i, mine)) {
                Value(Outcome.LOSS, 1)
            } else {
                val after = value(theirs, mine or (1 shl i))
                Value(after.outcome.flipped, after.linesToEnd + 1)
            }
        }
    }

    /** The value for the side to move, which owns [mine] while the other side owns [theirs]. */
    fun value(mine: Int, theirs: Int): Value {
        checkPosition(BOARD, mine, theirs, 0)
        val key = relabelling.canonical(mine, theirs).toInt()
        val at = keys.binarySearch(key)
        check(at >= 0) { "The table has no position ${BOARD.linesIn(mine)} / ${BOARD.linesIn(theirs)}" }
        return Value.decode(values[at].toInt())
    }

    companion object {
        /** Where the engine keeps the table, on its class path. */
        const val RESOURCE: String = "/sixthstone/engine/six-points.bin"

        private const val FORMAT = 0x53495831 // "SIX1"

        private val BOARD = Board.of(6)

        /** Reads the table shipped with the engine. */
        fun load(): SixPointTable {
            val stream = SixPointTable::class.java.getResourceAsStream(RESOURCE)
                ?: error("The 6-point table $RESOURCE is missing: build the engine with Gradle")
            return stream.use(::read)
        }

        /** Reads a table written by [write]. */
        fun read(input: InputStream): SixPointTable {
            val data = DataInputStream(input.buffered())
            check(data.readInt() == FORMAT) { "Not a 6-point table" }
            val n = data.readInt()
            val bytes = ByteArray(4 * n)
            data.readFully(bytes)
            val keys = IntArray(n) {
                ((bytes[4 * it].toInt() and 0xff) shl 24) or ((bytes[4 * it + 1].toInt() and 0xff) shl 16) or
                    ((bytes[4 * it + 2].toInt() and 0xff) shl 8) or (bytes[4 * it + 3].toInt() and 0xff)
            }
            val values = ByteArray(n)
            data.readFully(values)
            return SixPointTable(keys, values)
        }

        /** Solves every 6-point position and writes the table to [output]. Takes a few seconds. */
        fun write(output: OutputStream) {
            val relabelling = Relabelling(BOARD)
            val search = Search(BOARD) { mine, theirs, _ -> relabelling.canonical(mine, theirs) }
            for (key in positions(relabelling)) {
                search.search(relabelling.mine(key), relabelling.theirs(key), 0)
            }
            val entries = ArrayList<Long>(search.size)
            search.forEach { key, code -> entries.add((key shl 8) or code.toLong()) }
            entries.sort()
            val data = DataOutputStream(output.buffered())
            data.writeInt(FORMAT)
            data.writeInt(entries.size)
            for (entry in entries) data.writeInt((entry ushr 8).toInt())
            for (entry in entries) data.writeByte((entry and 0xff).toInt())
            data.flush()
        }

        /**
         * The smallest key of every position, found by adding one line at a time to either side,
         * never closing a triangle. Any position with no triangle is reached this way.
         */
        private fun positions(relabelling: Relabelling): LongArray {
            val seen = LongByteMap()
            val queue = ArrayDeque<Long>()
            val start = relabelling.canonical(0, 0)
            seen[start] = 0
            queue.add(start)
            val found = ArrayList<Long>()
            while (queue.isNotEmpty()) {
                val key = queue.removeFirst()
                found.add(key)
                val mine = relabelling.mine(key)
                val theirs = relabelling.theirs(key)
                var rest = BOARD.allLines and (mine or theirs).inv()
                while (rest != 0) {
                    val bit = rest and -rest
                    rest = rest xor bit
                    val i = bit.countTrailingZeroBits()
                    if (!BOARD.closes(i, mine)) visit(relabelling.canonical(mine or bit, theirs), seen, queue)
                    if (!BOARD.closes(i, theirs)) visit(relabelling.canonical(mine, theirs or bit), seen, queue)
                }
            }
            return found.toLongArray()
        }

        private fun visit(key: Long, seen: LongByteMap, queue: ArrayDeque<Long>) {
            if (seen[key] >= 0) return
            seen[key] = 0
            queue.add(key)
        }
    }
}
