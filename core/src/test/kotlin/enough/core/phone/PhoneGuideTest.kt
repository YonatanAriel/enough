package enough.core.phone

import enough.core.phone.PhoneSetting.ACCESSIBILITY
import enough.core.phone.PhoneSetting.AUTOSTART
import enough.core.phone.PhoneSetting.BATTERY
import enough.core.phone.PhoneSetting.LOCK_IN_RECENTS
import enough.core.phone.PhoneSetting.NEW_WINDOWS
import enough.core.phone.PhoneSetting.RESTRICTED_SETTINGS
import enough.core.phone.PhoneSetting.USAGE_ACCESS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneGuideTest {

    @Test
    fun `autostart moved out of Permissions in HyperOS 2`() {
        val old = listOf("Settings", "Apps", "Permissions", "Background autostart")
        val new = listOf("Settings", "Apps", "Background autostart")

        assertEquals(old, english(PhoneSystem.HYPEROS_1, AUTOSTART))
        assertEquals(new, english(PhoneSystem.HYPEROS_2, AUTOSTART))
        assertEquals(new, english(PhoneSystem.HYPEROS_3, AUTOSTART))
    }

    @Test
    fun `the other version's path is offered when the first doesn't fit`() {
        val other = guide(PhoneSystem.HYPEROS_3).to(AUTOSTART)?.others?.single()?.shown(inHebrew = false)
        assertEquals(english(PhoneSystem.HYPEROS_1, AUTOSTART), other)
    }

    @Test
    fun `each HyperOS version has its own battery path`() {
        assertEquals(
            listOf("Settings", "Apps", "Manage apps", "Enough", "Battery saver", "No restrictions"),
            english(PhoneSystem.HYPEROS_1, BATTERY),
        )
        assertEquals(
            listOf("Settings", "Apps", "Enough", "Battery or Battery saver", "No restrictions"),
            english(PhoneSystem.HYPEROS_2, BATTERY),
        )
        assertEquals(
            listOf("Settings", "Apps", "Manage apps", "Enough", "Power", "No restrictions"),
            english(PhoneSystem.HYPEROS_3, BATTERY),
        )
    }

    @Test
    fun `a Hebrew phone shows its own wording with English beside it`() {
        val shown = guide(PhoneSystem.HYPEROS_3).to(AUTOSTART)?.main?.shown(inHebrew = true)
        assertEquals(
            listOf("הגדרות (Settings)", "אפליקציות או יישומים (Apps)", "הפעלה אוטומטית ברקע (Background autostart)"),
            shown,
        )
    }

    @Test
    fun `a name without a known Hebrew wording stays English`() {
        val shown = guide(PhoneSystem.HYPEROS_3).to(BATTERY)?.main?.shown(inHebrew = true).orEmpty()
        assertEquals("Power", shown[4])
    }

    @Test
    fun `the search word is one that can be typed`() {
        val word = guide(PhoneSystem.HYPEROS_3).to(AUTOSTART)?.searchWord
        assertEquals("הפעלה אוטומטית ברקע", word?.typed(inHebrew = true))
        assertEquals("Background autostart", word?.typed(inHebrew = false))
    }

    @Test
    fun `systems nobody described are never called confirmed`() {
        for (system in listOf(PhoneSystem.MIUI, PhoneSystem.HYPEROS_NEWER)) {
            for (setting in PhoneSetting.entries) {
                assertEquals("$system $setting", Certainty.UNCONFIRMED, guide(system).to(setting)?.main?.certainty)
            }
        }
    }

    @Test
    fun `opening windows from the background has an older name on MIUI`() {
        assertEquals(
            listOf("App info", "Other permissions", "Open new windows while running in the background"),
            english(PhoneSystem.HYPEROS_2, NEW_WINDOWS),
        )
        val old = "Display pop-up windows while running in the background"
        assertEquals(old, english(PhoneSystem.MIUI, NEW_WINDOWS)?.last())
        assertEquals(old, guide(PhoneSystem.HYPEROS_3).to(NEW_WINDOWS)?.others?.last()?.shown(inHebrew = true)?.last())
    }

    @Test
    fun `usage access on HyperOS 1 is marked as inferred`() {
        assertEquals(Certainty.UNCONFIRMED, guide(PhoneSystem.HYPEROS_1).to(USAGE_ACCESS)?.main?.certainty)
        assertEquals(Certainty.OFFICIAL, guide(PhoneSystem.HYPEROS_2).to(USAGE_ACCESS)?.main?.certainty)
    }

    @Test
    fun `phones other than Xiaomi have no autostart, no window switch and no lock in recents`() {
        for (system in listOf(PhoneSystem.ONE_UI, PhoneSystem.GENERAL)) {
            assertNull(guide(system).to(AUTOSTART))
            assertNull(guide(system).to(LOCK_IN_RECENTS))
            assertNull(guide(system).to(NEW_WINDOWS))
        }
    }

    @Test
    fun `Samsung differs from plain Android only where it is known to`() {
        assertEquals(
            listOf("Settings", "Accessibility", "Installed apps", "Enough"),
            english(PhoneSystem.ONE_UI, ACCESSIBILITY),
        )
        assertEquals(english(PhoneSystem.GENERAL, USAGE_ACCESS), english(PhoneSystem.ONE_UI, USAGE_ACCESS))
    }

    @Test
    fun `every phone can be guided to what blocking needs`() {
        for (system in PhoneSystem.entries) {
            for (setting in listOf(ACCESSIBILITY, RESTRICTED_SETTINGS, USAGE_ACCESS, BATTERY)) {
                assertNotNull("$system $setting", guide(system).to(setting))
            }
        }
    }

    @Test
    fun `a path on one line keeps each name apart`() {
        val path = path(Certainty.OFFICIAL, SettingName("Apps"), SettingName("Power"))
        assertEquals("\u2068Apps\u2069 > \u2068Power\u2069", path.onOneLine(inHebrew = false))
    }

    private fun guide(system: PhoneSystem) = PhoneGuide(system, SettingName("Enough"))

    private fun english(system: PhoneSystem, setting: PhoneSetting) =
        guide(system).to(setting)?.main?.shown(inHebrew = false)
}
