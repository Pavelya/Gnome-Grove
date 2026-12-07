package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.Charm
import sixthstone.engine.FoldedSolver
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Line
import sixthstone.engine.Player
import sixthstone.engine.Puzzle
import sixthstone.engine.PuzzleChecker
import java.io.File

/** The kinds of daily puzzle, by board and by what the side to move has besides lines. */
enum class PuzzleKind(val label: String) {
    SIX("6 points"),
    FIVE("5 points"),
    SEVEN("7 points"),
    PEBBLES("6 points, 1 or 2 pebbles"),
    CHARM("6 points, a charm in hand"),
}

/**
 * Every puzzle of one kind, one per shape ([PuzzleChecker.shape]), in the order the search met
 * them. [positions] is how many positions they stand for before folding, where the search counts
 * them (0 where it doesn't).
 */
data class PuzzleSupply(val kind: PuzzleKind, val puzzles: List<Puzzle>, val positions: Long, val seconds: Double)

/** The charms a charm puzzle can hand over: every one but Firefly, which changes nothing on the board. */
val PUZZLE_CHARMS: List<Charm> = listOf(Charm.SNIP, Charm.GNOME, Charm.MAGPIE, Charm.PEBBLE, Charm.SNOOZE, Charm.TWIN_SPIN)

/** How many puzzles the list holds: three years of days. */
const val PUZZLE_LIST_SIZE = 1_095

/** The seed of the list's shuffles and renumberings. Changing it changes the whole list. */
const val PUZZLE_SEED = 7L

/**
 * Every puzzle on a board of [points] points without pebbles or charms: every position both sides
 * reach without closing their own triangle, one per family of renumberings. On 6 points they are
 * 167, standing for 114,840 positions.
 */
fun plainPuzzles(points: Int, checker: PuzzleChecker = PuzzleChecker()): PuzzleSupply = timed(kindOf(points)) {
    var positions = 0L
    val found = ArrayList<Puzzle>()
    for (position in FoldedSolver(Board.of(points)).reachablePositions()) {
        val state = position(points, position.mine, position.theirs)
        val answer = checker.answer(state) ?: continue
        found.add(puzzleOf(state, answer))
        positions += position.count
    }
    found to positions
}

/**
 * Puzzles on 6 points with 1 or 2 pebbles: every reachable position without pebbles, with pebbles
 * put on 1 or 2 of its free lines. Without its pebbles the position need not be a puzzle.
 */
fun pebblePuzzles(checker: PuzzleChecker = PuzzleChecker()): PuzzleSupply = timed(PuzzleKind.PEBBLES) {
    val board = Board.of(6)
    val seen = HashSet<String>()
    val found = ArrayList<Puzzle>()
    for (position in FoldedSolver(board).reachablePositions()) {
        if (!enoughLines(position.mine, position.theirs)) continue
        val free = board.linesIn(board.allLines and (position.mine or position.theirs).inv())
        for (pebbles in subsets(free, MAX_PEBBLES)) {
            if (pebbles.size == free.size) continue
            val state = position(6, position.mine, position.theirs, pebbles)
            if (!seen.add(checker.shape(state))) continue
            val answer = checker.answer(state) ?: continue
            found.add(puzzleOf(state, answer))
        }
    }
    found to 0L
}

/**
 * Puzzles on 6 points where the side to move holds one charm and wins within 2 turns only by
 * using it: every reachable position, with each of [PUZZLE_CHARMS] in hand.
 */
fun charmPuzzles(checker: PuzzleChecker = PuzzleChecker()): PuzzleSupply = timed(PuzzleKind.CHARM) {
    val found = ArrayList<Puzzle>()
    for (position in FoldedSolver(Board.of(6)).reachablePositions()) {
        if (!enoughLines(position.mine, position.theirs)) continue
        for (charm in PUZZLE_CHARMS) {
            val state = position(6, position.mine, position.theirs, charm = charm)
            val answer = checker.answer(state) ?: continue
            found.add(puzzleOf(state, answer))
        }
    }
    found to 0L
}

/** Every kind's puzzles, in [PuzzleKind] order. */
fun puzzleSupplies(checker: PuzzleChecker = PuzzleChecker()): List<PuzzleSupply> = PuzzleKind.entries.map { kind ->
    when (kind) {
        PuzzleKind.SIX -> plainPuzzles(6, checker)
        PuzzleKind.FIVE -> plainPuzzles(5, checker)
        PuzzleKind.SEVEN -> plainPuzzles(7, checker)
        PuzzleKind.PEBBLES -> pebblePuzzles(checker)
        PuzzleKind.CHARM -> charmPuzzles(checker)
    }
}

