package sixthstone.engine

/**
 * Renumbering a board's points. Two positions that differ only in how the points are numbered
 * play the same, so the folded solver keeps one of them ([Folding], [PebbleFolding]).
 */
internal object Relabelling {
    /** Every order of the points 0 until [n]: permutation p sends point i to p[i]. n! in all. */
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
