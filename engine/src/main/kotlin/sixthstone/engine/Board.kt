package sixthstone.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A line between points [a] and [b], always with a < b. Its text form is `a-b`, for example `0-3`.
 * Whether it fits a board is the board's question ([Board.contains]).
 */
data class Line(val a: Int, val b: Int) {
    init {
        require(a in 0 until b) { "A line runs from a lower point to a higher one, not $a-$b" }
    }

    override fun toString(): String = "$a-$b"

    companion object {
        /** The line between two different points, given in either order. */
        fun between(p: Int, q: Int): Line = if (p < q) Line(p, q) else Line(q, p)

        /** Reads `a-b` (either order). */
        fun parse(text: String): Line {
            val parts = text.trim().split('-')
            val p = parts.getOrNull(0)?.toIntOrNull()
            val q = parts.getOrNull(1)?.toIntOrNull()
            require(parts.size == 2 && p != null && q != null && p != q) { "Bad line '$text'" }
            return between(p, q)
        }
    }
}

/** Three points, sorted, and the three lines between them. */
data class Triangle(val a: Int, val b: Int, val c: Int) {
    init {
        require(a in 0 until b && b < c) { "A triangle's points are sorted: $a, $b, $c" }
    }

    val lines: List<Line> get() = listOf(Line(a, b), Line(a, c), Line(b, c))

    override fun toString(): String = "$a-$b-$c"
}

/** Where a point sits on screen: on a circle of radius 1 around (0, 0), with y growing down. */
data class Position(val x: Double, val y: Double)

/**
 * A board of [points] points, 4 to 7, on a regular polygon, numbered clockwise from the top
 * starting at 0. Every pair of points has one line. Lines are numbered in the order (0,1), (0,2)
 * … (0,n−1), (1,2) … (n−2,n−1), and a set of lines is a bit mask: bit i is line i. 21 lines fit in
 * an [Int].
 *
 * Only triangles whose three corners are points count. Lines that cross on screen make no
 * corner, so a line can only close a triangle with the two lines from its ends to a third point.
 */
class Board private constructor(val points: Int) {
    val lineCount: Int = points * (points - 1) / 2

    /** Every line, in index order. */
    val lines: List<Line> = buildList {
        for (a in 0 until points) for (b in a + 1 until points) add(Line(a, b))
    }

    /** Every line as a mask. */
    val allLines: Int = (1 shl lineCount) - 1

    /**
     * For line i, one entry per third point c (in increasing order): the mask of the two lines
     * (a,c) and (b,c) that close a triangle with it. The same table as the reference solver's `tri`.
     */
    internal val closers: Array<IntArray> = Array(lineCount) { i ->
        val (a, b) = lines[i]
        (0 until points).filter { it != a && it != b }
            .map { c -> (1 shl index(Line.between(a, c))) or (1 shl index(Line.between(b, c))) }
            .toIntArray()
    }

    fun contains(line: Line): Boolean = line.b < points

    /** The index of [line], which must be on this board. */
    fun index(line: Line): Int {
        require(contains(line)) { "Line $line is not on a board of $points points" }
        return line.a * (2 * points - line.a - 1) / 2 + (line.b - line.a - 1)
    }

    fun line(index: Int): Line = lines[index]

    /** The lines in [mask], in index order. */
    fun linesIn(mask: Int): List<Line> = lines.filterIndexed { i, _ -> mask and (1 shl i) != 0 }

    /** The mask of [lines]. */
    fun maskOf(lines: Collection<Line>): Int = lines.fold(0) { mask, line -> mask or (1 shl index(line)) }

    /**
     * The pairs of lines that close a triangle with line [index], one pair per third point, in
     * increasing order of that point: ((a,c), (b,c)).
     */
    fun closingPairs(index: Int): List<Pair<Line, Line>> {
        val (a, b) = lines[index]
        return (0 until points).filter { it != a && it != b }.map { c -> Line.between(a, c) to Line.between(b, c) }
    }

    /** True if adding line [index] to the lines in [mask] makes a triangle all of [mask]'s lines. */
    fun closes(index: Int, mask: Int): Boolean = closers[index].any { mask and it == it }

    /** The triangle that line [index] closes with the lines in [mask], or null. */
    fun triangleClosedBy(index: Int, mask: Int): Triangle? {
        val (a, b) = lines[index]
        for (c in 0 until points) {
            if (c == a || c == b) continue
            val pair = (1 shl index(Line.between(a, c))) or (1 shl index(Line.between(b, c)))
            if (mask and pair == pair) {
                val corners = intArrayOf(a, b, c).sorted()
                return Triangle(corners[0], corners[1], corners[2])
            }
        }
        return null
    }

    /** A triangle whose three lines are all in [mask], or null. */
    fun triangleIn(mask: Int): Triangle? {
        for (i in 0 until lineCount) {
            if (mask and (1 shl i) == 0) continue
            triangleClosedBy(i, mask)?.let { return it }
        }
        return null
    }

    /** Where point [point] sits: point 0 at the top, the rest clockwise as seen on screen. */
    fun position(point: Int): Position {
        require(point in 0 until points) { "No point $point on a board of $points points" }
        val angle = 2 * PI * point / points
        return Position(sin(angle), -cos(angle))
    }

    override fun toString(): String = "Board($points points)"

    companion object {
        /** The board sizes the game uses, in points. */
        val POINT_COUNTS: IntRange = 4..7

        private val boards = POINT_COUNTS.associateWith { Board(it) }

        /** The board of [points] points, 4 to 7. */
        fun of(points: Int): Board =
            boards[points] ?: throw IllegalArgumentException("A board has 4 to 7 points, not $points")
    }
}
