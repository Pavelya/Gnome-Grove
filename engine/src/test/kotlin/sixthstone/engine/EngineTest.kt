package sixthstone.engine

import kotlin.test.Test
import kotlin.test.assertEquals

class EngineTest {
    @Test
    fun boardsHaveFourToSevenPoints() {
        assertEquals(listOf(4, 5, 6, 7), Engine.POINT_COUNTS.toList())
    }
}
