package sixthstone.engine

/**
 * Folds the relabellings of a board's points into one, fast enough for 7 points (5,040
 * relabellings). [Relabelling] tries every relabelling. This one tries only those that put the
 * points in order of a fingerprint that renumbering can't change (how many lines of each kind
 * meet at the point, and the same for its neighbours), with every order of points whose
 * fingerprints are equal. Positions that differ only in how the points are numbered get the same
 * [key].
 *
 * Its keys are not [Relabelling]'s: the two pick different representatives. One instance is not
 * safe to share between threads.
 */
internal class Folding(val board: Board) {
    private val n = board.points
    private val lineCount = board.lineCount
    private val lineA = IntArray(lineCount) { board.line(it).a }
    private val lineB = IntArray(lineCount) { board.line(it).b }
    private val index = Array(n) { a -> IntArray(n) { b -> if (a == b) -1 else board.index(Line.between(a, b)) } }

    // Scratch space for one call. Kind 0 is the mover's lines, 1 the other side's, 2 the pebbles.
    private val adjacent = Array(KINDS) { IntArray(n) }
    private val linesOf = Array(KINDS) { IntArray(lineCount) }
    private val countOf = IntArray(KINDS)
    private val print = LongArray(n)
    private val next = LongArray(n)
    private val salted = Array(KINDS) { LongArray(n) }
    private val order = IntArray(n)
    private val classStart = IntArray(n)
    private val classEnd = IntArray(n)
    private val label = IntArray(n)
    private val mapped = IntArray(KINDS)
    private var best = Long.MAX_VALUE

    /**
     * How many relabellings leave the last [key] call's position as it is: its symmetries, at
     * least 1. The position stands for n! / symmetries positions before folding.
     */
    var symmetries: Int = 0
        private set

    /**
     * The same key for every relabelling of the position: the mover's lines, then the other
     * side's, then the pebbles, from the highest bits down.
     */
    fun key(mine: Int, theirs: Int, pebbles: Int = 0): Long {
        for (kind in 0 until KINDS) {
            adjacent[kind].fill(0)
            countOf[kind] = 0
            var rest = when (kind) {
                0 -> mine
                1 -> theirs
                else -> pebbles
            }
            while (rest != 0) {
                val i = rest.countTrailingZeroBits()
                rest = rest and (rest - 1)
                adjacent[kind][lineA[i]] = adjacent[kind][lineA[i]] or (1 shl lineB[i])
                adjacent[kind][lineB[i]] = adjacent[kind][lineB[i]] or (1 shl lineA[i])
                linesOf[kind][countOf[kind]++] = i
            }
        }
        for (p in 0 until n) {
            print[p] = ((adjacent[0][p].countOneBits() * 8 + adjacent[1][p].countOneBits()) * 8 +
                adjacent[2][p].countOneBits()).toLong()
        }
        // Two rounds of refinement: a point's fingerprint takes in its neighbours' fingerprints,
        // kind by kind.
        repeat(2) {
            for (kind in 0 until KINDS) for (q in 0 until n) salted[kind][q] = mix(print[q] + SALT[kind])
            for (p in 0 until n) {
                var sum = print[p] * 31
                for (kind in 0 until KINDS) {
                    var s = 0L
                    var neighbours = adjacent[kind][p]
                    while (neighbours != 0) {
                        s += salted[kind][neighbours.countTrailingZeroBits()]
                        neighbours = neighbours and (neighbours - 1)
                    }
                    sum = sum * 17 + s
                }
                next[p] = mix(sum)
            }
            next.copyInto(print)
        }
        // Points in decreasing order of fingerprint; equal fingerprints form a class.
        for (p in 0 until n) order[p] = p
        for (i in 1 until n) {
            val p = order[i]
            var j = i - 1
            while (j >= 0 && print[order[j]] < print[p]) {
                order[j + 1] = order[j]
                j--
            }
            order[j + 1] = p
        }
        var start = 0
        for (i in 1..n) {
            if (i == n || print[order[i]] != print[order[start]]) {
                for (k in start until i) {
                    classStart[k] = start
                    classEnd[k] = i
                }
                start = i
            }
        }
        best = Long.MAX_VALUE
        symmetries = 0
        place(0, 0)
        return best
    }

