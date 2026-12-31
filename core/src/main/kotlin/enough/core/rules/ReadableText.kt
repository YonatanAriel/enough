package enough.core.rules

/**
 * Everything that takes part in a text without being seen: controls, marks that turn its direction around, spaces
 * without width, and letters made for hiding. The server leaves out the same.
 *
 * The groups don't cover them all: fillers and blanks count as letters or symbols, and variation selectors as accents.
 * Those are listed one by one, because Android and Java don't know the same names for them.
 */
private val HIDDEN = Regex(
    "[\\p{C}\\p{Zl}\\p{Zp}" +
        "\\u00AD\\u034F\\u061C\\u115F\\u1160\\u17B4\\u17B5\\u180B-\\u180F\\u200B-\\u200F\\u202A-\\u202E" +
        "\\u2060-\\u206F\\u2800\\u3164\\uFE00-\\uFE0F\\uFEFF\\uFFA0\\uFFF0-\\uFFF8\\x{E0000}-\\x{E0FFF}]",
)
private val SPACES = Regex("\\s+")

/** A name on one line, without anything that could disturb the text around it or say more than it shows. */
fun String.asReadableName(longest: Int): String =
    replace(SPACES, " ").replace(HIDDEN, "").trim().take(longest).trimEnd { it.isWhitespace() || it.isHighSurrogate() }
