package sixthstone.engine

/**
 * The seven charms ("Charms" in docs/start-here.md), with the word game records use for each.
 * A player can hold them ([GameState.charmsInHand]); what each one does arrives in G-08.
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
