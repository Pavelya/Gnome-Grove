package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.Charm
import sixthstone.engine.Computer
import sixthstone.engine.ComputerMemory
import sixthstone.engine.ComputerSettings
import sixthstone.engine.FoldedSolver
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Line
import sixthstone.engine.Outcome
import sixthstone.engine.Player
import sixthstone.engine.Value
import kotlin.random.Random

/** World 6's boss: the top of the world's k range, holding out (decision 0005). */
const val WORLD_SIX_BOSS_K: Double = 0.7

/**
 * One position a Pebble charm makes in the middle of a 7-point game, and what the boss's next move
 * costs there. [linesDrawn] lines were on the board when the pebble landed. Times are in seconds.
 *
 * - [holdOut]: the move holding out needs, every line's value with lines to the end, from a new
 *   folded solver, as the boss would meet its first pebble. [holdOutPositions]: the positions that
 *   search valued.
 * - [later]: the longest of the boss's later moves holding out, over the games played on from the
 *   position, from the same solver.
 * - [winOrLoss]: the move of a new computer that doesn't hold out, as it plays 7 points with
 *   pebbles today (decision 0006). [winOrLossLater]: its longest later move.
 * - [bossLosing]: the boss, to move after the pebble, loses with perfect play.
 * - [winsHoldingOut], [winsNotHoldingOut]: for each k, how many of [games] games played on from
 *   the position the beginner won against the boss holding out, and not holding out.
 */
data class PebbleSample(
    val linesDrawn: Int,
    val holdOut: Double,
    val holdOutPositions: Int,
    val later: Double,
    val winOrLoss: Double,
    val winOrLossLater: Double,
    val bossLosing: Boolean,
    val games: Int,
    val winsHoldingOut: Map<Double, Int>,
    val winsNotHoldingOut: Map<Double, Int>,
)

/**
 * A 7-point position after the beginner (red) uses a Pebble on one of its turns: a game between
 * the careful beginner and World 6's boss, then a random turn of the beginner's that leaves at
 * least two free lines, and a pebble on a random free path there. The boss is to move.
 */
fun pebblePosition(seed: Long, memory: ComputerMemory): GameState {
    val random = Random(Computer.mix(seed, -2))
    val beginnerFirst = Random(seed).nextBoolean()
    val boss = Computer(ComputerSettings(WORLD_SIX_BOSS_K, holdsOut = true), seed, memory)
    var state = GameSettings(
        points = 7,
        first = if (beginnerFirst) BEGINNER else BEGINNER.opponent,
        charms = mapOf(BEGINNER to listOf(Charm.PEBBLE)),
    ).newGame()
    val turns = ArrayList<GameState>()
    while (!state.isOver) {
        if (state.toMove == BEGINNER) {
            if (state.freeLines().size >= 2) turns.add(state)
            state = state.apply(beginnerMove(state, random)).state
        } else {
            state = state.apply(boss.move(state)).state
        }
    }
    val before = turns.random(random)
    return before.apply(Action.Pebble(before.freeLines().random(random))).state
}

/**
 * Measures one position from [pebblePosition]: the boss's next move holding out and not, and
 * [games] games played on from it for each k in [ks], against the careful beginner.
 */
