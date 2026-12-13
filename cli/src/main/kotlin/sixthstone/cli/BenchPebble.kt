package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.Charm
import sixthstone.engine.Computer
import sixthstone.engine.ComputerMemory
import sixthstone.engine.ComputerSettings
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Line
import sixthstone.engine.Player
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** World 6's boss: the top of the world's k range, holding out (decision 0005). */
const val WORLD_SIX_BOSS_K: Double = 0.7

/** How long the boss may search to hold out for one move after a pebble (decision 0011). */
val PEBBLE_TIME_LIMIT: Duration = 1200.milliseconds

/** G-21's targets: every boss move after the pebble under this, on the JVM, in [PEBBLE_TARGET_SHARE] of games. */
val PEBBLE_MOVE_TARGET: Duration = 1300.milliseconds

/**
 * The share of games that must keep each target: every boss move under [PEBBLE_MOVE_TARGET], and
 * at most one move played win or loss only.
 */
const val PEBBLE_TARGET_SHARE: Double = 0.99

/** In every game, the boss plays win or loss only for at most this many moves. */
const val PEBBLE_MOST_WIN_OR_LOSS: Int = 2

/**
 * G-12's target with pebbles on 7 points, checked here after a pebble mid-game (G-22): every move
 * of a computer that doesn't hold out, which plays every move win or loss only, under this on the
 * JVM.
 */
val WIN_OR_LOSS_TARGET: Duration = 500.milliseconds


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
 * One game played on from a position after a pebble, the built boss against the careful beginner:
 * the boss's first move after the pebble ([first]) and the longest of its later moves ([later]),
 * in seconds; how many of its moves were best moves played win or loss only because the search
 * ran out of time ([winOrLossOnly]); and whether the beginner won ([beginnerWon]).
 */
data class PebbleGame(val first: Double, val later: Double, val winOrLossOnly: Int, val beginnerWon: Boolean)

/**
 * Plays on from [position], the boss to move just after a pebble, to the end: World 6's boss at
 * best-move share [k], holding out within [limit], against the careful beginner. The boss gets a
 * new memory, as when it meets its first pebble: what it searched before the pebble doesn't help
 * after it.
 */
fun playOnAfterPebble(position: GameState, k: Double, seed: Long, limit: Duration = PEBBLE_TIME_LIMIT): PebbleGame {
    val boss = Computer(ComputerSettings(k, holdsOut = true), seed, ComputerMemory(), limit)
    val (times, end) = playOn(position, boss, seed)
    return PebbleGame(times.first(), times.drop(1).maxOrNull() ?: 0.0, boss.winOrLossOnlyMoves, end.winner == BEGINNER)
}

/**
 * One game played on from a position after a pebble by a computer that doesn't hold out, so plays
 * every move win or loss only: its first move after the pebble ([first]) and the longest of its
 * later moves ([later]), in seconds.
 */
data class WinOrLossGame(val first: Double, val later: Double) {
    val longest: Double get() = maxOf(first, later)
}

/**
 * Plays on from [position], the computer to move just after a pebble, to the end: a computer that
 * doesn't hold out at k = 100%, so every one of its moves is a search, against the careful
 * beginner. It gets a new memory, as [playOnAfterPebble]'s boss does.
 */
fun playOnWinOrLossOnly(position: GameState, seed: Long): WinOrLossGame {
    val (times, _) = playOn(position, Computer(ComputerSettings(1.0), seed, ComputerMemory()), seed)
    return WinOrLossGame(times.first(), times.drop(1).maxOrNull() ?: 0.0)
}

// Plays on from [position] to the end, [computer] against the careful beginner: how long each of
// the computer's moves took, in seconds, and the last position.
private fun playOn(position: GameState, computer: Computer, seed: Long): Pair<List<Double>, GameState> {
    val random = Random(Computer.mix(seed, 7))
    val times = ArrayList<Double>()
    var state = position
    while (!state.isOver) {
        state = if (state.toMove == BEGINNER) {
            state.apply(beginnerMove(state, random)).state
        } else {
            var action: Action? = null
            times.add(timed { action = computer.move(state) })
            state.apply(action!!).state
        }
    }
    return times to state
}

/**
 * One position from [pebblePosition], a game played on from it by the boss at each k, and one by
 * a computer that doesn't hold out ([winOrLoss]).
 */
data class PebbleSample(val linesDrawn: Int, val games: Map<Double, PebbleGame>, val winOrLoss: WinOrLossGame)

/**
 * One early position: the boss to move with [boss] and [beginner]'s lines and one [pebble], a game
 * played on from it by the boss at k = 100% ([game]), and one by a computer that doesn't hold out
 * ([winOrLoss]).
 */
