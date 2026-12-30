package enough.app.health

import android.content.Intent

/** One thing the phone has to allow. The setup screen shows one step at a time and ticks it when the owner returns. */
data class SetupStep(
    val id: String,
    val title: Int,
    val why: Int,
    /** The way through the phone's settings, one entry per tap, in the wording of this phone and version. */
    val path: List<String>,
    /** Other places to look when the path doesn't fit, and a word to search the settings for. */
    val alternatives: List<String>,
    val searchWord: String?,
    /** Tried in order until one opens. */
    val intents: List<Intent>,
    val state: State,
    val isRequired: Boolean,
    /** What the permission lets the app see and what it keeps. Shown, and agreed to, before the page is opened. */
    val disclosure: Int? = null,
) {
    enum class State {
        DONE,
        MISSING,

        /** The phone doesn't say, so the owner confirms it. */
        UNKNOWN,
    }
}
