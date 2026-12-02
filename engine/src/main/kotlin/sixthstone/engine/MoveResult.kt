package sixthstone.engine

/** What an action did, for the app to animate, and the position after it ([state]). */
sealed interface MoveResult {
    val state: GameState

    /** The player who acted. */
    val by: Player

    /** [by] drew [line] and the game goes on. */
    data class LineDrawn(override val state: GameState, override val by: Player, val line: Line) : MoveResult

    /** [by] drew [line], closing [triangle] in their own colour: [by] loses. */
    data class TriangleClosed(
        override val state: GameState,
        override val by: Player,
        val line: Line,
        val triangle: Triangle,
    ) : MoveResult {
        val loser: Player get() = by
        val winner: Player get() = by.opponent
    }

    /** [by] drew [line], the last free line, and nobody closed a triangle: the game is a draw. */
    data class Draw(override val state: GameState, override val by: Player, val line: Line) : MoveResult

    /**
     * [by] used a charm ([action]). A charm never closes a triangle, but a pebble on the last free
     * path ends the game in a draw: then [state] is over.
     */
    data class CharmUsed(override val state: GameState, override val by: Player, val action: Action.UseCharm) : MoveResult
}

/** How a game ended. */
sealed interface Ending {
    /** [loser] drew [line] and closed [triangle] in their own colour. */
    data class TriangleClosed(val loser: Player, val line: Line, val triangle: Triangle) : Ending {
        val winner: Player get() = loser.opponent
    }

    /**
     * No free line is left and nobody closed a triangle. Without pebbles this happens only on 4
     * and 5 points: every full colouring of 6 or more points holds a one-colour triangle.
     */
    data object Draw : Ending
}