data class EarlyPebble(val boss: List<Line>, val beginner: List<Line>, val pebble: Line, val game: PebbleGame, val winOrLoss: WinOrLossGame)

/**
 * Every position a Pebble can make with at most [maxLines] lines drawn (2 by default), once per
 * renumbering of the points, each played on at k = 100% as [playOnAfterPebble] and as
 * [playOnWinOrLossOnly]. These are the
 * slowest: the fewer lines drawn, the more the search has left to value. The lines alternate from
 * whoever started, and the beginner pebbles on its turn, so the boss draws first when [maxLines]
 * is odd.
 */
fun earlyPebbles(maxLines: Int = 2, seed: Long = 1, limit: Duration = PEBBLE_TIME_LIMIT): List<EarlyPebble> {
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
        EarlyPebble(
            board.linesIn(boss), board.linesIn(beginner), board.linesIn(pebble).single(),
            playOnAfterPebble(state, 1.0, seed, limit), playOnWinOrLossOnly(state, seed),
        )
    }
}


private fun permutations(k: Int): List<IntArray> {
    if (k == 0) return listOf(IntArray(0))
    return permutations(k - 1).flatMap { p -> (0..p.size).map { at -> IntArray(k) { i -> when { i < at -> p[i]; i == at -> k - 1; else -> p[i - 1] } } } }
}

/**
 * `cli bench pebble`: G-21 and G-22. A check of the built computer after a Pebble charm on 7
 * points (decision 0011): World 6's boss, holding out within [limit], after the beginner pebbles a
 * random free path mid-game. For each of [samples] positions, one game played on at each k in
 * [ks]: how long the boss's moves take, and how many it plays win or loss only. Then one game from
 * each position by a computer that doesn't hold out: how long its moves take, every one a win or
 * loss only search.
 */
