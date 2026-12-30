package enough.app.health.setup

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class SettingsPagesTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val pages = SettingsPages(context)

    @Test
    fun `a phone without the special pages still gets app info`() {
        for (list in listOf(pages.autostart(), pages.xiaomiBattery(), pages.usageAccess(), pages.accessibility())) {
            assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, list.single().action)
        }
    }

    @Test
    fun `a page that exists comes first and names its component`() {
        install(ACCESSIBILITY_PAGE, Settings.ACTION_ACCESSIBILITY_SETTINGS, isExported = true)
        val list = pages.accessibility()
        assertEquals(ACCESSIBILITY_PAGE, list.first().component)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, list.last().action)
    }

    @Test
    fun `a page that other apps may not open is left out`() {
        install(ACCESSIBILITY_PAGE, Settings.ACTION_ACCESSIBILITY_SETTINGS, isExported = false)
        assertEquals(1, pages.accessibility().size)
    }

    @Test
    fun `the next page is tried when one can't be opened`() {
        shadowOf(context).checkActivities(true)
        install(ACCESSIBILITY_PAGE, Settings.ACTION_ACCESSIBILITY_SETTINGS, isExported = true)
        val missing = Intent().setClassName("gone.app", "gone.app.Page")
        val existing = Intent().setComponent(ACCESSIBILITY_PAGE)

        assertTrue(context.openFirst(listOf(missing, existing)))
        assertEquals(ACCESSIBILITY_PAGE, shadowOf(context).nextStartedActivity.component)
        assertFalse(context.openFirst(listOf(missing)))
        assertNull(shadowOf(context).nextStartedActivity)
    }

    private fun install(page: ComponentName, action: String, isExported: Boolean) {
        val packages = shadowOf(context.packageManager)
        val info = ActivityInfo().apply {
            packageName = page.packageName
            name = page.className
            exported = isExported
            applicationInfo = ApplicationInfo().apply {
                packageName = page.packageName
                flags = ApplicationInfo.FLAG_SYSTEM
            }
        }
        packages.addOrUpdateActivity(info)
        packages.addIntentFilterForActivity(page, IntentFilter(action).apply { addCategory(Intent.CATEGORY_DEFAULT) })
    }

    private companion object {
        val ACCESSIBILITY_PAGE = ComponentName("com.android.settings", "com.android.settings.AccessibilitySettings")
    }
}
