package sixthstone.cli

import sixthstone.engine.Board
import sixthstone.engine.Charm
import sixthstone.engine.ComputerSettings
import sixthstone.engine.LevelBench
import sixthstone.engine.LevelSetup
import sixthstone.engine.Line

/** Everything `cli bench level` takes: the level, and how many games each stand-in plays with which seed. */
data class BenchLevelOptions(val level: LevelSetup, val games: Int = 1000, val seed: Long = 1) {
    init {
        require(games > 0) { "--games takes a whole number above 0, not $games" }
    }

    companion object {
        private val FLAGS = setOf("--hold-out", "--draw-passes")
        private val VALUED = setOf(
            "--points", "--first", "--you", "--computer", "--pebbles", "--fog", "--k", "--early-k",
            "--your-charms", "--computer-charms", "--games", "--seed",
        )

        /**
         * Reads `--points 6 --first you --you 0-1 --computer 2-3,0-4 --pebbles 1-2 --fog 2-3
         * --k 0.5 --early-k 0.25 --hold-out --your-charms snip --computer-charms magpie
         * --draw-passes --games 1000 --seed 1`, any of them, in any order. Lines and charms are
         * lists split by commas.
         */
        fun parse(args: List<String>): BenchLevelOptions {
            val valued = args.filter { it !in FLAGS }
            require(valued.size % 2 == 0) { "Every option but ${FLAGS.joinToString(" and ")} takes a value: ${args.joinToString(" ")}" }
            val pairs = valued.chunked(2)
            pairs.groupBy { it[0] }.filterValues { it.size > 1 }.keys.firstOrNull()?.let { throw IllegalArgumentException("$it is given twice") }
            val given = pairs.associate { (key, value) -> key to value }
            given.keys.firstOrNull { it !in VALUED }?.let { throw IllegalArgumentException("Unknown option $it") }
            val points = given["--points"]?.let { it.toIntOrNull() ?: throw IllegalArgumentException("--points takes 4 to 7, not '$it'") } ?: 6
            require(points in Board.POINT_COUNTS) { "A board has 4 to 7 points, not $points" }
            val board = Board.of(points)
            fun lines(key: String): List<Line> = given[key]?.split(',')?.map { text ->
                Line.parse(text).also { require(board.contains(it)) { "$key: line $it is not on a board of $points points" } }
            }.orEmpty()
            fun charms(key: String): List<Charm> = given[key]?.split(',')?.map(Charm::parse).orEmpty()
            fun number(key: String): Double? = given[key]?.let {
                it.toDoubleOrNull() ?: throw IllegalArgumentException("$key takes a number, not '$it'")
            }
            fun whole(key: String): Long? = given[key]?.let {
                it.toLongOrNull() ?: throw IllegalArgumentException("$key takes a whole number, not '$it'")
            }
            val k = number("--k") ?: 0.5
            val level = LevelSetup(
                points = points,
                playerFirst = when (given["--first"] ?: "you") {
                    "you" -> true
                    "computer" -> false
                    else -> throw IllegalArgumentException("--first takes 'you' or 'computer', not '${given["--first"]}'")
                },
                playerLines = lines("--you"),
                computerLines = lines("--computer"),
                pebbles = lines("--pebbles"),
                fogged = lines("--fog"),
                computer = ComputerSettings(k, number("--early-k") ?: k, "--hold-out" in args),
                playerCharms = charms("--your-charms"),
                computerCharms = charms("--computer-charms"),
                drawCountsAsPass = "--draw-passes" in args,
            )
            return BenchLevelOptions(level, (whole("--games") ?: 1000).toInt(), whole("--seed") ?: 1)
        }
    }
}

/** `cli bench level`: the proof, then each stand-in's games against the computer. */
fun benchLevel(options: BenchLevelOptions): String {
    val level = options.level
    val bench = LevelBench(level)
    val start = System.nanoTime()
    val proof = bench.prove()
    val proofSeconds = (System.nanoTime() - start) / 1e9
    val results = bench.runAll(options.games, options.seed)
    val seconds = (System.nanoTime() - start) / 1e9 - proofSeconds
    fun lines(lines: List<Line>) = if (lines.isEmpty()) "none" else lines.joinToString(" ")
    fun charms(charms: List<Charm>) = if (charms.isEmpty()) "none" else charms.joinToString(" ") { it.text }
    fun percent(share: Double) = "%.0f%%".format(share * 100)
    val k = level.computer
    return buildString {
        appendLine("Level bench: ${level.points} points, ${if (level.playerFirst) "you draw" else "the computer draws"} first.")
        appendLine("Your lines: ${lines(level.playerLines)}. Computer's: ${lines(level.computerLines)}. Pebbles: ${lines(level.pebbles)}. Fogged: ${lines(level.fogged)}.")
        appendLine("Your charms: ${charms(level.playerCharms)}. Computer's: ${charms(level.computerCharms)}.")
        appendLine(
            "Computer: best-move share ${percent(k.bestMoveShare)}" +
                (if (k.earlyBestMoveShare != k.bestMoveShare) ", ${percent(k.earlyBestMoveShare)} in the first third" else "") +
                (if (k.holdsOut) ", holds out when losing" else "") +
                ". A draw ${if (level.drawCountsAsPass) "passes" else "doesn't pass"}.",
        )
        appendLine()
        appendLine("Proof, fog lifted, the computer at full strength: the level ${proof}.")
        appendLine()
        appendLine("${"%,d".format(options.games)} games per stand-in, seed ${options.seed}:")
        appendLine()
        appendLine("| Stand-in          | Passes | Wins   | Draws  | Losses |")
        appendLine("| ----------------- | ------ | ------ | ------ | ------ |")
        for (r in results) {
            fun share(count: Int) = "%5.1f%%".format(100.0 * count / r.games)
            val name = "${r.standIn.text} (k = ${percent(r.standIn.bestMoveShare)})"
            appendLine("| %-17s | %s | %s | %s | %s |".format(name, share(r.passes), share(r.wins), share(r.draws), share(r.losses)))
        }
        appendLine()
        append("Time: proof %.2f s, games %.1f s".format(proofSeconds, seconds))
    }
}
