package enough.core.phone

/** A way through the phone's settings, one name per tap. */
data class SettingPath(val taps: List<SettingName>, val certainty: Certainty) {

    fun shown(inHebrew: Boolean): List<String> = taps.map { it.shown(inHebrew) }

    /** The whole way on one line. Each name is isolated, so Hebrew and English don't scramble each other. */
    fun onOneLine(inHebrew: Boolean): String = shown(inHebrew).joinToString(" > ") { "$ISOLATE$it$END_ISOLATE" }

    private companion object {
        const val ISOLATE = '\u2068'
        const val END_ISOLATE = '\u2069'
    }
}

/** How sure we are that a path fits this phone. */
enum class Certainty {
    /** The maker of the phone or of Android describes it. */
    OFFICIAL,

    /** A guide, or someone with a similar phone, describes it. */
    REPORTED,

    /** Taken from a nearby version. Nobody described it for this one. */
    UNCONFIRMED,
}

/** Where to look first, where to look next, and what to search the settings for. */
data class Directions(
    val main: SettingPath,
    val others: List<SettingPath> = emptyList(),
    val searchWord: SettingName? = null,
)
