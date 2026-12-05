package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.Charm
import sixthstone.engine.CharmSolver
import sixthstone.engine.FoldedSolver
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Outcome
import sixthstone.engine.Player
import kotlin.math.abs

/** The charms start-here's "Charms" table measured, and the share of lost positions each turned into wins, in percent. */
val CHARM_TABLE: Map<Charm, Int> = mapOf(
    Charm.SNIP to 99,
    Charm.GNOME to 98,
    Charm.MAGPIE to 92,
    Charm.PEBBLE to 78,
    Charm.SNOOZE to 39,
    Charm.TWIN_SPIN to 59,
)

/** How many lost positions start-here's "Charms" table was measured on. */
const val CHARM_LOST_POSITIONS: Long = 508_251

/** How far a measured share may be from the table, in percentage points. */
const val CHARM_TOLERANCE: Double = 1.0

/** One charm's row: the positions it turned into wins, of [lost]. */
data class CharmRow(val charm: Charm, val target: Int?, val wins: Long, val lost: Long) {
    val share: Double get() = 100.0 * wins / lost
    val withinTolerance: Boolean get() = target != null && abs(share - target) <= CHARM_TOLERANCE
}

/**
 * The measurement behind the table in "Charms", docs/start-here.md, as its appendix describes:
 * every position both sides reach on [points] points without closing their own triangle, where
 * each side has at least 2 lines and the side to move loses with perfect play. For each charm,
 * the side to move holds it and tries every legal use instead of drawing a line; a position
 * counts if one use leaves the opponent lost. Positions are counted before folding.
 */
fun measureCharms(points: Int = 6, charms: List<Charm> = CHARM_TABLE.keys.toList()): List<CharmRow> {
    val board = Board.of(points)
    val plain = FoldedSolver(board)
    val solver = CharmSolver(board, plain)
    var lost = 0L
    val wins = LongArray(charms.size)
    for (position in plain.reachablePositions()) {
        if (position.mine.countOneBits() < 2 || position.theirs.countOneBits() < 2) continue
        if (plain.value(position.mine, position.theirs).outcome != Outcome.LOSS) continue
        lost += position.count
        val lines = mapOf(Player.RED to board.linesIn(position.mine), Player.BLUE to board.linesIn(position.theirs))
        for ((i, charm) in charms.withIndex()) {
            val state = GameSettings(points, Player.RED, lines = lines, charms = mapOf(Player.RED to listOf(charm))).newGame()
            if (state.charmUses(charm).any { solver.actionValue(state, it).outcome == Outcome.WIN }) wins[i] += position.count
        }
    }
    return charms.mapIndexed { i, charm -> CharmRow(charm, CHARM_TABLE[charm], wins[i], lost) }
}

/** `cli charms`: the charm table, measured, beside start-here's, and each charm as a free extra action. */
fun benchCharms(): String {
    val start = System.nanoTime()
    val rows = measureCharms()
    val free = measureFreeUse(charms = CHARM_TABLE.keys.toList()).associateBy { it.charm }
    val seconds = (System.nanoTime() - start) / 1e9
    return buildString {
        appendLine("Charms used instead of a line in lost 6-point positions (start-here, \"Charms\").")
        appendLine("Lost positions: %,d (start-here: %,d).".format(rows.first().lost, CHARM_LOST_POSITIONS))
        appendLine("As a free extra action in %,d won positions: the share of uses that throw the win away,".format(free.values.first().won))
        appendLine("and the positions where every use does.")
        appendLine()
        appendLine("| Charm     | Turned into wins     | start-here | Free: uses throwing the win | Free: every use |")
        appendLine("| --------- | -------------------- | ---------- | --------------------------- | --------------- |")
        for (row in rows) {
            val f = free.getValue(row.charm)
            appendLine(
                "| %-9s | %,8d = %5.1f%%     | %9s%% | %26.1f%% | %14.2f%% |".format(
                    row.charm.text, row.wins, row.share, row.target ?: "-", f.thrownShare, f.everyUseShare,
                ),
            )
        }
        appendLine()
        val off = rows.filterNot { it.withinTolerance }
        append(if (off.isEmpty()) "Every charm is within $CHARM_TOLERANCE point of the table." else "More than $CHARM_TOLERANCE point off: ${off.joinToString { it.charm.text }}.")
        append(" %.1f s.".format(seconds))
    }
}

