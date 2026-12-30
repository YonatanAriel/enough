package enough.app.health.setup

import enough.app.R
import enough.core.phone.PhoneSystem

/** The words of each step. Steps keep their [id] forever, because the owner's own ticks are saved under it. */
internal enum class StepText(val id: String, val title: Int, private val why: Int, private val whyOnXiaomi: Int = why) {
    FIRST_TRY("first_try", R.string.setup_first_try_title, R.string.setup_first_try_why),
    RESTRICTED("restricted", R.string.setup_restricted_title, R.string.setup_restricted_why),
    ACCESSIBILITY(
        "accessibility",
        R.string.setup_accessibility_title,
        R.string.setup_accessibility_why,
        R.string.setup_accessibility_why_xiaomi,
    ),
    USAGE_ACCESS("usage", R.string.setup_usage_title, R.string.setup_usage_why),
    NOTIFICATIONS("notifications", R.string.setup_notifications_title, R.string.setup_notifications_why),
    AUTOSTART("autostart", R.string.setup_autostart_title, R.string.setup_autostart_why),
    NEW_WINDOWS("new_windows", R.string.setup_new_windows_title, R.string.setup_new_windows_why),
    BATTERY("battery", R.string.setup_battery_title, R.string.setup_battery_why),
    LOCK("lock", R.string.setup_lock_title, R.string.setup_lock_why),
    PAUSE("pause", R.string.setup_pause_title, R.string.setup_pause_why);

    fun why(system: PhoneSystem): Int = if (system.isXiaomi) whyOnXiaomi else why
}
