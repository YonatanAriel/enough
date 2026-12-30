package enough.core.usage

/** One line of Android's own diary. [app] and [activity] say which screen it is about, when it is about one. */
data class PhoneEvent(val atMillis: Long, val kind: Kind, val app: String = "", val activity: String? = null) {

    enum class Kind {
        RESUMED,
        PAUSED,
        STOPPED,

        /** The screen went dark. */
        SCREEN_OFF,
        LOCKED,
        UNLOCKED,
        SHUT_DOWN,
        STARTED_UP,

        /** Says only that the phone was on at that moment. */
        OTHER,
    }

    val isScreenSaver: Boolean get() = activity?.endsWith(".service.dreams.DreamActivity") == true
}
