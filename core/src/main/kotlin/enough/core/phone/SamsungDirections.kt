package enough.core.phone

import enough.core.phone.Certainty.OFFICIAL

/** Where Samsung's own help pages differ from [GeneralDirections]. Null means that they don't. */
internal class SamsungDirections(private val app: SettingName) {

    fun to(setting: PhoneSetting): Directions? = when (setting) {
        PhoneSetting.ACCESSIBILITY ->
            directions(OFFICIAL, SettingNames.SETTINGS, SettingNames.ACCESSIBILITY, INSTALLED_APPS, app)
                .copy(searchWord = INSTALLED_APPS)
        PhoneSetting.BATTERY ->
            directions(OFFICIAL, SettingNames.SETTINGS, DEVICE_CARE, BATTERY, BACKGROUND_LIMITS, NEVER_SLEEPING)
                .copy(searchWord = NEVER_SLEEPING)
        else -> null
    }

    private companion object {
        val INSTALLED_APPS = SettingName("Installed apps")
        val DEVICE_CARE = SettingName("Battery and device care")
        val BATTERY = SettingName("Battery")
        val BACKGROUND_LIMITS = SettingName("Background usage limits")
        val NEVER_SLEEPING = SettingName("Never sleeping apps")
    }
}
