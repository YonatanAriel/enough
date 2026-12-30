package enough.core.phone

import enough.core.phone.Certainty.OFFICIAL
import enough.core.phone.Certainty.REPORTED
import enough.core.phone.Certainty.UNCONFIRMED
import enough.core.phone.PhoneSystem.HYPEROS_1
import enough.core.phone.PhoneSystem.HYPEROS_2
import enough.core.phone.PhoneSystem.HYPEROS_3
import enough.core.phone.PhoneSystem.HYPEROS_NEWER
import enough.core.phone.PhoneSystem.MIUI

/**
 * Xiaomi, Redmi and POCO phones. MIUI is treated like HyperOS 1, which grew out of it, and versions newer than 3 like
 * 3. Both are marked as unconfirmed.
 */
internal class XiaomiDirections(private val system: PhoneSystem, private val app: SettingName) {
    private val isOldLayout = system == HYPEROS_1 || system == MIUI

    fun to(setting: PhoneSetting): Directions = when (setting) {
        PhoneSetting.ACCESSIBILITY -> accessibility()
        PhoneSetting.RESTRICTED_SETTINGS -> restrictedSettings()
        PhoneSetting.USAGE_ACCESS -> usageAccess()
        PhoneSetting.NOTIFICATIONS -> sure(REPORTED, SettingNames.APP_INFO, SettingNames.NOTIFICATIONS)
        PhoneSetting.AUTOSTART -> autostart()
        PhoneSetting.NEW_WINDOWS -> newWindows()
        PhoneSetting.BATTERY -> battery()
        PhoneSetting.LOCK_IN_RECENTS -> lockInRecents()
        PhoneSetting.PAUSE_IF_UNUSED -> sure(REPORTED, SettingNames.APP_INFO, names.PAUSE)
    }

    private fun accessibility(): Directions {
        val end = arrayOf(SettingNames.ACCESSIBILITY, SettingNames.DOWNLOADED_APPS, app)
        return sure(OFFICIAL, SettingNames.SETTINGS, names.ADDITIONAL_SETTINGS, *end).copy(
            others = listOf(path(OFFICIAL, SettingNames.SETTINGS, *end)),
            searchWord = SettingNames.ACCESSIBILITY,
        )
    }

    private fun restrictedSettings(): Directions {
        val start = SettingNames.APP_INFO
        val other = when (system) {
            HYPEROS_1, MIUI -> path(REPORTED, start, names.ALLOW_RESTRICTED)
            HYPEROS_3, HYPEROS_NEWER ->
                path(REPORTED, start, names.PERMISSIONS, SettingNames.MORE, names.ALLOW_RESTRICTED)
            else -> null
        }
        return sure(REPORTED, start, SettingNames.MORE, names.ALLOW_RESTRICTED).copy(others = listOfNotNull(other))
    }

    private fun usageAccess(): Directions {
        val end = arrayOf(names.SPECIAL_PERMISSIONS, SettingNames.USAGE_ACCESS, app)
        val old = path(UNCONFIRMED, SettingNames.SETTINGS, names.PRIVACY_PROTECTION, *end)
        val new = path(
            certaintyOf(OFFICIAL), SettingNames.SETTINGS, names.SECURITY_AND_PRIVACY, names.MORE_SECURITY, *end,
        )
        return inOrder(old, new).copy(searchWord = SettingNames.USAGE_ACCESS)
    }

    private fun autostart(): Directions {
        val old = path(
            certaintyOf(REPORTED), SettingNames.SETTINGS, names.APPS, names.PERMISSIONS, names.AUTOSTART,
        )
        val new = path(certaintyOf(OFFICIAL), SettingNames.SETTINGS, names.APPS, names.AUTOSTART)
        return inOrder(old, new).copy(searchWord = names.AUTOSTART)
    }

    /** Guides for all versions name the first way. The second one is Xiaomi's own, for HyperOS 1. */
    private fun newWindows(): Directions {
        val (name, otherName) = names.NEW_WINDOWS to names.POP_UP_WINDOWS
        val start = arrayOf(SettingNames.APP_INFO, names.OTHER_PERMISSIONS)
        if (system == MIUI) return sure(REPORTED, *start, otherName)
        val list = arrayOf(SettingNames.SETTINGS, names.PRIVACY_PROTECTION, names.OTHER_PERMISSIONS, app)
        val certainty = if (isOldLayout) REPORTED else UNCONFIRMED
        return sure(REPORTED, *start, name).copy(
            others = listOf(path(certainty, *list, name), path(certaintyOf(REPORTED), *start, otherName)),
        )
    }

    /** The long way. The short one is the padlock on the app's card. */
    private fun lockInRecents() =
        sure(REPORTED, names.SECURITY, SettingNames.GEAR, names.BOOST_SPEED, names.LOCK_APPS)

    private fun battery(): Directions = when (system) {
        HYPEROS_1, MIUI -> sure(
            REPORTED,
            SettingNames.SETTINGS, names.APPS, names.MANAGE_APPS, app, names.BATTERY_SAVER, names.NO_RESTRICTIONS,
        )
        HYPEROS_2 -> sure(
            REPORTED, SettingNames.SETTINGS, names.APPS, app, names.BATTERY_OR_SAVER, names.NO_RESTRICTIONS,
        )
        else -> sure(
            REPORTED, SettingNames.SETTINGS, names.APPS, names.MANAGE_APPS, app, names.POWER, names.NO_RESTRICTIONS,
        )
    }

    private fun inOrder(old: SettingPath, new: SettingPath) =
        if (isOldLayout) Directions(old, listOf(new)) else Directions(new, listOf(old))

    private fun sure(certainty: Certainty, vararg taps: SettingName) = Directions(path(certaintyOf(certainty), *taps))

    private fun certaintyOf(described: Certainty) =
        if (system == MIUI || system == HYPEROS_NEWER) UNCONFIRMED else described

    private companion object {
        val names = XiaomiNames
    }
}
