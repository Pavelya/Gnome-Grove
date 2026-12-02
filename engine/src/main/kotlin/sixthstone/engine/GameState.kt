package sixthstone.engine

/**
 * A position in a game of Sim, immutable. Each side's lines are one bit mask ([Board] explains
 * the masks); so are the pebbles and the fogged lines.
 *
 * - A **free** line is one nobody has drawn and no pebble blocks.
 * - On their turn a player draws one free line in their colour ([Action.Draw]) or uses a charm
 *   they hold ([Action.UseCharm]). Then the other side moves. Firefly is the only charm that
 *   doesn't end the turn.
 * - A player loses the moment a line they draw closes a triangle of their own colour. A player
 *   with no [safe line][safeLines] must still draw one, and lose, unless they can use a charm.
 * - When no free line is left and nobody has lost, the game is a draw.
 * - A **pebble** belongs to nobody, can't be drawn and never counts toward a triangle.
 * - A **fogged** line is drawn and owned as usual; only the other side's [view] hides its owner.
 *   The rules don't change.
 * - **Charms** never close a triangle, for anyone ("Rules for every charm" in docs/start-here.md).
 *   [charmUses] lists every legal use of a charm, and [unusable] says why there is none.
 */
class GameState private constructor(
    val board: Board,
    private val owned: IntArray,
    /** The lines under a pebble. */
    val pebbles: Int,
    /** The drawn lines whose owner the other side can't see. */
    val fog: Int,
    val toMove: Player,
    /** Every turn taken, in order. */
    val history: List<Turn>,
    /** How the game ended, or null while it goes on. */
    val ending: Ending?,
    private val charms: List<List<Charm>>,
    /**
     * How many lines [toMove] still has to draw in a turn the opponent's Twin Spin doubled: 2,
     * then 1. 0 in an ordinary turn. No charm can be used while it isn't 0.
     */
    val twinSpinLines: Int,
) {
    val points: Int get() = board.points

    val isOver: Boolean get() = ending != null

    /** The winner, or null while the game goes on and after a draw. */
    val winner: Player? get() = (ending as? Ending.TriangleClosed)?.winner

    /** [player]'s lines as a mask. */
    fun mask(player: Player): Int = owned[player.ordinal]

    /** The lines nobody has drawn and no pebble blocks, as a mask. */
    val freeMask: Int get() = board.allLines and (owned[0] or owned[1] or pebbles).inv()

    fun linesOf(player: Player): List<Line> = board.linesIn(mask(player))

    fun freeLines(): List<Line> = board.linesIn(freeMask)

    fun ownerOf(line: Line): Player? = Player.entries.firstOrNull { mask(it) and bit(line) != 0 }

    fun isPebble(line: Line): Boolean = pebbles and bit(line) != 0

    fun isFogged(line: Line): Boolean = fog and bit(line) != 0

    fun isFree(line: Line): Boolean = board.contains(line) && freeMask and bit(line) != 0

    /** True if [player] drawing [line] would close a triangle of their own colour. */
    fun closesTriangle(player: Player, line: Line): Boolean = board.closes(board.index(line), mask(player))

    /** The free lines [player] can draw without closing a triangle of their own colour. */
    fun safeLines(player: Player): List<Line> = freeLines().filter { !closesTriangle(player, it) }

    fun charmsInHand(player: Player): List<Charm> = charms[player.ordinal]

    /** True if [player] has used their one Snooze of the game. */
    fun hasSnoozed(player: Player): Boolean = history.any { it.player == player && it.action == Action.Snooze }

    /** What [viewer] can see of this position: fog hides the owner of the opponent's fogged lines. */
    fun view(viewer: Player): PlayerView = PlayerView(this, viewer)

    /**
     * Why [toMove] can't use [charm] now, or null if they can: then [charmUses] lists at least one
     * use. The checks come in the order of [Unusable]'s entries, and the first that fails is named.
     */
    fun unusable(charm: Charm): Unusable? {
        if (isOver) return Unusable.GAME_OVER
        if (charm !in charmsInHand(toMove)) return Unusable.NOT_IN_HAND
        if (twinSpinLines != 0) return Unusable.TWIN_SPIN_TURN
        val mine = mask(toMove)
        val theirs = mask(toMove.opponent)
        return when (charm) {
            Charm.SNIP -> if (mine == 0) Unusable.NO_OWN_LINE else null
            Charm.FIREFLY -> null
            Charm.GNOME -> when {
                mine or theirs == 0 -> Unusable.NO_DRAWN_LINE
                gnomeMoves().none { it.value != 0 } -> Unusable.EVERY_TARGET_CLOSES_A_TRIANGLE
                else -> null
            }
            Charm.MAGPIE -> when {
                mine == 0 -> Unusable.NO_OWN_LINE
                CharmRules.magpieTargets(board, mine, theirs) == 0 -> Unusable.EVERY_TARGET_CLOSES_A_TRIANGLE
                else -> null
            }
            // A game still going has a free path, so a pebble always has somewhere to go.
            Charm.PEBBLE -> null
            Charm.SNOOZE -> if (hasSnoozed(toMove)) Unusable.SNOOZE_USED else null
            Charm.TWIN_SPIN -> if (freeMask.countOneBits() < CharmRules.TWIN_SPIN_FREE_LINES) Unusable.TOO_FEW_FREE_LINES else null
        }
    }

    /** Every legal use of [charm] by [toMove], in line order. Empty when it is [unusable]. */
    fun charmUses(charm: Charm): List<Action.UseCharm> {
        if (unusable(charm) != null) return emptyList()
        val mine = mask(toMove)
        val theirs = mask(toMove.opponent)
        return when (charm) {
            Charm.SNIP -> board.linesIn(mine).map(Action::Snip)
            Charm.FIREFLY -> listOf(Action.Firefly)
            Charm.GNOME -> gnomeMoves().flatMap { (from, targets) ->
                board.linesIn(targets).map { Action.Gnome(board.line(from), it) }
            }
            Charm.MAGPIE -> board.linesIn(CharmRules.magpieTargets(board, mine, theirs)).map(Action::Magpie)
            Charm.PEBBLE -> freeLines().map(Action::Pebble)
            Charm.SNOOZE -> listOf(Action.Snooze)
            Charm.TWIN_SPIN -> listOf(Action.TwinSpin)
        }
    }

    // For each drawn line's index, the free paths it can move to.
    private fun gnomeMoves(): Map<Int, Int> {
        val free = freeMask
        return (0 until board.lineCount).mapNotNull { i ->
            val owner = Player.entries.firstOrNull { mask(it) and (1 shl i) != 0 } ?: return@mapNotNull null
            i to CharmRules.gnomeTargets(board, i, mask(owner), free)
        }.toMap()
    }

    fun isLegal(action: Action): Boolean = !isOver && when (action) {
        is Action.Draw -> isFree(action.line)
        is Action.UseCharm -> action in charmUses(action.charm)
    }

    /** Plays [action] for [toMove]. Throws if it is not [legal][isLegal]. */
    fun apply(action: Action): MoveResult {
        require(isLegal(action)) { "Illegal action $action in $this" }
        return when (action) {
            is Action.Draw -> draw(action)
            is Action.UseCharm -> useCharm(action)
        }
    }

    private fun draw(action: Action.Draw): MoveResult {
        val line = action.line
        val by = toMove
        val index = board.index(line)
        val triangle = board.triangleClosedBy(index, mask(by))
        val newOwned = owned.copyOf().also { it[by.ordinal] = it[by.ordinal] or (1 shl index) }
        val noneFree = board.allLines and (newOwned[0] or newOwned[1] or pebbles).inv() == 0
        val ending = when {
            triangle != null -> Ending.TriangleClosed(by, line, triangle)
            noneFree -> Ending.Draw
            else -> null
        }
        // The first line of a doubled turn leaves the turn with the same side.
        val again = twinSpinLines == 2
        val next = GameState(
            board, newOwned, pebbles, fog, if (again) by else by.opponent, history + Turn(by, action), ending, charms,
            if (again) 1 else 0,
        )
        return when {
            triangle != null -> MoveResult.TriangleClosed(next, by, line, triangle)
            noneFree -> MoveResult.Draw(next, by, line)
            else -> MoveResult.LineDrawn(next, by, line)
        }
    }

    private fun useCharm(action: Action.UseCharm): MoveResult {
        val by = toMove
        val newOwned = owned.copyOf()
        var newPebbles = pebbles
        var newFog = fog
        var twin = 0
        when (action) {
            is Action.Snip -> {
                newOwned[by.ordinal] = newOwned[by.ordinal] and bit(action.line).inv()
                newFog = newFog and bit(action.line).inv()
            }
            is Action.Gnome -> {
                val owner = ownerOf(action.from)!!.ordinal
                newOwned[owner] = newOwned[owner] and bit(action.from).inv() or bit(action.to)
                if (isFogged(action.from)) newFog = newFog and bit(action.from).inv() or bit(action.to)
            }
            is Action.Magpie -> {
                newOwned[by.ordinal] = newOwned[by.ordinal] and bit(action.line).inv()
                newOwned[by.opponent.ordinal] = newOwned[by.opponent.ordinal] or bit(action.line)
                // The giver knows whose it is now, so it isn't hidden from anyone.
                newFog = newFog and bit(action.line).inv()
            }
            is Action.Pebble -> newPebbles = newPebbles or bit(action.line)
            Action.TwinSpin -> twin = 2
            Action.Firefly, Action.Snooze -> {}
        }
        val newCharms = charms.toMutableList().also { hands ->
            hands[by.ordinal] = hands[by.ordinal].toMutableList().also { it.remove(action.charm) }
        }
        val noneFree = board.allLines and (newOwned[0] or newOwned[1] or newPebbles).inv() == 0
        val next = GameState(
            board, newOwned, newPebbles, newFog, if (action == Action.Firefly) by else by.opponent,
            history + Turn(by, action), if (noneFree) Ending.Draw else null, newCharms, twin,
        )
        return MoveResult.CharmUsed(next, by, action)
    }

    private fun bit(line: Line): Int = if (board.contains(line)) 1 shl board.index(line) else 0

    override fun equals(other: Any?): Boolean =
        other is GameState && board == other.board && owned.contentEquals(other.owned) &&
            pebbles == other.pebbles && fog == other.fog && toMove == other.toMove &&
            history == other.history && ending == other.ending && charms == other.charms &&
            twinSpinLines == other.twinSpinLines

    override fun hashCode(): Int =
        listOf(board, owned.contentHashCode(), pebbles, fog, toMove, history, ending, charms, twinSpinLines).hashCode()

    override fun toString(): String = buildString {
        append("$points points, ")
        append(if (ending == null) "${toMove.symbol} to move" else "over: $ending")
        if (twinSpinLines != 0) append(" ($twinSpinLines of a Twin Spin)")
        for (player in Player.entries) append(", ${player.symbol}=${linesOf(player).joinToString(",")}")
        if (pebbles != 0) append(", pebbles=${board.linesIn(pebbles).joinToString(",")}")
        if (fog != 0) append(", fog=${board.linesIn(fog).joinToString(",")}")
        for (player in Player.entries) {
            val hand = charmsInHand(player)
            if (hand.isNotEmpty()) append(", ${player.symbol} charms=${hand.joinToString(",") { it.text }}")
        }
    }

    companion object {
        /**
         * The position [settings] describe. The start lines must be on the board, each in one
         * place only, with no one-colour triangle; fogged lines must be drawn.
         */
        fun start(settings: GameSettings): GameState {
            val board = Board.of(settings.points)
            val all = Player.entries.flatMap { settings.lines(it) } + settings.pebbles
            require(all.all(board::contains)) { "A start line is not on the board: $settings" }
            require(all.toSet().size == all.size) { "A start line appears twice: $settings" }
            val owned = IntArray(2) { board.maskOf(settings.lines(Player.entries[it])) }
            for (player in Player.entries) {
                val triangle = board.triangleIn(owned[player.ordinal])
                require(triangle == null) { "$player starts with a closed triangle $triangle" }
            }
            val fog = board.maskOf(settings.fogged.onEach { require(board.contains(it)) { "Fogged line $it is not on the board" } })
            require(fog and (owned[0] or owned[1]).inv() == 0) { "Only drawn lines can be fogged: $settings" }
            val pebbles = board.maskOf(settings.pebbles)
            val ending = if (board.allLines and (owned[0] or owned[1] or pebbles).inv() == 0) Ending.Draw else null
            val charms = Player.entries.map { settings.charms(it) }
            return GameState(board, owned, pebbles, fog, settings.first, emptyList(), ending, charms, 0)
        }
    }
}
