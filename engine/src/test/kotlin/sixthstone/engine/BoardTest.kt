package sixthstone.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BoardTest {
    @Test
    fun boardsHaveFourToSevenPoints() {
        assertEquals(listOf(4, 5, 6, 7), Board.POINT_COUNTS.toList())
        assertFailsWith<IllegalArgumentException> { Board.of(3) }
        assertFailsWith<IllegalArgumentException> { Board.of(8) }
    }

    @Test
    fun lineCountsMatchTheBoardTable() {
        assertEquals(mapOf(4 to 6, 5 to 10, 6 to 15, 7 to 21), Board.POINT_COUNTS.associateWith { Board.of(it).lineCount })
    }

    @Test
    fun lineOrderOnFourPoints() {
        assertEquals("0-1 0-2 0-3 1-2 1-3 2-3", Board.of(4).lines.joinToString(" "))
    }

    /** The Appendix numbers lines in the order of Python's itertools.combinations(range(n), 2). */
    @Test
    fun lineIndicesMatchTheAppendix() {
        for (n in Board.POINT_COUNTS) {
            val board = Board.of(n)
            val combinations = (0 until n).flatMap { a -> (a + 1 until n).map { b -> Line(a, b) } }
            assertEquals(combinations, board.lines, "n=$n")
            combinations.forEachIndexed { i, line ->
                assertEquals(i, board.index(line), "index of $line, n=$n")
                assertEquals(line, board.line(i))
            }
        }
    }

    @Test
    fun everyPairOfPointsHasExactlyOneLine() {
        for (n in Board.POINT_COUNTS) {
            val board = Board.of(n)
            for (p in 0 until n) for (q in 0 until n) {
                if (p == q) continue
                assertEquals(1, board.lines.count { it == Line.between(p, q) })
            }
        }
    }

    /** The Appendix's `tri`: for edge (a, b), for c not in (a, b), the pair (idx(a,c), idx(b,c)). */
    @Test
    fun closingPairsMatchTheAppendix() {
        for (n in Board.POINT_COUNTS) {
            val board = Board.of(n)
            val edges = board.lines
            for ((i, edge) in edges.withIndex()) {
                val expected = (0 until n).filter { it != edge.a && it != edge.b }
                    .map { c -> edges.indexOf(Line.between(edge.a, c)) to edges.indexOf(Line.between(edge.b, c)) }
                val actual = board.closingPairs(i).map { (x, y) -> board.index(x) to board.index(y) }
                assertEquals(expected, actual, "line $edge, n=$n")
            }
        }
    }

    @Test
    fun everyTriangleHasThreePointsAsCorners() {
        for (n in Board.POINT_COUNTS) {
            val board = Board.of(n)
            var triangles = 0
            for (a in 0 until n) for (b in a + 1 until n) for (c in b + 1 until n) {
                triangles++
                val triangle = Triangle(a, b, c)
                assertEquals(triangle, board.triangleIn(board.maskOf(triangle.lines)))
                for (line in triangle.lines) {
                    val others = board.maskOf(triangle.lines - line)
                    assertTrue(board.closes(board.index(line), others))
                    assertEquals(triangle, board.triangleClosedBy(board.index(line), others))
                }
            }
            assertEquals(n * (n - 1) * (n - 2) / 6, triangles)
        }
    }

    /** Lines that cross on screen make no corners: a set of lines sharing no point holds no triangle. */
    @Test
    fun crossingLinesMakeNoTriangle() {
        val board = Board.of(6)
        val crossing = listOf(Line(0, 3), Line(1, 4), Line(2, 5)) // the three long diagonals meet in the middle
        assertEquals(null, board.triangleIn(board.maskOf(crossing)))
        // 0-2 and 1-3 cross at a spot X, so on screen 0-2, 1-3 and 0-3 enclose the shape 0-X-3. X is
        // not a point, so it is no triangle.
        assertEquals(null, board.triangleIn(board.maskOf(listOf(Line(0, 2), Line(1, 3), Line(0, 3)))))
    }

    @Test
    fun pointsSitOnARegularPolygonClockwiseFromTheTop() {
        for (n in Board.POINT_COUNTS) {
            val board = Board.of(n)
            val top = board.position(0)
            assertEquals(0.0, top.x, 1e-9)
            assertEquals(-1.0, top.y, 1e-9) // y grows down, so the top is at y = -1
            assertTrue(board.position(1).x > 0, "point 1 is to the right of the top, clockwise on screen")
            for (p in 0 until n) {
                val pos = board.position(p)
                assertEquals(1.0, hypot(pos.x, pos.y), 1e-9)
                // The angle clockwise from the top, as seen on screen.
                val angle = (atan2(pos.x, -pos.y) + 2 * PI) % (2 * PI)
                assertTrue(abs(angle - 2 * PI * p / n) < 1e-9, "point $p, n=$n")
            }
            assertFailsWith<IllegalArgumentException> { board.position(n) }
        }
    }

    @Test
    fun linesAreWrittenAndReadAsTwoPoints() {
        assertEquals(Line(1, 2), Line.between(2, 1))
        assertEquals(Line(1, 2), Line.parse("2-1"))
        assertEquals("1-2", Line(1, 2).toString())
        assertFailsWith<IllegalArgumentException> { Line(2, 1) }
        assertFailsWith<IllegalArgumentException> { Line(1, 1) }
        assertFailsWith<IllegalArgumentException> { Line.parse("1-1") }
        assertFailsWith<IllegalArgumentException> { Line.parse("12") }
        assertFailsWith<IllegalArgumentException> { Board.of(6).index(Line(0, 6)) }
    }
}
