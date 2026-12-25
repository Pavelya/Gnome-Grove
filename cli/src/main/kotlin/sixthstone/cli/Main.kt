package sixthstone.cli

import sixthstone.engine.Board
import sixthstone.engine.Line
import java.io.File
import kotlin.system.exitProcess

private const val USAGE = """Sixth Stone - terminal tools

  version         print the version
  help            print this list
  play [options]  play a game against the computer:
                    --points 4..7            board size (default 6)
                    --first you|computer     who draws first (default you)
                    --k 0..1                 the computer's best-move share (default 0.5)
                    --early-k 0..1           its share in the first third of the game (default: --k)
                    --seed N                 the same seed and the same lines replay the same game
                    --hold-out               losing, the computer puts the loss off as long as it can,
                                             as bosses do (decision 0005)
  solve <points> [--pebbles 0-1,0-2]
                  solve the empty board of 4 to 7 points, with pebbles if given: who wins,
                  positions searched, time
  table 6         searching 6 points during play: move times, with and without pebbles
                  (decision 0007)
  table 7         what a 7-point table would cost, beside searching during play (decision 0006)
  bench dial [--hold-out]
                  the careful beginner against the computer at each k, beside the table in
                  docs/start-here.md; --hold-out measures a computer that holds out when losing
  bench level [options]
                  prove whether a level can be won, then play it with the weak, average and
                  strong stand-ins (k = 0, 0.5, 0.9) against the computer: each one's pass share
                    --points 4..7            board size (default 6)
                    --first you|computer     who draws first (default you)
                    --you 0-1,0-2            your lines at the start
                    --computer 1-2           the computer's lines at the start
                    --pebbles 3-4            pebbles at the start
                    --fog 1-2                computer lines whose owner you can't see
                    --k, --early-k, --hold-out  the computer, as for play
                    --your-charms snip,gnome the charms you hold
                    --computer-charms magpie the charms the computer holds
                    --draw-passes            a draw passes the level
                    --games N                games per stand-in (default 1000)
                    --seed N                 the same seed plays the same games (default 1)
  bench seven     the careful beginner against a perfect computer on 7 points, with and without
                  holding out, and how long its moves take with pebbles
  bench pebble [--samples N]
                  a Pebble charm mid-game against World 6's boss on 7 points, as built: how long
                  its moves take, holding out within 1.2 s, and how many it plays win or loss
                  only; and how long a computer that doesn't hold out takes, every move win or
                  loss only (500 positions by default, about 7 minutes)
  charms [7]      every charm but Firefly used in lost 6-point positions, beside the table in
                  docs/start-here.md, and as a free extra action in won ones; with 7, on 7 points
  tricks [7]      each boss's announced trick against every hand the player can bring, in won
                  6-point positions: how often the player has no answer; and a bound on a whole
                  round (about 20 s). With 7: the Sleepy Owl and the Twin Squirrels on 7 points
                  (about 40 s)
  rounds          prove each launch boss round (Worlds 1, 3, 4) from the empty 6-point board,
                  the trick announced a turn ahead as often as the boss's script allows: the
                  player's result with each hand they can bring, moving first and second
  puzzles [--write <file>]
                  search every daily "win in 2" puzzle on 5, 6 and 7 points, with pebbles and with
                  a charm in hand, and make the daily list from them; --write writes the list to
                  a file (the engine's is engine/src/main/resources/sixthstone/engine/puzzles.txt)
  audio [<folder>]
                  check the master audio folder (default ~/school25-sources/sixthstone/audio)
                  against docs/design/sound.md: every launch track and source sound named, long
                  enough, not silent and logged, and the Suno terms PDFs; says what is missing"""

/** The version from build.gradle.kts, or "dev" when the generated resource is missing. */
fun version(): String =
    object {}.javaClass.getResource("/sixthstone/cli/version.txt")?.readText()?.trim() ?: "dev"

fun main(args: Array<String>) {
    val points = args.getOrNull(1)?.toIntOrNull()
    when {
        args.isEmpty() || args[0] == "version" || args[0] == "--version" -> println("Sixth Stone ${version()}")
        args[0] == "help" || args[0] == "--help" -> println(USAGE)
        args[0] == "play" -> {
            val options = try {
                PlayOptions.parse(args.drop(1), defaultSeed = System.nanoTime() % 1_000_000)
            } catch (e: IllegalArgumentException) {
                System.err.println(e.message)
                System.err.println()
                System.err.println(USAGE)
                exitProcess(1)
            }
            val color = System.console() != null && System.getenv("NO_COLOR") == null && System.getenv("TERM") != "dumb"
            play(options, System.`in`.bufferedReader(), System.out, color)
        }
        args[0] == "solve" && args.size == 2 && points in SOLVABLE_POINTS -> println(solve(points!!))
        args[0] == "solve" && args.size == 4 && points in SOLVABLE_POINTS && args[2] == "--pebbles" -> {
            val pebbles = try {
                args[3].split(',').map(Line::parse).also { lines -> lines.forEach { require(Board.of(points!!).contains(it)) { "Line $it is not on the board" } } }
            } catch (e: IllegalArgumentException) {
                System.err.println(e.message)
                exitProcess(1)
            }
            println(solve(points!!, pebbles))
        }
        args[0] == "table" && args.size == 2 && args[1] == "6" -> println(measureSixPoints())
        args[0] == "table" && args.size == 2 && args[1] == "7" -> println(measureSevenPoints())
        args[0] == "bench" && args.size == 2 && args[1] == "dial" -> println(benchDial())
        args[0] == "bench" && args.size == 3 && args[1] == "dial" && args[2] == "--hold-out" -> println(benchDial(holdsOut = true))
        args[0] == "bench" && args.size == 2 && args[1] == "seven" -> println(benchSeven())
        args[0] == "bench" && args.size == 2 && args[1] == "pebble" -> println(benchPebble())
        args[0] == "bench" && args.size == 4 && args[1] == "pebble" && args[2] == "--samples" && args[3].toIntOrNull()?.takeIf { it > 0 } != null ->
            println(benchPebble(samples = args[3].toInt()))
        args[0] == "bench" && args.size >= 2 && args[1] == "level" -> {
            val options = try {
                BenchLevelOptions.parse(args.drop(2))
            } catch (e: IllegalArgumentException) {
                System.err.println(e.message)
                exitProcess(1)
            }
            println(benchLevel(options))
        }
        args[0] == "charms" && args.size == 1 -> println(benchCharms())
        args[0] == "charms" && args.size == 2 && args[1] == "7" -> println(benchCharms(7))
        args[0] == "tricks" && args.size == 1 -> println(benchTricks())
        args[0] == "tricks" && args.size == 2 && args[1] == "7" -> println(benchTricks(7))
        args[0] == "rounds" && args.size == 1 -> println(benchRounds())
        args[0] == "puzzles" && args.size == 1 -> println(puzzles())
        args[0] == "puzzles" && args.size == 3 && args[1] == "--write" -> println(puzzles(File(args[2])))
        args[0] == "audio" && args.size <= 2 -> {
            val check = checkAudio(args.getOrNull(1)?.let(::File) ?: defaultAudioFolder())
            println(check.report)
            if (!check.complete) exitProcess(1)
        }
        else -> {
            System.err.println(USAGE)
            exitProcess(1)
        }
    }
}