/**
 * One charm used as a free extra action in won positions: the positions where it is legal, the
 * share of uses that throw the win away, and the positions where every use does.
 */
data class FreeUseRow(val charm: Charm, val won: Long, val uses: Long, val thrownUses: Long, val everyUseThrows: Long) {
    /** The share of uses, over every won position, after which the side to move no longer wins, in percent. */
    val thrownShare: Double get() = 100.0 * thrownUses / uses

    /** The share of won positions where every use throws the win away, in percent. */
    val everyUseShare: Double get() = 100.0 * everyUseThrows / won
}

/**
 * The second half of start-here's appendix: "repeat with the charm as a free extra action, to see
 * how often it throws away a won position". Every reachable position on [points] points where each
 * side has at least 2 lines and the side to move wins with perfect play. The side to move uses the
 * charm and then still takes its turn. A use throws the win away if the side to move no longer
 * wins after it. Uses are weighted by the positions they stand for before folding.
 */
fun measureFreeUse(points: Int = 6, charms: List<Charm>): List<FreeUseRow> {
    val board = Board.of(points)
    val plain = FoldedSolver(board)
    val solver = CharmSolver(board, plain)
    val rows = charms.map { LongArray(4) }
    for (position in plain.reachablePositions()) {
        val mine = position.mine
        val theirs = position.theirs
        if (mine.countOneBits() < 2 || theirs.countOneBits() < 2) continue
        if (plain.value(mine, theirs).outcome != Outcome.WIN) continue
        val lines = mapOf(Player.RED to board.linesIn(mine), Player.BLUE to board.linesIn(theirs))
        for ((i, charm) in charms.withIndex()) {
            val state = GameSettings(points, Player.RED, lines = lines, charms = mapOf(Player.RED to listOf(charm))).newGame()
            val uses = state.charmUses(charm)
            if (uses.isEmpty()) continue
            val thrown = uses.count { freeUseOutcome(board, plain, solver, state, it) != Outcome.WIN }
            val row = rows[i]
            row[0] += position.count
            row[1] += uses.size * position.count
            row[2] += thrown * position.count
            if (thrown == uses.size) row[3] += position.count
        }
    }
    return charms.mapIndexed { i, charm -> FreeUseRow(charm, rows[i][0], rows[i][1], rows[i][2], rows[i][3]) }
}

// The outcome for RED, to move in [state] with no charm, after [use] as a free extra action: RED
// still takes its turn afterwards.
private fun freeUseOutcome(board: Board, plain: FoldedSolver, solver: CharmSolver, state: GameState, use: Action.UseCharm): Outcome {
    val after = state.apply(use).state
    val mine = after.mask(Player.RED)
    val theirs = after.mask(Player.BLUE)
    if (use != Action.TwinSpin) return if (after.isOver) Outcome.DRAW else plain.value(mine, theirs, after.pebbles).outcome
    // A Twin Spin as a free action: RED draws its line, then BLUE draws two.
    var best = Outcome.LOSS
    for (line in board.linesIn(state.freeMask)) {
        val index = board.index(line)
        if (board.closes(index, mine)) continue
        val drawn = mine or (1 shl index)
        val free = board.allLines and (drawn or theirs or state.pebbles).inv()
        val outcome = when {
            free == 0 -> Outcome.DRAW
            free.countOneBits() < 2 -> plain.value(theirs, drawn, state.pebbles).outcome.flipped
            else -> {
                val spun = GameSettings(
                    board.points, Player.RED,
                    lines = mapOf(Player.RED to board.linesIn(drawn), Player.BLUE to board.linesIn(theirs)),
                    pebbles = board.linesIn(state.pebbles), charms = mapOf(Player.RED to listOf(Charm.TWIN_SPIN)),
                ).newGame().apply(Action.TwinSpin).state
                solver.value(spun).outcome.flipped
            }
        }
        if (better(outcome, best)) best = outcome
        if (best == Outcome.WIN) break
    }
    return best
}

/** True if [a] is better than [b] for the side they belong to: a win, then a draw, then a loss. */
internal fun better(a: Outcome, b: Outcome): Boolean = rank(a) > rank(b)

private fun rank(outcome: Outcome): Int = when (outcome) {
    Outcome.WIN -> 2
    Outcome.DRAW -> 1
    Outcome.LOSS -> 0
}
