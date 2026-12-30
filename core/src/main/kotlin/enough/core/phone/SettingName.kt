package enough.core.phone

/** What a row or button is called in the phone's settings. [hebrew] is null when no source shows the Hebrew name. */
data class SettingName(val english: String, val hebrew: String? = null) {

    /** For reading: the phone's own wording, with the English name beside it. */
    fun shown(inHebrew: Boolean): String = if (inHebrew && hebrew != null) "$hebrew ($english)" else english

    /** For typing into the search box of the settings. */
    fun typed(inHebrew: Boolean): String = if (inHebrew && hebrew != null) hebrew else english
}
