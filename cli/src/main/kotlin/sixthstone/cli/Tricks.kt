package sixthstone.cli

import sixthstone.engine.Action
import sixthstone.engine.Board
import sixthstone.engine.Charm
import sixthstone.engine.CharmSolver
import sixthstone.engine.FoldedSolver
import sixthstone.engine.GameSettings
import sixthstone.engine.GameState
import sixthstone.engine.Line
import sixthstone.engine.Outcome
import sixthstone.engine.Player

/**
 * A boss's trick ("Worlds" in docs/start-here.md) as the charm it uses, and which uses of that
 * charm the trick allows. Bog Wisp's fog is not here: it changes no line, and fog levels are
 * proved with the fog lifted ("Settled gaps"), so the solver can't tell it apart from no trick.
 */
enum class Trick(val world: Int, val boss: String, val charm: Charm) {
    THISTLE(1, "Thistle", Charm.SNIP),
    GNOME_GANG(3, "Gnome Gang", Charm.GNOME),
    MAGPIE(4, "Magpie", Charm.MAGPIE),
    MOSSBACK(5, "Mossback", Charm.PEBBLE),
    SLEEPY_OWL(6, "Sleepy Owl", Charm.SNOOZE),
    TWIN_SQUIRRELS(7, "Twin Squirrels", Charm.TWIN_SPIN);

    /** The boss's legal uses of its trick in [state], where the boss is to move and holds [charm]. */
    fun uses(state: GameState): List<Action.UseCharm> {
        val uses = state.charmUses(charm)
        // The Gnome Gang moves only the player's lines, never its own.
        return if (this == GNOME_GANG) uses.filter { state.ownerOf((it as Action.Gnome).from) != state.toMove } else uses
    }

    /**
     * The charms measured in the player's hand against this boss: one from each boss already
     * beaten. Firefly is left out: it changes nothing on the board, so it can't change a value.
     * In World 1 no boss is beaten yet and the player owns none; a Snip is measured there to show
     * what a Snip handed over for the fight would do.
     */
    val owned: List<Charm> get() =
        if (world == 1) listOf(Charm.SNIP) else Trick.entries.filter { it.world < world }.map { it.charm }

    /** How many charms the player brings into a level: 1 in Worlds 1 to 4, 2 from World 5 on. */
    val slots: Int get() = if (world <= 4) 1 else 2

    /**
     * Every hand the player can bring: no charm, each owned charm alone, and with 2 slots each
     * pair of owned charms. A second Snooze is worth nothing (one per game), so no hand holds two.
     */
    val hands: List<List<Charm>> get() {
        val singles = owned.map { listOf(it) }
        if (slots == 1) return listOf(emptyList<Charm>()) + singles
        val pairs = owned.flatMapIndexed { i, a -> owned.drop(i).map { b -> listOf(a, b) } }
            .filterNot { it == listOf(Charm.SNOOZE, Charm.SNOOZE) }
        return listOf(emptyList<Charm>()) + singles + pairs
    }
}

/**
 * What happens when the player's answer makes the target the boss marked illegal. start-here
 * doesn't say yet, so the measurement takes both readings.
 */
enum class BrokenMark {
    /** The trick fizzles: the boss draws a line instead. */
    FIZZLES,

    /** The boss uses the trick on another legal target, the worst for the player. */
    RETARGETS,
}

/**
 * The measured trick against one hand. Of [won] positions the player wins, the trick leaves no
 * answer in [noAnswer] for each [BrokenMark] reading. Counts are of positions before folding.
 */
data class TrickRow(val trick: Trick, val hand: List<Charm>, val won: Long, val noAnswer: Map<BrokenMark, Long>) {
    /** The share of won positions where the trick has no answer, in percent. */
    fun share(reading: BrokenMark): Double = 100.0 * noAnswer.getValue(reading) / won

    val handText: String get() = if (hand.isEmpty()) "none" else hand.joinToString(" + ") { it.text }
}

/**
 * Whether the player can answer a boss's announced trick. start-here's "Charms": the computer
 * announces every charm one full turn ahead, with a mark on its target.
 *
 * The positions are those of the charm table: every position both sides reach on [plain]'s board
 * (6 points by default) without closing their own triangle, where each side has at least 2 lines. The player is to move
 * and holds [hand]; the boss has just drawn its line and announced its trick, marking the target
 * worst for the player. Only positions the player wins are kept, with [hand] against a boss
 * holding nothing.
 *
 * The player takes one action, a line or a charm, knowing the mark. On its next turn the boss
 * uses the trick instead of a line, and from there both sides play perfectly with what is left in
 * their hands. The trick has **no answer** in a position if every action leaves the player not
 * winning: a loss, or a draw where pebbles allow one. If the player's action makes the marked
 * target illegal, [BrokenMark] says what the boss does. Snooze and Twin Spin have no target, so
 * both readings give the same count.
 */