    // Gives label `slot` to each unused point of the class holding that slot in turn, then fills
    // the next slot. A full labelling maps the position and keeps the smallest key.
    private fun place(slot: Int, used: Int) {
        if (slot == n) {
            for (kind in 0 until KINDS) {
                var m = 0
                val lines = linesOf[kind]
                for (k in 0 until countOf[kind]) {
                    val i = lines[k]
                    m = m or (1 shl index[label[lineA[i]]][label[lineB[i]]])
                }
                mapped[kind] = m
            }
            val key = (mapped[0].toLong() shl (2 * lineCount)) or (mapped[1].toLong() shl lineCount) or mapped[2].toLong()
            if (key < best) {
                best = key
                symmetries = 1
            } else if (key == best) {
                symmetries++
            }
            return
        }
        for (k in classStart[slot] until classEnd[slot]) {
            val p = order[k]
            if (used and (1 shl p) != 0) continue
            label[p] = slot
            place(slot + 1, used or (1 shl p))
        }
    }

    fun mine(key: Long): Int = ((key ushr (2 * lineCount)) and lineMask).toInt()

    fun theirs(key: Long): Int = ((key ushr lineCount) and lineMask).toInt()

    fun pebbles(key: Long): Int = (key and lineMask).toInt()

    private val lineMask = (1L shl lineCount) - 1

    private fun mix(x: Long): Long {
        var z = x * -7046029254386353131L
        z = z xor (z ushr 29)
        return z * -4658895280553007687L
    }

    private companion object {
        const val KINDS = 3
        val SALT = longArrayOf(0x2545F491L, 0x5BD1E995L, 0x1B873593L)
    }
}

/**
 * Folds the renumberings of a board's points that leave [pebbles] where they are. Pebbles never
 * move during a search, so only these renumberings turn one of its positions into another, and
 * folding over them alone joins exactly the positions [Folding] joins. Pebbles leave few such
 * renumberings (12 for pebbles on 0-1 1-2 2-3 of 7 points, at most 240), so trying each one
 * through lookup tables is faster than [Folding]'s fingerprints.
 *
 * Its keys have [Folding]'s layout and keep the pebbles as they are. Every key from either class
 * is the masks of a renumbering of its position, so one memory can hold keys from both.
 */
internal class PebbleFolding(val board: Board, val pebbles: Int) {
    private val lineCount = board.lineCount
    private val chunks = (lineCount + CHUNK - 1) / CHUNK

    // maps[(r * chunks + c) * 2^CHUNK + v]: where renumbering r sends the bits v of chunk c.
    private val maps: IntArray
    private val count: Int

    init {
        val kept = Relabelling.permutations(board.points).map { perm ->
            IntArray(lineCount) { i ->
                val line = board.line(i)
                board.index(Line.between(perm[line.a], perm[line.b]))
            }
        }.filter { lineMap -> map(lineMap, pebbles) == pebbles }
        count = kept.size
        maps = IntArray(count * chunks shl CHUNK)
        for ((r, lineMap) in kept.withIndex()) {
            for (c in 0 until chunks) {
                for (v in 0 until (1 shl CHUNK)) maps[((r * chunks + c) shl CHUNK) or v] = map(lineMap, v shl (c * CHUNK))
            }
        }
    }

    /** How many renumberings leave the pebbles where they are, the identity included. */
    val renumberings: Int get() = count

    /** The same key for every renumbering of the position that keeps the pebbles in place. */
    fun key(mine: Int, theirs: Int): Long {
        // The smallest image of the mover's lines first, then the smallest image of the other side's among those.
        var bestMine = Int.MAX_VALUE
        for (r in 0 until count) {
            val m = apply(r, mine)
            if (m < bestMine) bestMine = m
        }
        var bestTheirs = Int.MAX_VALUE
        for (r in 0 until count) {
            if (apply(r, mine) != bestMine) continue
            val t = apply(r, theirs)
            if (t < bestTheirs) bestTheirs = t
        }
        return (bestMine.toLong() shl (2 * lineCount)) or (bestTheirs.toLong() shl lineCount) or pebbles.toLong()
    }

    private fun apply(r: Int, mask: Int): Int {
        var out = 0
        var rest = mask
        var at = r * chunks shl CHUNK
        while (rest != 0) {
            out = out or maps[at or (rest and CHUNK_MASK)]
            rest = rest ushr CHUNK
            at += 1 shl CHUNK
        }
        return out
    }

    private fun map(lineMap: IntArray, mask: Int): Int {
        var out = 0
        for (i in 0 until lineCount) if (mask and (1 shl i) != 0) out = out or (1 shl lineMap[i])
        return out
    }

    private companion object {
        const val CHUNK = 7
        const val CHUNK_MASK = (1 shl CHUNK) - 1
    }
}
