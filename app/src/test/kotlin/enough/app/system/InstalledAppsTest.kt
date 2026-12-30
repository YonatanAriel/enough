package enough.app.system

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class InstalledAppsTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val packages = shadowOf(context.packageManager)
    private val apps = InstalledApps(context)

    private fun installHome(name: String, isSystem: Boolean) {
        val app = ApplicationInfo().apply {
            packageName = name
            flags = if (isSystem) ApplicationInfo.FLAG_SYSTEM else 0
        }
        val activity = ActivityInfo().apply {
            packageName = name
            this.name = "$name.Main"
            applicationInfo = app
        }
        packages.addOrUpdateActivity(activity)
        val filter = IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        packages.addIntentFilterForActivity(ComponentName(name, "$name.Main"), filter)
    }

    @Suppress("DEPRECATION")
    private fun choose(name: String) {
        val filter = IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        val chosen = ComponentName(name, "$name.Main")
        context.packageManager.addPreferredActivity(filter, IntentFilter.MATCH_CATEGORY_EMPTY, arrayOf(chosen), chosen)
    }

    @Test
    fun `an app can't make itself a home screen by saying so`() {
        installHome("test.home", isSystem = true)
        installHome("com.android.settings", isSystem = true)
        installHome("test.pretender", isSystem = false)
        choose("test.home")
        assertEquals(setOf("test.home"), apps.homeScreens())
    }

    @Test
    fun `a home screen that the owner installed and chose counts`() {
        installHome("test.home", isSystem = true)
        installHome("test.chosen", isSystem = false)
        choose("test.chosen")
        assertEquals(setOf("test.home", "test.chosen"), apps.homeScreens())
    }

    @Test
    fun `hidden characters in an app's name go no further`() {
        fun install(name: String, label: String) = packages.installPackage(
            PackageInfo().apply {
                packageName = name
                applicationInfo = ApplicationInfo().apply { packageName = name; nonLocalizedLabel = label }
            },
        )
        install("test.game", "Ga\u200Bme\u202E 2")
        install("test.nameless", "\u200B\u200B")
        assertEquals("Game 2", apps.nameOf("test.game"))
        assertEquals("test.nameless", apps.nameOf("test.nameless"))
    }
}