fun pebbleSample(seed: Long, memory: ComputerMemory, games: Int, ks: List<Double>): PebbleSample {
    val position = pebblePosition(seed, memory)
    val solver = FoldedSolver(Board.of(7))
    var values: Map<Line, Value> = emptyMap()
    val holdOut = timed { values = solver.lineValues(position) }
    val holdOutPositions = solver.valuePositions
    val bossLosing = values.filterKeys { !position.closesTriangle(position.toMove, it) }.values.none { it.outcome != Outcome.LOSS }
    var move: Action? = null
    val winOrLoss = timed { move = Computer(ComputerSettings(1.0), seed).move(position) }
    check(move != null)

    var later = 0.0
    var winOrLossLater = 0.0
    val winsHoldingOut = HashMap<Double, Int>()
    val winsNotHoldingOut = HashMap<Double, Int>()
    for (k in ks) {
        val settings = ComputerSettings(k)
        val plain = Computer(settings, seed)
        var holding = 0
        var notHolding = 0
        repeat(games) { game ->
            val gameSeed = Computer.mix(seed, game.toLong())
            // The same beginner, move for move as long as the boss's lines agree, against each boss.
            var state = position
            var random = Random(gameSeed)
            var bossRandom = Random(Computer.mix(gameSeed, 7))
            var first = true
            while (!state.isOver) {
                state = if (state.toMove == BEGINNER) {
                    state.apply(beginnerMove(state, random)).state
                } else {
                    var line: Line? = null
                    val t = timed { line = holdingOutLine(state, solver, settings, bossRandom) }
                    if (!first) later = maxOf(later, t)
                    first = false
                    state.apply(Action.Draw(line!!)).state
                }
            }
            if (state.winner == BEGINNER) holding++

            state = position
            random = Random(gameSeed)
            bossRandom = Random(Computer.mix(gameSeed, 7))
            first = true
            while (!state.isOver) {
                state = if (state.toMove == BEGINNER) {
                    state.apply(beginnerMove(state, random)).state
                } else {
                    var action: Action? = null
                    val t = timed { action = plain.move(state) }
                    if (!first) winOrLossLater = maxOf(winOrLossLater, t)
                    first = false
                    state.apply(action!!).state
                }
            }
            if (state.winner == BEGINNER) notHolding++
        }
        winsHoldingOut[k] = holding
        winsNotHoldingOut[k] = notHolding
    }
    return PebbleSample(
        position.history.count { it.action is Action.Draw },
        holdOut, holdOutPositions, later, winOrLoss, winOrLossLater, bossLosing, games, winsHoldingOut, winsNotHoldingOut,
    )
}

/**
 * The boss's line holding out with pebbles on 7 points, as `Computer.bestLines` would pick it if
 * it allowed this: a best line with probability k, a random safe line otherwise.
 */
private fun holdingOutLine(state: GameState, solver: FoldedSolver, settings: ComputerSettings, random: Random): Line {
    val safeLines = state.safeLines(state.toMove)
    if (random.nextDouble() >= settings.shareAt(state)) return safeLines.ifEmpty { state.freeLines() }.random(random)
    val values = solver.lineValues(state)
    val safe = values.filterKeys { it in safeLines }.ifEmpty { return values.keys.random(random) }
    val bestRank = safe.values.maxOf { rank(it.outcome) }
    val keeping = safe.filterValues { rank(it.outcome) == bestRank }
    if (bestRank != rank(Outcome.LOSS)) return keeping.keys.random(random)
    val longest = keeping.values.maxOf { it.linesToEnd }
    return keeping.filterValues { it.linesToEnd == longest }.keys.random(random)
}

private fun rank(outcome: Outcome): Int = when (outcome) {
    Outcome.WIN -> 2
    Outcome.DRAW -> 1
    Outcome.LOSS -> 0
}

/**
 * One early position, measured exactly: the boss to move with [boss] and [beginner]'s lines and
 * one pebble, [holdOut] seconds and [positions] positions to value every line holding out, from a
 * new solver.
 */
data class EarlyPebble(val boss: List<Line>, val beginner: List<Line>, val pebble: Line, val holdOut: Double, val positions: Int)

/**
 * Every position a Pebble can make with at most [maxLines] lines drawn (2 by default), once per
 * renumbering of the points, each timed as [PebbleSample.holdOut]. These are the slowest: the
 * fewer lines drawn, the more the search has left to value. The lines alternate from whoever
 * started, and the beginner pebbles on its turn, so the boss draws first when [maxLines] is odd.
 */