fun benchPebble(
    samples: Int = 500,
    seed: Long = 1,
    ks: List<Double> = listOf(WORLD_SIX_BOSS_K, 1.0),
    earlyLines: Int = 2,
    limit: Duration = PEBBLE_TIME_LIMIT,
): String {
    val memory = ComputerMemory()
    // Warm up the JIT, so the first samples' times are not mostly warm-up.
    repeat(3) {
        val position = pebblePosition(Computer.mix(seed, -100L - it), memory)
        playOnAfterPebble(position, 1.0, seed, limit)
        playOnWinOrLossOnly(position, seed)
    }
    val start = System.nanoTime()
    val all = (0 until samples).map { i ->
        val sampleSeed = Computer.mix(seed, i.toLong())
        val position = pebblePosition(sampleSeed, memory)
        PebbleSample(
            position.history.count { it.action is Action.Draw },
            ks.associateWith { playOnAfterPebble(position, it, sampleSeed, limit) },
            playOnWinOrLossOnly(position, sampleSeed),
        )
    }
    val early = earlyPebbles(earlyLines, seed, limit)
    val seconds = (System.nanoTime() - start) / 1e9

    fun ms(s: Double) = "%,.0f".format(s * 1000)
    fun pct(sorted: List<Double>, p: Double) = sorted[((sorted.size - 1) * p).toInt()]
    fun row(label: String, games: List<PebbleGame>): String {
        if (games.isEmpty()) return "| %-12s | %5d |".format(label, 0)
        val first = games.map { it.first }.sorted()
        val fellBack = (0..2).map { n -> games.count { if (n < 2) it.winOrLossOnly == n else it.winOrLossOnly >= 2 } }
        return "| %-12s | %5d | %6s | %6s | %7s | %7s | %5d | %5d | %5d |".format(
            label, games.size, ms(pct(first, 0.5)), ms(pct(first, 0.9)), ms(first.last()), ms(games.maxOf { it.later }),
            fellBack[0], fellBack[1], fellBack[2],
        )
    }
    val stages = listOf(0..3, 4..7, 8..11, 12..21)
    val games = all.flatMap { it.games.values } + early.map { it.game }
    val longest = games.maxOf { maxOf(it.first, it.later) }
    val target = PEBBLE_MOVE_TARGET.inWholeMilliseconds / 1000.0
    val inTime = games.count { maxOf(it.first, it.later) < target }.toDouble() / games.size
    val mostFallBacks = games.maxOf { it.winOrLossOnly }
    val atMostOne = games.count { it.winOrLossOnly <= 1 }.toDouble() / games.size
    val winOrLossGames = all.map { it.winOrLoss } + early.map { it.winOrLoss }
    val longestWinOrLoss = winOrLossGames.maxOf { it.longest }
    val winOrLossTarget = WIN_OR_LOSS_TARGET.inWholeMilliseconds / 1000.0
    fun winOrLossRow(label: String, games: List<WinOrLossGame>): String {
        if (games.isEmpty()) return "| %-12s | %5d |".format(label, 0)
        val first = games.map { it.first }.sorted()
        return "| %-12s | %5d | %6s | %6s | %7s | %7s |".format(
            label, games.size, ms(pct(first, 0.5)), ms(pct(first, 0.9)), ms(first.last()), ms(games.maxOf { it.later }),
        )
    }
    return buildString {
        appendLine("7 points: a Pebble charm mid-game against World 6's boss as built: holding out, searching at most")
        appendLine("${limit.inWholeMilliseconds} ms a move, win or loss only for a move when time runs out.")
        appendLine("$samples positions, seed $seed: the careful beginner pebbles a random free path on a random turn.")
        appendLine("From each, one game to the end at each k, the boss with a new memory. Times in ms.")
        for (k in ks) {
            appendLine()
            appendLine("k = %.0f%%:".format(k * 100))
            appendLine()
            appendLine("| Lines drawn  | Games | First: median | 90% | longest | Later: longest | Win or loss only: 0 | 1 | 2+ |")
            appendLine("| ------------ | ----- | ------ | ------ | ------- | ------- | ----- | ----- | ----- |")
            for (stage in stages) appendLine(row("${stage.first}-${stage.last}", all.filter { it.linesDrawn in stage }.map { it.games.getValue(k) }))
            appendLine(row("All", all.map { it.games.getValue(k) }))
            appendLine("The beginner won %.1f%% of these games.".format(100.0 * all.count { it.games.getValue(k).beginnerWon } / all.size.coerceAtLeast(1)))
        }
        appendLine()
        appendLine("Every position a Pebble can make with 0 to $earlyLines lines drawn, once per renumbering: ${early.size}.")
        appendLine("From each, one game at k = 100%. The slowest first move first.")
        appendLine()
        appendLine("| Boss's lines | Beginner's lines | Pebble | First move, ms | Later: longest | Win or loss only |")
        appendLine("| ------------ | ---------------- | ------ | -------------- | -------------- | ---------------- |")
        for (e in early.sortedByDescending { it.game.first }) {
            appendLine(
                "| %-12s | %-16s | %-6s | %14s | %14s | %16d |".format(
                    e.boss.joinToString(" ").ifEmpty { "-" }, e.beginner.joinToString(" ").ifEmpty { "-" }, e.pebble,
                    ms(e.game.first), ms(e.game.later), e.game.winOrLossOnly,
                ),
            )
        }
        appendLine()
        appendLine("A computer that doesn't hold out, at k = 100%, so every move is a win-or-loss-only search:")
        appendLine("one game from each position above, with a new memory.")
        appendLine()
        appendLine("| Lines drawn  | Games | First: median | 90% | longest | Later: longest |")
        appendLine("| ------------ | ----- | ------ | ------ | ------- | ------- |")
        for (stage in stages) appendLine(winOrLossRow("${stage.first}-${stage.last}", all.filter { it.linesDrawn in stage }.map { it.winOrLoss }))
        appendLine(winOrLossRow("All", all.map { it.winOrLoss }))
        appendLine(winOrLossRow("0-$earlyLines, every", early.map { it.winOrLoss }))
        appendLine()
        appendLine(
            "Games with every boss move under %,d ms: %.1f%% of %d (target: at least %.0f%%). The longest move: %s ms.".format(
                PEBBLE_MOVE_TARGET.inWholeMilliseconds, 100 * inTime, games.size, 100 * PEBBLE_TARGET_SHARE, ms(longest),
            ),
        )
        appendLine(
            "Games with at most one move played win or loss only: %.1f%% of %d (target: at least %.0f%%).".format(
                100 * atMostOne, games.size, 100 * PEBBLE_TARGET_SHARE,
            ),
        )
        appendLine("The most moves played win or loss only in one game: $mostFallBacks (target: at most $PEBBLE_MOST_WIN_OR_LOSS).")
        appendLine(
            "The longest move of the computer that doesn't hold out: %s ms (target: under %,d ms).".format(
                ms(longestWinOrLoss), WIN_OR_LOSS_TARGET.inWholeMilliseconds,
            ),
        )
        val met = inTime >= PEBBLE_TARGET_SHARE && atMostOne >= PEBBLE_TARGET_SHARE && mostFallBacks <= PEBBLE_MOST_WIN_OR_LOSS &&
            longestWinOrLoss < winOrLossTarget
        appendLine(if (met) "Every target met." else "A target was missed.")
        append("Time: %.0f s".format(seconds))
    }
}

private fun timed(block: () -> Unit): Double {
    val start = System.nanoTime()
    block()
    return (System.nanoTime() - start) / 1e9
}

private val BEGINNER: Player = Player.RED
