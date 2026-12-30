package enough.app.health

import android.content.Intent
import enough.app.R
import enough.core.phone.Certainty

/** What is told about a permission that sees a lot, before its page is opened. The names are saved, so they stay. */
enum class Disclosure(val text: Int) {
    ACCESSIBILITY(R.string.setup_accessibility_disclosure),
    USAGE_ACCESS(R.string.setup_usage_disclosure),
}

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
    /** Tried in order until one opens. Empty when no page can be opened and the path is all there is. */
    val intents: List<Intent>,
    val state: State,
    val isRequired: Boolean,
    /** Whether [path] is described for this very system or only for a similar one. */
    val certainty: Certainty = Certainty.UNCONFIRMED,
    /** What the permission lets the app see and what it keeps. Null once it was agreed to. */
    val disclosure: Disclosure? = null,
) {
    enum class State {
        DONE,
        MISSING,

        /** The phone doesn't say, so the owner confirms it. */
        UNKNOWN,
    }
}
