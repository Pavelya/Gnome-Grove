package sixthstone.cli

import kotlin.system.exitProcess

private const val USAGE = """Sixth Stone - terminal tools

  version         print the version
  solve <points>  solve the empty board of 4, 5 or 6 points: who wins, positions searched, time
  table           measure the 6-point table: file size, load time, lookup time"""

/** The version from build.gradle.kts, or "dev" when the generated resource is missing. */
fun version(): String =
    object {}.javaClass.getResource("/sixthstone/cli/version.txt")?.readText()?.trim() ?: "dev"

fun main(args: Array<String>) {
    val points = args.getOrNull(1)?.toIntOrNull()
    when {
        args.isEmpty() || args[0] == "version" || args[0] == "--version" -> println("Sixth Stone ${version()}")
        args[0] == "solve" && args.size == 2 && points in SOLVABLE_POINTS -> println(solve(points!!))
        args[0] == "table" && args.size == 1 -> println(measureTable())
        else -> {
            System.err.println(USAGE)
            exitProcess(1)
        }
    }
}
