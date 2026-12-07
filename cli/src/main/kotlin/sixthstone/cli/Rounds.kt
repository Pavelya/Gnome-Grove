package sixthstone.cli

import sixthstone.engine.AnnouncedSolver
import sixthstone.engine.Board
import sixthstone.engine.BossScript
import sixthstone.engine.Charm
import sixthstone.engine.FoldedSolver
import sixthstone.engine.GameSettings
import sixthstone.engine.Outcome
import sixthstone.engine.Player

/**
 * A launch boss's round as a [BossScript] ("Worlds" in docs/start-here.md and docs/design/worlds.md).
 * The scripts are limits: the boss picks when to use its trick and on what, within them.
 */
data class BossRound(val trick: Trick, val rounds: String, val script: BossScript)

/** The launch bosses' rounds: Thistle (World 1), the Gnome Gang (World 3) and Magpie (World 4). */
val LAUNCH_ROUNDS: List<BossRound> = listOf(
    // Erases one of its own lines each round.
    BossRound(Trick.THISTLE, "Every round", BossScript(Charm.SNIP, uses = 1)),
    // Moves one of your lines every 4th turn, every 3rd in round 3.
    BossRound(Trick.GNOME_GANG, "Rounds 1 and 2", BossScript(Charm.GNOME, uses = null, every = 4, opponentsLinesOnly = true)),
    BossRound(Trick.GNOME_GANG, "Round 3", BossScript(Charm.GNOME, uses = null, every = 3, opponentsLinesOnly = true)),
    // Hands you one of its own lines per round; in round 3 two, 4 of its turns apart (decision 0010).
    BossRound(Trick.MAGPIE, "Rounds 1 and 2", BossScript(Charm.MAGPIE, uses = 1)),
    BossRound(Trick.MAGPIE, "Round 3", BossScript(Charm.MAGPIE, uses = 2, every = 4)),
)

/** The player's result in one boss round with one hand, from the empty board: moving first and moving second. */
data class RoundResult(val round: BossRound, val hand: List<Charm>, val first: Outcome, val second: Outcome) {
    val handText: String get() = if (hand.isEmpty()) "none" else hand.joinToString(" + ") { it.text }
}

/**
 * Proves [round] on the empty 6-point board against each hand the player can bring
 * ([Trick.hands]): the player's result with perfect play by both sides, the boss announcing its
 * trick one turn ahead, as often as its script allows. The player is red, the boss blue.
 */
fun proveRound(round: BossRound, plain: FoldedSolver = FoldedSolver(Board.of(6))): List<RoundResult> {
    val solver = AnnouncedSolver(plain.board, round.script, plain)
    return round.trick.hands.map { hand ->
        fun result(first: Player): Outcome {
            val state = GameSettings(plain.board.points, first, charms = mapOf(Player.RED to hand)).newGame()
            val outcome = solver.outcome(state, boss = Player.BLUE)
            return if (first == Player.RED) outcome else outcome.flipped
        }
        RoundResult(round, hand, result(Player.RED), result(Player.BLUE))
    }
}

/** `cli rounds`: every launch boss round proved from the empty 6-point board, with each hand the player can bring. */
fun benchRounds(rounds: List<BossRound> = LAUNCH_ROUNDS): String {
    val start = System.nanoTime()
    val plain = FoldedSolver(Board.of(6))
    return buildString {
        appendLine("Launch boss rounds on 6 points, the trick announced one turn ahead (decision 0009: a broken mark fizzles).")
        appendLine("The player's result from the empty board with perfect play, moving first / second.")
        appendLine()
        appendLine("| World | Boss           | Rounds         | Script                         | Player's hand | Player first | Player second | Time   |")
        appendLine("| ----- | -------------- | -------------- | ------------------------------ | ------------- | ------------ | ------------- | ------ |")
        for (round in rounds) {
            val roundStart = System.nanoTime()
            val results = proveRound(round, plain)
            val seconds = (System.nanoTime() - roundStart) / 1e9
            for ((i, result) in results.withIndex()) {
                appendLine(
                    "| %5d | %-14s | %-14s | %-30s | %-13s | %-12s | %-13s | %s |".format(
                        round.trick.world, round.trick.boss, round.rounds, scriptText(round.script), result.handText,
                        result.first.name.lowercase(), result.second.name.lowercase(),
                        if (i == 0) "%5.1fs".format(seconds) else "      ",
                    ),
                )
            }
        }
        append("%.1f s.".format((System.nanoTime() - start) / 1e9))
    }
}

/** A script in words: "1 Snip", "a Gnome every 4th turn". */
fun scriptText(script: BossScript): String {
    val name = script.charm.text.replaceFirstChar { it.uppercase() }
    val uses = script.uses ?: return "a $name every ${ordinal(script.every)} turn"
    val count = if (uses == 1) "1 $name" else "$uses ${name}s"
    return if (script.every == 1) count else "$count, every ${ordinal(script.every)} turn"
}

private fun ordinal(n: Int): String = n.toString() + when {
    n % 100 in 11..13 -> "th"
    n % 10 == 1 -> "st"
    n % 10 == 2 -> "nd"
    n % 10 == 3 -> "rd"
    else -> "th"
}
