package sixthstone.engine

/**
 * A whole game as settings plus the actions taken, which replays to exactly the same position.
 * Its text form is one line, for logs and for sending games around. Fields with nothing in them
 * are left out:
 *
 *     sim/1 points=6 first=R seed=42 red=0-1 blue=2-3 pebbles=4-5 fog=2-3 red-charms=snip | 0-2 1-3
 */
data class GameRecord(val settings: GameSettings, val actions: List<Action>) {

    fun start(): GameState = settings.newGame()

    /** The position after every action. */
    fun replay(): GameState = actions.fold(start()) { state, action -> state.apply(action).state }

    fun toText(): String = buildString {
        append("$FORMAT points=${settings.points} first=${settings.first.symbol} seed=${settings.seed}")
        fun field(name: String, values: List<Any>) {
            if (values.isNotEmpty()) append(" $name=${values.joinToString(",")}")
        }
        for (player in Player.entries) field(player.key, settings.lines(player))
        field("pebbles", settings.pebbles)
        field("fog", settings.fogged)
        for (player in Player.entries) field("${player.key}-charms", settings.charms(player).map { it.text })
        append(" |")
        for (action in actions) append(' ').append(Action.word(action))
    }

    companion object {
        const val FORMAT = "sim/1"

        /** The game a finished or unfinished [state] was played from [settings]. */
        fun of(settings: GameSettings, state: GameState): GameRecord = GameRecord(settings, state.history.map { it.action })

        fun parse(text: String): GameRecord {
            val (head, body) = text.split('|', limit = 2).let { it[0].trim() to it.getOrElse(1) { "" }.trim() }
            val words = head.split(Regex("\\s+"))
            require(words.firstOrNull() == FORMAT) { "Not a $FORMAT record: $text" }
            val fields = words.drop(1).associate { word ->
                val parts = word.split('=', limit = 2)
                require(parts.size == 2) { "Bad field '$word' in: $text" }
                parts[0] to parts[1]
            }
            fun list(name: String): List<String> = fields[name]?.split(',')?.filter { it.isNotEmpty() }.orEmpty()
            fun field(name: String): String = fields[name] ?: throw IllegalArgumentException("No '$name' in: $text")
            val settings = GameSettings(
                points = field("points").toInt(),
                first = Player.of(field("first").single()),
                seed = field("seed").toLong(),
                lines = Player.entries.associateWith { p -> list(p.key).map(Line::parse) }.filterValues { it.isNotEmpty() },
                pebbles = list("pebbles").map(Line::parse),
                fogged = list("fog").map(Line::parse),
                charms = Player.entries.associateWith { p -> list("${p.key}-charms").map(Charm::parse) }.filterValues { it.isNotEmpty() },
            )
            val actions = if (body.isEmpty()) emptyList() else body.split(Regex("\\s+")).map(Action::parse)
            return GameRecord(settings, actions)
        }

        private val Player.key: String get() = name.lowercase()
    }
}
