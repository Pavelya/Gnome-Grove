package sixthstone.cli

import kotlin.system.exitProcess

private const val USAGE = """Sixth Stone - terminal tools

  version    print the version"""

/** The version from build.gradle.kts, or "dev" when the generated resource is missing. */
fun version(): String =
    object {}.javaClass.getResource("/sixthstone/cli/version.txt")?.readText()?.trim() ?: "dev"

fun main(args: Array<String>) {
    when (args.firstOrNull()) {
        null, "version", "--version" -> println("Sixth Stone ${version()}")
        else -> {
            System.err.println(USAGE)
            exitProcess(1)
        }
    }
}