/**
 * The daily puzzle list, [size] long. It takes every puzzle of the scarce kinds (6 and 5 points,
 * a charm in hand) and fills the rest half from 7 points and half from pebbles, each kind's
 * puzzles in a shuffled order. Each puzzle is then renumbered at random, so the list doesn't show
 * every position in the solver's own numbering. Each kind is spread evenly through the list.
 * The same supplies, [size] and [seed] give the same list.
 */
fun puzzleList(supplies: List<PuzzleSupply>, size: Int = PUZZLE_LIST_SIZE, seed: Long = PUZZLE_SEED): List<Puzzle> {
    val random = SplitMix64(seed)
    val byKind = supplies.associateBy { it.kind }
    val scarce = listOf(PuzzleKind.SIX, PuzzleKind.FIVE, PuzzleKind.CHARM)
    val rest = size - scarce.sumOf { byKind.getValue(it).puzzles.size }
    require(rest >= 0) { "A list of $size is shorter than the scarce kinds alone" }
    val wanted = mapOf(PuzzleKind.SEVEN to rest - rest / 2, PuzzleKind.PEBBLES to rest / 2)
    val chosen = PuzzleKind.entries.map { kind ->
        val all = byKind.getValue(kind).puzzles
        val count = wanted[kind] ?: all.size
        require(count <= all.size) { "Only ${all.size} puzzles of kind ${kind.label}, not $count" }
        random.shuffled(all).take(count).map { renumber(it, random.permutation(it.points)) }
    }
    // Item j of a kind of n items sits at (j + 1/2) / n of the way through the list.
    return chosen.withIndex()
        .flatMap { (kind, puzzles) -> puzzles.mapIndexed { j, puzzle -> Triple((j + 0.5) / puzzles.size, kind, puzzle) } }
        .sortedWith(compareBy({ it.first }, { it.second }))
        .map { it.third }
}

/** The text of the list file: a short header, then one puzzle per line. */
fun puzzleListText(puzzles: List<Puzzle>): String = buildString {
    appendLine("# Sixth Stone daily puzzles: one \"win in 2\" puzzle per line, in a fixed order.")
    appendLine("# Made by `cli puzzles --write`. The format is in docs/engine.md, \"The daily puzzles\".")
    appendLine("# Never change or reorder a line once it has been released.")
    for (puzzle in puzzles) appendLine(puzzle.toText())
}

/** [puzzle] with its points renumbered: point i becomes point [perm][i]. */
fun renumber(puzzle: Puzzle, perm: IntArray): Puzzle {
    fun line(l: Line) = Line.between(perm[l.a], perm[l.b])
    fun lines(list: List<Line>) = list.map(::line).sortedWith(compareBy({ it.a }, { it.b }))
    val answer = when (val a = puzzle.answer) {
        is Action.Draw -> Action.Draw(line(a.line))
        is Action.Snip -> Action.Snip(line(a.line))
        is Action.Gnome -> Action.Gnome(line(a.from), line(a.to))
        is Action.Magpie -> Action.Magpie(line(a.line))
        is Action.Pebble -> Action.Pebble(line(a.line))
        Action.Firefly, Action.Snooze, Action.TwinSpin -> a
    }
    return puzzle.copy(lines = puzzle.lines.mapValues { lines(it.value) }, pebbles = lines(puzzle.pebbles), answer = answer)
}