fun earlyPebbles(maxLines: Int = 2): List<EarlyPebble> {
    val board = Board.of(7)
    val n = board.lineCount
    val renumbered = permutations(7).map { p -> IntArray(n) { i -> board.line(i).let { board.index(Line.between(p[it.a], p[it.b])) } } }
    fun key(boss: Int, beginner: Int, pebble: Int): Long = renumbered.minOf { map ->
        fun m(mask: Int): Long {
            var out = 0L
            var rest = mask
            while (rest != 0) {
                val bit = rest and -rest
                rest = rest xor bit
                out = out or (1L shl map[bit.countTrailingZeroBits()])
            }
            return out
        }
        m(boss) or (m(beginner) shl 21) or (m(pebble) shl 42)
    }
    val found = LinkedHashMap<Long, Triple<Int, Int, Int>>()
    for (drawn in 0..maxLines) {
        val bossCount = (drawn + 1) / 2
        // Every way to share the drawn lines, then every free path for the pebble.
        fun choose(start: Int, left: Int, mask: Int, out: MutableList<Int>) {
            if (left == 0) { out.add(mask); return }
            for (i in start until n) choose(i + 1, left - 1, mask or (1 shl i), out)
        }
        val drawnSets = ArrayList<Int>().also { choose(0, drawn, 0, it) }
        for (lines in drawnSets) {
            val bossSets = ArrayList<Int>().also { choose(0, bossCount, 0, it) }.filter { it and lines.inv() == 0 }
            for (boss in bossSets) {
                val beginner = lines and boss.inv()
                if (board.triangleIn(boss) != null || board.triangleIn(beginner) != null) continue
                for (p in 0 until n) {
                    if (lines and (1 shl p) != 0) continue
                    found.getOrPut(key(boss, beginner, 1 shl p)) { Triple(boss, beginner, 1 shl p) }
                }
            }
        }
    }
    return found.values.map { (boss, beginner, pebble) ->
        val state = GameSettings(
            points = 7,
            first = BEGINNER.opponent,
            lines = mapOf(BEGINNER.opponent to board.linesIn(boss), BEGINNER to board.linesIn(beginner)),
            pebbles = board.linesIn(pebble),
        ).newGame()
        val solver = FoldedSolver(board)
        val t = timed { solver.lineValues(state) }
        EarlyPebble(board.linesIn(boss), board.linesIn(beginner), board.linesIn(pebble).single(), t, solver.valuePositions)
    }
}

private fun permutations(k: Int): List<IntArray> {
    if (k == 0) return listOf(IntArray(0))
    return permutations(k - 1).flatMap { p -> (0..p.size).map { at -> IntArray(k) { i -> when { i < at -> p[i]; i == at -> k - 1; else -> p[i - 1] } } } }
}

/**
 * `cli bench pebble`: G-14. How long World 6's boss takes to hold out once a Pebble charm puts a
 * pebble on the 7-point board mid-game, beside playing win or loss only; and how much holding out
 * is worth to the boss from there.
 */
