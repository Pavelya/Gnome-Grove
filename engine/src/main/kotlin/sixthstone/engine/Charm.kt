package sixthstone.engine

/**
 * The seven charms ("Charms" in docs/start-here.md), with the word game records use for each.
 * A player can hold them ([GameState.charmsInHand]) and use them ([Action.UseCharm]).
 */
enum class Charm(val text: String) {
    SNIP("snip"),
    FIREFLY("firefly"),
    GNOME("gnome"),
    MAGPIE("magpie"),
    PEBBLE("pebble"),
    SNOOZE("snooze"),
    TWIN_SPIN("twin-spin");

    companion object {
        fun parse(text: String): Charm =
            entries.firstOrNull { it.text == text } ?: throw IllegalArgumentException("No charm '$text'")
    }
}

/**
 * Why the side to move can't use a charm now ([GameState.unusable]): the app greys the charm out
 * and says why in its own words.
 */
enum class Unusable {
    /** The game is over. */
    GAME_OVER,

    /** The side to move doesn't hold the charm. */
    NOT_IN_HAND,

    /** The opponent's Twin Spin doubled this turn: no charms until it ends. */
    TWIN_SPIN_TURN,

    /** Snip and Magpie: the side to move has no line of its own. */
    NO_OWN_LINE,

    /** Gnome: no line is drawn yet. */
    NO_DRAWN_LINE,

    /**
     * Gnome and Magpie: every target would close a triangle. A Gnome can't close one for the
     * moved line's owner, and a Magpie can't close one for the opponent.
     */
    EVERY_TARGET_CLOSES_A_TRIANGLE,

    /** Snooze: the side to move has already used one this game. */
    SNOOZE_USED,

    /** Twin Spin: fewer than two free lines are left, so the opponent can't draw two. */
    TOO_FEW_FREE_LINES,
}

/**
 * The charms' limits on bit masks ([Board] explains them), shared by [GameState] and
 * [CharmSolver] so the game and the search follow the same rules.
 */
internal object CharmRules {
    /** Twin Spin needs this many free lines: the opponent must be able to draw two. */
    const val TWIN_SPIN_FREE_LINES = 2

    /**
     * The free paths in [free] that line [from], one of [owner]'s lines, can move to without
     * closing a triangle for [owner]. Its old path is free once it leaves, but isn't in [free].
     */
    fun gnomeTargets(board: Board, from: Int, owner: Int, free: Int): Int {
        val rest = owner and (1 shl from).inv()
        var out = 0
        var left = free
        while (left != 0) {
            val bit = left and -left
            left = left xor bit
            if (!board.closes(bit.countTrailingZeroBits(), rest)) out = out or bit
        }
        return out
    }

    /** The lines in [mine] that can become the opponent's without closing a triangle of [theirs]. */
    fun magpieTargets(board: Board, mine: Int, theirs: Int): Int {
        var out = 0
        var left = mine
        while (left != 0) {
            val bit = left and -left
            left = left xor bit
            if (!board.closes(bit.countTrailingZeroBits(), theirs)) out = out or bit
        }
        return out
    }
}