/** `cli puzzles [--write <file>]`: how many puzzles of each kind there are, and the list; with --write, the list file. */
fun puzzles(write: File? = null): String {
    val start = System.nanoTime()
    val supplies = puzzleSupplies()
    val list = puzzleList(supplies)
    write?.writeText(puzzleListText(list))
    val seconds = (System.nanoTime() - start) / 1e9
    val six = supplies.first { it.kind == PuzzleKind.SIX }
    return buildString {
        appendLine("Daily puzzles, \"win in 2\" (docs/start-here.md, \"The daily puzzle\"), one per shape:")
        appendLine("positions that differ only in how the points are numbered count once.")
        appendLine()
        appendLine("| Kind                      | Puzzles | Positions before folding | In the list | Search |")
        appendLine("| ------------------------- | ------- | ------------------------ | ----------- | ------ |")
        for (supply in supplies) {
            val positions = if (supply.positions > 0) "%,d".format(supply.positions) else "-"
            val inList = list.count { kindOf(it) == supply.kind }
            appendLine("| %-25s | %,7d | %24s | %,11d | %5.1fs |".format(supply.kind.label, supply.puzzles.size, positions, inList, supply.seconds))
        }
        appendLine()
        val charms = PUZZLE_CHARMS.joinToString(", ") { charm -> "${charm.text} ${supplies.last().puzzles.count { it.charm == charm }}" }
        appendLine("Charm puzzles by charm: $charms.")
        appendLine("6 points: %,d puzzles from %,d positions (start-here: 167 from 114,840).".format(six.puzzles.size, six.positions))
        appendLine("The list: %,d puzzles%s. %.1f s.".format(list.size, if (write != null) ", written to $write" else "", seconds))
    }.trimEnd()
}

/** The kind of a puzzle in the list. */
fun kindOf(puzzle: Puzzle): PuzzleKind = when {
    puzzle.charm != null -> PuzzleKind.CHARM
    puzzle.pebbles.isNotEmpty() -> PuzzleKind.PEBBLES
    else -> kindOf(puzzle.points)
}

private const val MAX_PEBBLES = 2

private fun kindOf(points: Int): PuzzleKind = when (points) {
    5 -> PuzzleKind.FIVE
    6 -> PuzzleKind.SIX
    7 -> PuzzleKind.SEVEN
    else -> throw IllegalArgumentException("Daily puzzles are on 5 to 7 points, not $points")
}

private fun enoughLines(mine: Int, theirs: Int) =
    mine.countOneBits() >= PuzzleChecker.MIN_LINES && theirs.countOneBits() >= PuzzleChecker.MIN_LINES

/**
 * The position where the side to move owns [mine] and the other side [theirs]. Red drew first, so
 * the side to move is red when both have drawn as many lines, and blue otherwise.
 */
private fun position(points: Int, mine: Int, theirs: Int, pebbles: List<Line> = emptyList(), charm: Charm? = null): GameState {
    val board = Board.of(points)
    val mover = if (mine.countOneBits() == theirs.countOneBits()) Player.RED else Player.BLUE
    return GameSettings(
        points, mover,
        lines = mapOf(mover to board.linesIn(mine), mover.opponent to board.linesIn(theirs)),
        pebbles = pebbles,
        charms = if (charm == null) emptyMap() else mapOf(mover to listOf(charm)),
    ).newGame()
}

private fun puzzleOf(state: GameState, answer: Action): Puzzle = Puzzle(
    points = state.points,
    toMove = state.toMove,
    lines = Player.entries.associateWith { state.linesOf(it) }.filterValues { it.isNotEmpty() },
    pebbles = state.board.linesIn(state.pebbles),
    charm = state.charmsInHand(state.toMove).singleOrNull(),
    answer = answer,
)

// Every subset of [items] with 1 to [max] items.
private fun <T> subsets(items: List<T>, max: Int): List<List<T>> {
    val out = ArrayList<List<T>>()
    fun extend(from: Int, chosen: List<T>) {
        if (chosen.isNotEmpty()) out.add(chosen)
        if (chosen.size == max) return
        for (i in from until items.size) extend(i + 1, chosen + items[i])
    }
    extend(0, emptyList())
    return out
}

private inline fun timed(kind: PuzzleKind, search: () -> Pair<List<Puzzle>, Long>): PuzzleSupply {
    val start = System.nanoTime()
    val (puzzles, positions) = search()
    return PuzzleSupply(kind, puzzles, positions, (System.nanoTime() - start) / 1e9)
}

/**
 * SplitMix64, a small random generator written out here so the list never depends on a library's
 * generator, which could change with an update.
 */
class SplitMix64(private var state: Long) {
    fun next(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /** A number from 0 until [n]. */
    fun below(n: Int): Int = ((next() ushr 1) % n).toInt()

    /** [items] in a random order (Fisher-Yates). */
    fun <T> shuffled(items: List<T>): List<T> {
        val out = items.toMutableList()
        for (i in out.size - 1 downTo 1) {
            val j = below(i + 1)
            val t = out[i]
            out[i] = out[j]
            out[j] = t
        }
        return out
    }

    /** A random order of the points 0 until [n]. */
    fun permutation(n: Int): IntArray = shuffled((0 until n).toList()).toIntArray()
}
