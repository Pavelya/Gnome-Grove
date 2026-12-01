package sixthstone.engine

/** Everything a player can do on their turn: draw one free line, or use one charm. */
sealed interface Action {
    /** Draws [line] in the mover's colour. */
    data class Draw(val line: Line) : Action

    /**
     * Uses a charm instead of drawing a line. G-08 adds one action per charm; until then no charm
     * can be used ([GameState.isLegal] says no).
     */
    sealed interface UseCharm : Action {
        val charm: Charm
    }

    companion object {
        /** The word a game record uses for [action]: the line, `0-3`. */
        fun word(action: Action): String = when (action) {
            is Draw -> action.line.toString()
            is UseCharm -> throw IllegalArgumentException("Charms have no record words until G-08")
        }

        /** Reads a word written by [word]. */
        fun parse(word: String): Action = Draw(Line.parse(word))
    }
}

/** One turn of a game's history: who acted, and what they did. */
data class Turn(val player: Player, val action: Action)
