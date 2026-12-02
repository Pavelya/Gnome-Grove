package sixthstone.engine

/** Everything a player can do on their turn: draw one free line, or use one charm. */
sealed interface Action {
    /** Draws [line] in the mover's colour. */
    data class Draw(val line: Line) : Action

    /**
     * Uses a charm instead of drawing a line ("Charms" in docs/start-here.md). The mover must hold
     * the charm, and using it spends it. Every charm but [Firefly] ends the turn.
     */
    sealed interface UseCharm : Action {
        val charm: Charm
    }

    /** Erases one of the mover's own lines; the path is free again. */
    data class Snip(val line: Line) : UseCharm {
        override val charm: Charm get() = Charm.SNIP
    }

    /** Marks the lines that still win (the solver's [CharmSolver.fireflyLines]). Doesn't end the turn. */
    data object Firefly : UseCharm {
        override val charm: Charm get() = Charm.FIREFLY
    }

    /** Moves any drawn line [from] to the free path [to]. It keeps its owner, and its fog. */
    data class Gnome(val from: Line, val to: Line) : UseCharm {
        override val charm: Charm get() = Charm.GNOME
    }

    /** One of the mover's own lines becomes the opponent's. */
    data class Magpie(val line: Line) : UseCharm {
        override val charm: Charm get() = Charm.MAGPIE
    }

    /** Puts a pebble on the free path [line]. */
    data class Pebble(val line: Line) : UseCharm {
        override val charm: Charm get() = Charm.PEBBLE
    }

    /** Skips the mover's turn. Once per game for each side. */
    data object Snooze : UseCharm {
        override val charm: Charm get() = Charm.SNOOZE
    }

    /** The opponent draws two lines on their next turn, and can't use a charm during it. */
    data object TwinSpin : UseCharm {
        override val charm: Charm get() = Charm.TWIN_SPIN
    }

    companion object {
        /**
         * The word a game record uses for [action]: the line for a drawn line (`0-3`), the charm's
         * word for a charm, with its target after a colon (`snip:0-3`, `gnome:0-3>1-2`, `snooze`).
         */
        fun word(action: Action): String = when (action) {
            is Draw -> action.line.toString()
            is Snip -> "${action.charm.text}:${action.line}"
            is Gnome -> "${action.charm.text}:${action.from}>${action.to}"
            is Magpie -> "${action.charm.text}:${action.line}"
            is Pebble -> "${action.charm.text}:${action.line}"
            Firefly, Snooze, TwinSpin -> (action as UseCharm).charm.text
        }

        /** Reads a word written by [word]. */
        fun parse(word: String): Action {
            val name = word.substringBefore(':')
            val charm = Charm.entries.firstOrNull { it.text == name } ?: return Draw(Line.parse(word))
            val target = if (':' in word) word.substringAfter(':') else null
            fun line(): Line = Line.parse(target ?: throw IllegalArgumentException("'$word' needs a line"))
            val action = when (charm) {
                Charm.SNIP -> Snip(line())
                Charm.GNOME -> {
                    val parts = target?.split('>').orEmpty()
                    require(parts.size == 2) { "A gnome moves one line to another: 'gnome:0-1>2-3', not '$word'" }
                    Gnome(Line.parse(parts[0]), Line.parse(parts[1]))
                }
                Charm.MAGPIE -> Magpie(line())
                Charm.PEBBLE -> Pebble(line())
                Charm.FIREFLY -> Firefly
                Charm.SNOOZE -> Snooze
                Charm.TWIN_SPIN -> TwinSpin
            }
            require(word == word(action)) { "Bad action '$word'" }
            return action
        }
    }
}

/** One turn of a game's history: who acted, and what they did. */
data class Turn(val player: Player, val action: Action)