fun measureTrick(
    trick: Trick,
    hand: List<Charm>,
    plain: FoldedSolver = FoldedSolver(Board.of(6)),
    solver: CharmSolver = CharmSolver(plain.board, plain),
): TrickRow {
    val board = plain.board
    var won = 0L
    val noAnswer = LongArray(BrokenMark.entries.size)
    for (position in plain.reachablePositions()) {
        if (position.mine.countOneBits() < 2 || position.theirs.countOneBits() < 2) continue
        val lines = mapOf(Player.RED to board.linesIn(position.mine), Player.BLUE to board.linesIn(position.theirs))
        val before = GameSettings(board.points, Player.RED, lines = lines, charms = mapOf(Player.RED to hand)).newGame()
        if (solver.outcome(before) != Outcome.WIN) continue
        won += position.count
        val answers = answers(board, solver, trick, lines, hand)
        for (reading in BrokenMark.entries) if (answers.getValue(reading) != Outcome.WIN) noAnswer[reading.ordinal] += position.count
    }
    return TrickRow(trick, hand, won, BrokenMark.entries.associateWith { noAnswer[it.ordinal] })
}

// The player's (RED's) best outcome against the announced trick, for each reading.
private fun answers(board: Board, solver: CharmSolver, trick: Trick, lines: Map<Player, List<Line>>, hand: List<Charm>): Map<BrokenMark, Outcome> {
    val start = GameSettings(board.points, Player.RED, lines = lines, charms = mapOf(Player.RED to hand, Player.BLUE to listOf(trick.charm))).newGame()
    // The targets the boss can mark now: its legal uses, as if it were to move.
    val marks = trick.uses(GameSettings(board.points, Player.BLUE, lines = lines, charms = mapOf(Player.BLUE to listOf(trick.charm))).newGame())
    // With nothing to mark, the boss can't announce the trick, and the player keeps the win.
    if (marks.isEmpty()) return BrokenMark.entries.associateWith { Outcome.WIN }
    val actions = start.freeLines().map(Action::Draw) + hand.distinct().filter { it != Charm.FIREFLY }.flatMap(start::charmUses)

    // For each reading and each mark: the player's best outcome over their actions.
    val best = BrokenMark.entries.associateWith { Array(marks.size) { Outcome.LOSS } }
    fun offer(reading: BrokenMark, mark: Int, outcome: Outcome) {
        val row = best.getValue(reading)
        if (better(outcome, row[mark])) row[mark] = outcome
    }
    for (action in actions) {
        // Once every mark has a winning answer under both readings, no action can do better.
        if (best.values.all { row -> row.all { it == Outcome.WIN } }) break
        val result = start.apply(action).state
        if (result.isOver) {
            for (reading in BrokenMark.entries) for (i in marks.indices) offer(reading, i, outcomeForRed(result))
            continue
        }
        // The boss to move, holding its trick: the player's outcome after each legal use.
        val outcomes = trick.uses(result).associateWith { use ->
            val after = result.apply(use).state
            if (after.isOver) outcomeForRed(after) else solver.outcome(after)
        }
        // If the trick can't be used at all, the boss draws a line.
        val fizzle by lazy { solver.outcome(withoutTrick(board, result)).flipped }
        val worst by lazy { if (outcomes.isEmpty()) fizzle else outcomes.values.reduce { a, b -> if (better(a, b)) b else a } }
        for ((i, mark) in marks.withIndex()) {
            offer(BrokenMark.FIZZLES, i, outcomes[mark] ?: fizzle)
            offer(BrokenMark.RETARGETS, i, outcomes[mark] ?: worst)
        }
    }
    // The boss marks the target worst for the player.
    return best.mapValues { (_, row) -> row.reduce { a, b -> if (better(a, b)) b else a } }
}

private fun outcomeForRed(over: GameState): Outcome = when (over.winner) {
    null -> Outcome.DRAW
    Player.RED -> Outcome.WIN
    Player.BLUE -> Outcome.LOSS
}

// [state] with the boss's trick taken out of its hand; the player's hand is kept.
private fun withoutTrick(board: Board, state: GameState): GameState = GameSettings(
    board.points, state.toMove,
    lines = Player.entries.associateWith(state::linesOf),
    pebbles = board.linesIn(state.pebbles),
    charms = mapOf(Player.RED to state.charmsInHand(Player.RED)),
).newGame()

/** One bound on a whole round: the player's result from the empty board, moving first and second. */
data class RoundBound(val charm: Charm, val uses: Int, val hand: List<Charm>, val first: Outcome, val second: Outcome)

