package enough.core.phone

/** The settings that decide whether blocking works and stays alive. */
enum class PhoneSetting {
    ACCESSIBILITY,
    RESTRICTED_SETTINGS,
    USAGE_ACCESS,
    NOTIFICATIONS,
    AUTOSTART,

    /** Whether an app that isn't in front may open a page. */
    NEW_WINDOWS,
    BATTERY,
    LOCK_IN_RECENTS,
    PAUSE_IF_UNUSED,
}
