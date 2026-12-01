package sixstones.cli

import kotlin.system.exitProcess

private const val USAGE = """Six Stones - terminal tools

  version    print the version"""

/** The version from build.gradle.kts, or "dev" when the generated resource is missing. */
fun version(): String =
    object {}.javaClass.getResource("/sixstones/cli/version.txt")?.readText()?.trim() ?: "dev"

fun main(args: Array<String>) {
    when (args.firstOrNull()) {
        null, "version", "--version" -> println("Six Stones ${version()}")
        else -> {
            System.err.println(USAGE)
            exitProcess(1)
        }
    }
}