/** The player's hands [measureRounds] tries: none, one charm, two. */
val ROUND_HANDS: List<List<Charm>> =
    listOf(emptyList(), listOf(Charm.SNIP), listOf(Charm.GNOME), listOf(Charm.SNIP, Charm.GNOME), listOf(Charm.SNIP, Charm.SNIP))

/**
 * A bound on a whole round from the boss's side. [CharmSolver] can't announce, so the boss here
 * holds [uses] uses of its trick's charm and plays each whenever it likes, unannounced; a Gnome
 * may move any line, not only the player's. From the empty 6-point board, the player's result
 * with perfect play, moving first and moving second. If the player wins here, they win against
 * the announced trick too; if they lose here, announcing might still save them.
 */
fun measureRounds(plain: FoldedSolver = FoldedSolver(Board.of(6)), solver: CharmSolver = CharmSolver(plain.board, plain)): List<RoundBound> =
    Trick.entries.flatMap { trick ->
        // A second Snooze is worth nothing, and two pebbles take seconds to search.
        val most = if (trick.charm == Charm.SNOOZE || trick.charm == Charm.PEBBLE) 1 else 3
        (1..most).flatMap { uses ->
            ROUND_HANDS.filter { it.size <= uses + 1 }.map { hand ->
                fun result(first: Player): Outcome {
                    val state = GameSettings(6, first, charms = mapOf(Player.RED to hand, Player.BLUE to List(uses) { trick.charm })).newGame()
                    val value = solver.value(state).outcome
                    return if (first == Player.RED) value else value.flipped
                }
                RoundBound(trick.charm, uses, hand, result(Player.RED), result(Player.BLUE))
            }
        }
    }

/** The tricks measured on 7 points: the bosses of World 6 (7 points) and World 7 (6 and 7 points). */
val SEVEN_POINT_TRICKS: List<Trick> = listOf(Trick.SLEEPY_OWL, Trick.TWIN_SQUIRRELS)

/**
 * `cli tricks`: each boss's announced trick against every hand the player can bring, on [points]
 * points. On 6 points every boss, and a bound on a whole round; on 7 points the two bosses whose
 * worlds are played there.
 */
fun benchTricks(points: Int = 6, tricks: List<Trick> = if (points == 7) SEVEN_POINT_TRICKS else Trick.entries): String {
    val start = System.nanoTime()
    val plain = FoldedSolver(Board.of(points))
    val solver = CharmSolver(plain.board, plain)
    return buildString {
        appendLine("Boss tricks announced a turn ahead, in won mid-game $points-point positions (start-here, \"Charms\").")
        appendLine("No answer: every action leaves the player not winning. If the answer breaks the boss's mark,")
        appendLine("the trick fizzles, or the boss picks another target.")
        appendLine()
        appendLine("| World | Boss           | Player's hand    | Won positions | No answer, fizzles     | No answer, picks again     | Time   |")
        appendLine("| ----- | -------------- | ---------------- | ------------- | ---------------------- | -------------------------- | ------ |")
        for (trick in tricks) {
            for (hand in trick.hands) {
                val began = System.nanoTime()
                val row = measureTrick(trick, hand, plain, solver)
                appendLine(
                    "| %5d | %-14s | %-16s | %,13d | %,13d = %5.1f%% | %,13d = %5.1f%%     | %5.1f s |".format(
                        trick.world, trick.boss, row.handText, row.won,
                        row.noAnswer.getValue(BrokenMark.FIZZLES), row.share(BrokenMark.FIZZLES),
                        row.noAnswer.getValue(BrokenMark.RETARGETS), row.share(BrokenMark.RETARGETS),
                        (System.nanoTime() - began) / 1e9,
                    ),
                )
            }
        }
        if (points != 6) {
            append("%.1f s.".format((System.nanoTime() - start) / 1e9))
            return@buildString
        }
        appendLine()
        appendLine("A bound on a whole round: the boss uses its trick's charm unannounced, as often as it holds it.")
        appendLine("The player's result from the empty board, moving first / second.")
        appendLine()
        appendLine("| Boss's charm | Uses | Player's hand    | Player first | Player second |")
        appendLine("| ------------ | ---- | ---------------- | ------------ | ------------- |")
        for (bound in measureRounds(plain, solver)) {
            val hand = if (bound.hand.isEmpty()) "none" else bound.hand.joinToString(" + ") { it.text }
            appendLine(
                "| %-12s | %4d | %-16s | %-12s | %-13s |".format(
                    bound.charm.text, bound.uses, hand, bound.first.name.lowercase(), bound.second.name.lowercase(),
                ),
            )
        }
        append("%.1f s.".format((System.nanoTime() - start) / 1e9))
    }
}
