package enough.core.phone

import enough.core.phone.Certainty.OFFICIAL
import enough.core.phone.Certainty.REPORTED
import enough.core.phone.PhoneSetting.ACCESSIBILITY
import enough.core.phone.PhoneSetting.AUTOSTART
import enough.core.phone.PhoneSetting.BATTERY
import enough.core.phone.PhoneSetting.LOCK_IN_RECENTS
import enough.core.phone.PhoneSetting.NEW_WINDOWS
import enough.core.phone.PhoneSetting.NOTIFICATIONS
import enough.core.phone.PhoneSetting.PAUSE_IF_UNUSED
import enough.core.phone.PhoneSetting.RESTRICTED_SETTINGS
import enough.core.phone.PhoneSetting.USAGE_ACCESS

/** Android as Google makes it. Also the best guess for makers whose settings nobody described to us. */
internal class GeneralDirections(private val app: SettingName) {

    fun to(setting: PhoneSetting): Directions? = when (setting) {
        ACCESSIBILITY -> directions(REPORTED, names.SETTINGS, names.ACCESSIBILITY, names.DOWNLOADED_APPS, app)
            .copy(searchWord = names.ACCESSIBILITY)
        RESTRICTED_SETTINGS -> directions(OFFICIAL, names.SETTINGS, names.APPS, app, names.MORE, names.ALLOW_RESTRICTED)
        USAGE_ACCESS -> directions(OFFICIAL, names.SETTINGS, names.APPS, names.SPECIAL_ACCESS, names.USAGE_ACCESS, app)
            .copy(searchWord = names.USAGE_ACCESS)
        NOTIFICATIONS -> directions(OFFICIAL, names.SETTINGS, names.NOTIFICATIONS, APP_NOTIFICATIONS, app)
        BATTERY -> directions(OFFICIAL, names.SETTINGS, names.APPS, app, BATTERY_USAGE, BACKGROUND_USAGE)
        PAUSE_IF_UNUSED -> directions(OFFICIAL, names.SETTINGS, names.APPS, app, UNUSED_APPS, PAUSE)
        AUTOSTART, NEW_WINDOWS, LOCK_IN_RECENTS -> null
    }

    private companion object {
        val names = SettingNames
        val APP_NOTIFICATIONS = SettingName("App notifications", "התראות מאפליקציות")
        val BATTERY_USAGE = SettingName("App battery usage")
        val BACKGROUND_USAGE = SettingName("Allow background usage")
        val UNUSED_APPS = SettingName("Unused app settings", "הגדרות של אפליקציות שמזמן לא השתמשת בהן")
        val PAUSE = SettingName("Pause app activity if unused", "השהיית הפעילות באפליקציה אם אין בה שימוש")
    }
}

internal fun directions(certainty: Certainty, vararg taps: SettingName) = Directions(path(certainty, *taps))

internal fun path(certainty: Certainty, vararg taps: SettingName) = SettingPath(taps.asList(), certainty)
