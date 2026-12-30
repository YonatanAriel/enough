package enough.core.rules

/**
 * Everything that takes part in a text without being seen: controls, marks that turn its direction around, spaces
 * without width, and letters made for hiding. The server leaves out the same.
 */
private val HIDDEN = Regex("[\\p{C}\\p{Zl}\\p{Zp}]")
private val SPACES = Regex("\\s+")

/** A name on one line, without anything that could disturb the text around it or say more than it shows. */
fun String.asReadableName(longest: Int): String =
    replace(SPACES, " ").replace(HIDDEN, "").trim().take(longest).trimEnd { it.isWhitespace() || it.isHighSurrogate() }
