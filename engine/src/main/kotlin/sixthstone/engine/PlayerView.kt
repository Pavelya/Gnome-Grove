package sixthstone.engine

/** How a line looks to one player. */
enum class Seen {
    FREE,
    PEBBLE,

    /** The viewer's own line, fogged or not. */
    MINE,

    /** The opponent's line, not fogged. */
    THEIRS,

    /** The opponent's fogged line: drawn, owner hidden (a grey pencil line). */
    FOGGED,
}

/**
 * A position as [viewer] sees it. Fog hides only the opponent's lines: the viewer always sees
 * their own lines, fogged or not, and sees the opponent's fogged lines as drawn with no owner.
 *
 * Everything here is worked out from what the viewer can see, so it never gives the fog away:
 * the danger check and the safe lines leave fogged lines out.
 */
class PlayerView internal constructor(private val state: GameState, val viewer: Player) {
    val board: Board get() = state.board

    val toMove: Player get() = state.toMove

    fun seen(line: Line): Seen = when (state.ownerOf(line)) {
        viewer -> Seen.MINE
        null -> if (state.isPebble(line)) Seen.PEBBLE else Seen.FREE
        else -> if (state.isFogged(line)) Seen.FOGGED else Seen.THEIRS
    }

    /** [player]'s lines that the viewer can see as theirs: all of their own; the opponent's, not fogged. */
    fun visibleMask(player: Player): Int =
        if (player == viewer) state.mask(player) else state.mask(player) and state.fog.inv()

    /**
     * True if [line] is free and drawing it would close a triangle of [player]'s lines that the
     * viewer can see. For the viewer this is the danger warning.
     */
    fun isDanger(line: Line, player: Player = viewer): Boolean =
        state.isFree(line) && state.board.closes(state.board.index(line), visibleMask(player))

    fun dangerLines(player: Player = viewer): List<Line> = state.freeLines().filter { isDanger(it, player) }

    /** The free lines that are not a [danger][isDanger] for [player], as far as the viewer can see. */
    fun safeLines(player: Player = viewer): List<Line> = state.freeLines().filter { !isDanger(it, player) }
}
