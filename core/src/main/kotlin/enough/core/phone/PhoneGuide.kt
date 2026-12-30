package enough.core.phone

/** Knows where each setting is on this kind of phone. [app] is what the phone calls our own app. */
class PhoneGuide(private val system: PhoneSystem, app: SettingName) {
    private val general = GeneralDirections(app)
    private val samsung = SamsungDirections(app)
    private val xiaomi = XiaomiDirections(system, app)

    /** Null when this phone has no such setting, or none that anyone described. */
    fun to(setting: PhoneSetting): Directions? = when {
        system.isXiaomi -> xiaomi.to(setting)
        system == PhoneSystem.ONE_UI -> samsung.to(setting) ?: general.to(setting)
        else -> general.to(setting)
    }
}
