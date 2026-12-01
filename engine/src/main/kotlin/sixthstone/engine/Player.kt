package sixthstone.engine

/** The two sides. The rules don't care which one is the person and which the computer. */
enum class Player(val symbol: Char) {
    RED('R'),
    BLUE('B');

    val opponent: Player get() = if (this == RED) BLUE else RED

    companion object {
        fun of(symbol: Char): Player =
            entries.firstOrNull { it.symbol == symbol } ?: throw IllegalArgumentException("No player '$symbol'")
    }
}
