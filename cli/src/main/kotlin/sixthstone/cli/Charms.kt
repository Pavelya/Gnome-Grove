package sixthstone.cli

import sixthstone.engine.Board
import sixthstone.engine.Charm
import sixthstone.engine.CharmSolver
import sixthstone.engine.FoldedSolver
import sixthstone.engine.GameSettings
import sixthstone.engine.Outcome
import sixthstone.engine.Player
import kotlin.math.abs

/** The charms start-here's "Charms" table measured, and the share of lost positions each turned into wins, in percent. */
val CHARM_TABLE: Map<Charm, Int> = mapOf(Charm.SNIP to 99, Charm.GNOME to 98, Charm.MAGPIE to 92, Charm.SNOOZE to 39)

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

/** `cli charms`: the charm table, measured, beside start-here's. */
fun benchCharms(): String {
    val start = System.nanoTime()
    val rows = measureCharms()
    val seconds = (System.nanoTime() - start) / 1e9
    return buildString {
        appendLine("Charms used instead of a line in lost 6-point positions (start-here, \"Charms\").")
        appendLine("Lost positions: %,d (start-here: %,d).".format(rows.first().lost, CHARM_LOST_POSITIONS))
        appendLine()
        appendLine("| Charm  | Turned into wins     | start-here |")
        appendLine("| ------ | -------------------- | ---------- |")
        for (row in rows) {
            appendLine("| %-6s | %,8d = %5.1f%%     | %9s%% |".format(row.charm.text, row.wins, row.share, row.target ?: "-"))
        }
        appendLine()
        val off = rows.filterNot { it.withinTolerance }
        append(if (off.isEmpty()) "Every charm is within $CHARM_TOLERANCE point of the table." else "More than $CHARM_TOLERANCE point off: ${off.joinToString { it.charm.text }}.")
        append(" %.1f s.".format(seconds))
    }
}
