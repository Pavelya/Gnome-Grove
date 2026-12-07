package sixthstone.engine

/**
 * One daily puzzle ("The daily puzzle" in docs/start-here.md): a position, the side to move, and
 * the one action that wins. [PuzzleChecker] says what makes a position a puzzle.
 *
 * Its text form is one line, with fields that hold nothing left out:
 *
 *     points=6 move=R red=0-1,0-2,3-4 blue=1-2,2-5,3-5 pebbles=4-5 charm=snip answer=snip:0-1
 *
 * - `points`: the board, 5 to 7 points.
 * - `move`: the side to move, `R` or `B`. Red drew first, so the side to move is red when both
 *   sides have drawn as many lines, and blue when blue has drawn one fewer.
 * - `red`, `blue`: each side's lines. `pebbles`: lines under a pebble.
 * - `charm`: the charm the side to move holds, if any. The other side holds none.
 * - `answer`: the winning action, as a game record writes it: a line (`0-3`) or a charm use
 *   (`snip:0-3`, `gnome:0-3>1-2`, `twin-spin`).
 */
data class Puzzle(
    val points: Int,
    val toMove: Player,
    /** Lines already drawn, by owner. */
    val lines: Map<Player, List<Line>>,
    val pebbles: List<Line> = emptyList(),
    /** The charm the side to move holds, or null. */
    val charm: Charm? = null,
    val answer: Action,
) {
    fun lines(player: Player): List<Line> = lines[player].orEmpty()

    /** The game this puzzle starts: the side to move moves first, holding [charm]. */
    val settings: GameSettings
        get() = GameSettings(
            points = points,
            first = toMove,
            lines = lines,
            pebbles = pebbles,
            charms = if (charm == null) emptyMap() else mapOf(toMove to listOf(charm)),
        )

    fun start(): GameState = settings.newGame()

    fun toText(): String = buildString {
        append("points=$points move=${toMove.symbol}")
        fun field(name: String, values: List<Any>) {
            if (values.isNotEmpty()) append(" $name=${values.joinToString(",")}")
        }
        field("red", lines(Player.RED))
        field("blue", lines(Player.BLUE))
        field("pebbles", pebbles)
        if (charm != null) append(" charm=${charm.text}")
        append(" answer=${Action.word(answer)}")
    }

    override fun toString(): String = toText()

    companion object {
        /** Where [load] finds the list, beside this class. */
        const val LIST_RESOURCE = "puzzles.txt"

        /** Reads one puzzle written by [toText]. */
        fun parse(text: String): Puzzle {
            val fields = text.trim().split(Regex("\\s+")).associate { word ->
                val parts = word.split('=', limit = 2)
                require(parts.size == 2) { "Bad field '$word' in: $text" }
                parts[0] to parts[1]
            }
            val known = setOf("points", "move", "red", "blue", "pebbles", "charm", "answer")
            require(known.containsAll(fields.keys)) { "Unknown field in: $text" }
            fun field(name: String): String = fields[name] ?: throw IllegalArgumentException("No '$name' in: $text")
            fun lines(name: String): List<Line> = fields[name]?.split(',')?.map(Line::parse).orEmpty()
            return Puzzle(
                points = field("points").toInt(),
                toMove = Player.of(field("move").single()),
                lines = Player.entries.associateWith { lines(it.name.lowercase()) }.filterValues { it.isNotEmpty() },
                pebbles = lines("pebbles"),
                charm = fields["charm"]?.let(Charm::parse),
                answer = Action.parse(field("answer")),
            ).also { require(it.toText() == text.trim()) { "Not in the usual form: $text" } }
        }

        /** Reads a list: one puzzle per line, in order. Empty lines and lines starting with `#` are skipped. */
        fun parseList(text: String): List<Puzzle> =
            text.lines().map(String::trim).filter { it.isNotEmpty() && !it.startsWith("#") }.map(::parse)

        /** The daily puzzle list shipped with the engine, in its fixed order. */
        fun load(): List<Puzzle> {
            val text = Puzzle::class.java.getResource(LIST_RESOURCE)?.readText()
                ?: throw IllegalStateException("No $LIST_RESOURCE beside ${Puzzle::class.qualifiedName}")
            return parseList(text)
        }
    }
}
