package sixthstone.engine

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SixPointTableTest {
    private val table = SixPointTable.load()
    private val board = Board.of(6)

    @Test
    fun theEmptyBoardIsALossForTheFirstPlayer() {
        assertEquals(Outcome.LOSS, table.value(GameSettings(points = 6).newGame()).outcome)
        assertEquals(Solver(board).value(0, 0), table.value(0, 0))
    }

    @Test
    fun theTableAgreesWithTheSolverOn10000ReachablePositions() {
        val solver = Solver(board)
        val random = Random(6)
        var checked = 0
        while (checked < 10_000) {
            val state = randomSafePosition(6, random)
            if (state.isOver) continue
            assertEquals(solver.value(state), table.value(state), "$state")
            checked++
        }
    }

    /** Positions no game reaches by turns, as a level's start lines or a charm can make them. */
    @Test
    fun theTableAgreesWithTheSolverOnUnevenPositions() {
        val solver = Solver(board)
        val random = Random(7)
        var checked = 0
        while (checked < 2_000) {
            var mine = 0
            var theirs = 0
            for (line in board.lines.shuffled(random).take(random.nextInt(12))) {
                val bit = 1 shl board.index(line)
                if (random.nextBoolean()) {
                    if (!board.closes(board.index(line), mine)) mine = mine or bit
                } else {
                    if (!board.closes(board.index(line), theirs)) theirs = theirs or bit
                }
            }
            assertEquals(solver.value(mine, theirs), table.value(mine, theirs))
            checked++
        }
    }

    /** Renumbering the points never changes a value. */
    @Test
    fun relabelledPositionsHaveTheSameValue() {
        val relabelling = Relabelling(board)
        val random = Random(8)
        repeat(500) {
            val state = randomSafePosition(6, random)
            if (state.isOver) return@repeat
            val mine = state.mask(state.toMove)
            val theirs = state.mask(state.toMove.opponent)
            val p = random.nextInt(720)
            assertEquals(table.value(mine, theirs), table.value(relabelling.map(p, mine), relabelling.map(p, theirs)))
        }
    }

    @Test
    fun theShippedTableIsTheOneTheBuilderWrites() {
        val written = ByteArrayOutputStream().also(SixPointTable::write).toByteArray()
        val shipped = SixPointTable::class.java.getResourceAsStream(SixPointTable.RESOURCE)!!.use { it.readBytes() }
        assertContentEquals(written, shipped)
        assertEquals(table.size, SixPointTable.read(ByteArrayInputStream(written)).size)
    }

    @Test
    fun otherBoardsAreRefused() {
        assertFailsWith<IllegalArgumentException> { table.value(GameSettings(points = 5).newGame()) }
        assertFailsWith<IllegalArgumentException> { table.value(GameSettings(points = 6, pebbles = lines("0-1")).newGame()) }
    }
}
