package sixthstone.engine

/**
 * Renumbering a board's points. Two positions that differ only in how the points are numbered
 * play the same, so the solver's table keeps one of them: the one with the smallest [key].
 * A board of n points has n! relabellings: 720 on 6 points.
 */
internal class Relabelling(val board: Board) {
    private val lineCount = board.lineCount

    /** Every order of the points: permutation p sends point i to p[i]. */
    val permutations: List<IntArray> = permutations(board.points)

    // A mask is mapped five bits at a time: maps[p][c][v] is where the bits v of chunk c go.
    private val chunks = (lineCount + CHUNK - 1) / CHUNK
    private val maps: Array<IntArray> = Array(permutations.size) { p ->
        val perm = permutations[p]
        val lineMap = IntArray(lineCount) { i ->
            val line = board.line(i)
            board.index(Line.between(perm[line.a], perm[line.b]))
        }
        IntArray(chunks * (1 shl CHUNK)) { entry ->
            val chunk = entry shr CHUNK
            val v = entry and ((1 shl CHUNK) - 1)
            var out = 0
            for (bit in 0 until CHUNK) {
                val line = chunk * CHUNK + bit
                if (v and (1 shl bit) != 0 && line < lineCount) out = out or (1 shl lineMap[line])
            }
            out
        }
    }

    /** [mask] with its points renumbered by permutation [p]. */
    fun map(p: Int, mask: Int): Int {
        val table = maps[p]
        var out = 0
        var rest = mask
        var chunk = 0
        while (rest != 0) {
            out = out or table[(chunk shl CHUNK) or (rest and ((1 shl CHUNK) - 1))]
            rest = rest ushr CHUNK
            chunk++
        }
        return out
    }

    /** The key of a position: the mover's lines above the other side's. */
    fun key(mine: Int, theirs: Int): Long = (mine.toLong() shl lineCount) or theirs.toLong()

    fun mine(key: Long): Int = (key ushr lineCount).toInt()

    fun theirs(key: Long): Int = (key and ((1L shl lineCount) - 1)).toInt()

    /** The smallest key among every relabelling of the position. */
    fun canonical(mine: Int, theirs: Int): Long {
        var best = Long.MAX_VALUE
        for (p in maps.indices) {
            val k = key(map(p, mine), map(p, theirs))
            if (k < best) best = k
        }
        return best
    }

    companion object {
        private const val CHUNK = 5

        fun permutations(n: Int): List<IntArray> {
            val out = mutableListOf<IntArray>()
            fun extend(prefix: IntArray, used: Int, size: Int) {
                if (size == n) {
                    out.add(prefix.copyOf())
                    return
                }
                for (point in 0 until n) {
                    if (used and (1 shl point) != 0) continue
                    prefix[size] = point
                    extend(prefix, used or (1 shl point), size + 1)
                }
            }
            extend(IntArray(n), 0, 0)
            return out
        }
    }
}