fun benchPebble(
    samples: Int = 500,
    seed: Long = 1,
    games: Int = 20,
    ks: List<Double> = listOf(WORLD_SIX_BOSS_K, 1.0),
    earlyLines: Int = 2,
): String {
    val memory = ComputerMemory()
    // Warm up the JIT, so the first samples' times are not mostly warm-up.
    repeat(3) { pebbleSample(Computer.mix(seed, -100L - it), memory, 1, ks.take(1)) }
    val start = System.nanoTime()
    val all = (0 until samples).map { pebbleSample(Computer.mix(seed, it.toLong()), memory, games, ks) }
    val seconds = (System.nanoTime() - start) / 1e9

    fun ms(s: Double) = "%,.0f".format(s * 1000)
    fun pct(sorted: List<Double>, p: Double) = sorted[((sorted.size - 1) * p).toInt()]
    fun row(label: String, group: List<PebbleSample>): String {
        if (group.isEmpty()) return "| %-12s | %5d |".format(label, 0)
        val h = group.map { it.holdOut }.sorted()
        val w = group.map { it.winOrLoss }.sorted()
        val n = group.map { it.holdOutPositions.toDouble() }.sorted()
        return "| %-12s | %5d | %6s | %6s | %6s | %6s | %10s | %10s | %6s | %6s |".format(
            label, group.size, ms(pct(h, 0.5)), ms(pct(h, 0.9)), ms(pct(h, 0.99)), ms(h.last()),
            "%,.0f".format(pct(n, 0.5)), "%,.0f".format(n.last()), ms(pct(w, 0.5)), ms(w.last()),
        )
    }
    val stages = listOf(0..3, 4..7, 8..11, 12..21)
    val early = earlyPebbles(earlyLines)
    return buildString {
        appendLine("7 points: a Pebble charm mid-game against World 6's boss (k = $WORLD_SIX_BOSS_K, holding out).")
        appendLine("$samples positions, seed $seed: the careful beginner pebbles a random free path on a random turn.")
        appendLine("The boss's next move, from a new solver. Holding out: every line's value with lines to the end")
        appendLine("(folded). Win or loss only: a new computer that doesn't hold out. Times in ms.")
        appendLine()
        appendLine("| Lines drawn  | Count | Hold: median | 90% | 99% | longest | Positions: median | most | W/L: median | longest |")
        appendLine("| ------------ | ----- | ------ | ------ | ------ | ------ | ---------- | ---------- | ------ | ------ |")
        for (stage in stages) appendLine(row("${stage.first}-${stage.last}", all.filter { it.linesDrawn in stage }))
        appendLine(row("All", all))
        appendLine()
        appendLine("Later moves, from the same solver: holding out, the longest ${ms(all.maxOf { it.later })} ms;")
        appendLine("win or loss only, the longest ${ms(all.maxOf { it.winOrLossLater })} ms.")
        val over = listOf(0.4, 1.2, 2.0, 5.0).joinToString(", ") { limit ->
            "%.1f s: %.1f%%".format(limit, 100.0 * all.count { it.holdOut > limit } / all.size)
        }
        appendLine("Holding out takes longer than $over.")
        appendLine()
        appendLine("Every position a Pebble can make with 0 to $earlyLines lines drawn, once per renumbering: ${early.size}.")
        appendLine("The boss to move, holding out, from a new solver. The slowest first.")
        appendLine()
        appendLine("| Boss's lines | Beginner's lines | Pebble | Holding out, ms | Positions |")
        appendLine("| ------------ | ---------------- | ------ | --------------- | --------- |")
        for (e in early.sortedByDescending { it.holdOut }) {
            appendLine(
                "| %-12s | %-16s | %-6s | %15s | %9s |".format(
                    e.boss.joinToString(" ").ifEmpty { "-" }, e.beginner.joinToString(" ").ifEmpty { "-" }, e.pebble,
                    ms(e.holdOut), "%,d".format(e.positions),
                ),
            )
        }
        appendLine()
        val losing = all.filter { it.bossLosing }
        appendLine("The boss is losing after the pebble in ${losing.size} of $samples positions. From those, $games games")
        appendLine("each against the careful beginner: the beginner's wins.")
        appendLine()
        appendLine("| k    | Boss holds out | Boss plays win or loss only |")
        appendLine("| ---- | -------------- | --------------------------- |")
        for (k in ks) {
            val total = losing.sumOf { it.games }.coerceAtLeast(1)
            appendLine(
                "| %3.0f%% | %13.1f%% | %26.1f%% |".format(
                    k * 100, 100.0 * losing.sumOf { it.winsHoldingOut.getValue(k) } / total,
                    100.0 * losing.sumOf { it.winsNotHoldingOut.getValue(k) } / total,
                ),
            )
        }
        append("Time: %.0f s".format(seconds))
    }
}

private fun timed(block: () -> Unit): Double {
    val start = System.nanoTime()
    block()
    return (System.nanoTime() - start) / 1e9
}

private val BEGINNER: Player = Player.RED
