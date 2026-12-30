package enough.app.ui.words

import enough.app.R
import enough.core.phone.Certainty

/** How far to trust a way through the settings. Nothing to add when the maker of the phone describes it. */
val Certainty.words: Int?
    get() = when (this) {
        Certainty.OFFICIAL -> null
        Certainty.REPORTED -> R.string.path_reported
        Certainty.UNCONFIRMED -> R.string.path_unconfirmed
    }
