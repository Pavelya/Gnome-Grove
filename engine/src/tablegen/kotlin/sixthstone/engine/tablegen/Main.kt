package sixthstone.engine.tablegen

import sixthstone.engine.SixPointTable
import java.io.File

/** Writes the 6-point table to the file named by the first argument. The engine's build runs it. */
fun main(args: Array<String>) {
    val file = File(args.single())
    file.parentFile.mkdirs()
    file.outputStream().use(SixPointTable::write)
}
