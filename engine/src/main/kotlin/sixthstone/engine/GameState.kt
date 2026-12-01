package sixthstone.engine

/**
 * A position in a game of Sim, immutable. Each side's lines are one bit mask ([Board] explains
 * the masks); so are the pebbles and the fogged lines.
 *
 * - A **free** line is one nobody has drawn and no pebble blocks.
 * - On their turn a player draws one free line in their colour ([Action.Draw]) or uses a charm
 *   ([Action.UseCharm], from G-08). Then the other side moves.
 * - A player loses the moment a line they draw closes a triangle of their own colour. A player
 *   with no [safe line][safeLines] must still draw one, and lose.
 * - When no free line is left and nobody has lost, the game is a draw.
 * - A **pebble** belongs to nobody, can't be drawn and never counts toward a triangle.
 * - A **fogged** line is drawn and owned as usual; only the other side's [view] hides its owner.
 *   The rules don't change.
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

    /** What [viewer] can see of this position: fog hides the owner of the opponent's fogged lines. */
    fun view(viewer: Player): PlayerView = PlayerView(this, viewer)

    fun isLegal(action: Action): Boolean = !isOver && when (action) {
        is Action.Draw -> isFree(action.line)
        is Action.UseCharm -> false // charms arrive in G-08
    }

    /** Plays [action] for [toMove]. Throws if it is not [legal][isLegal]. */
    fun apply(action: Action): MoveResult {
        require(isLegal(action)) { "Illegal action $action in $this" }
        val line = (action as Action.Draw).line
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
        val next = GameState(board, newOwned, pebbles, fog, by.opponent, history + Turn(by, action), ending, charms)
        return when {
            triangle != null -> MoveResult.TriangleClosed(next, by, line, triangle)
            noneFree -> MoveResult.Draw(next, by, line)
            else -> MoveResult.LineDrawn(next, by, line)
        }
    }

    private fun bit(line: Line): Int = if (board.contains(line)) 1 shl board.index(line) else 0

    override fun equals(other: Any?): Boolean =
        other is GameState && board == other.board && owned.contentEquals(other.owned) &&
            pebbles == other.pebbles && fog == other.fog && toMove == other.toMove &&
            history == other.history && ending == other.ending && charms == other.charms

    override fun hashCode(): Int = listOf(board, owned.contentHashCode(), pebbles, fog, toMove, history, ending, charms).hashCode()

    override fun toString(): String = buildString {
        append("$points points, ")
        append(if (ending == null) "${toMove.symbol} to move" else "over: $ending")
        for (player in Player.entries) append(", ${player.symbol}=${linesOf(player).joinToString(",")}")
        if (pebbles != 0) append(", pebbles=${board.linesIn(pebbles).joinToString(",")}")
        if (fog != 0) append(", fog=${board.linesIn(fog).joinToString(",")}")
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
            return GameState(board, owned, pebbles, fog, settings.first, emptyList(), ending, charms)
        }
    }
}
