package sixthstone.cli

import kotlin.test.Test
import kotlin.test.assertEquals

class MainTest {
    @Test
    fun versionMatchesTheBuild() {
        assertEquals(System.getProperty("sixthstone.version"), version())
    }
}
