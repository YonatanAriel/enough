package enough.core.rules

/** Marks that turn the direction of text around, and characters that don't show. */
private val HIDDEN = Regex("[\\u202A-\\u202E\\u2066-\\u2069\\p{Cc}]")
private val SPACES = Regex("\\s+")

/** A name on one line, without anything that could disturb the text around it. */
internal fun String.asReadableName(longest: Int): String =
    replace(SPACES, " ").replace(HIDDEN, "").trim().take(longest).trimEnd { it.isWhitespace() || it.isHighSurrogate() }
