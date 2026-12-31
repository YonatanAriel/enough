package enough.app.guard.read

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.ApplicationInfo.FLAG_INSTALLED
import android.content.pm.ApplicationInfo.FLAG_SYSTEM
import android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
import android.content.pm.PackageInfo
import android.telecom.TelecomManager
import enough.core.screen.ProtectedApps
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Which known names are trusted on this phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33, 36], manifest = Config.NONE)
class ProtectedAppsFinderTest {
    private val context: Application = RuntimeEnvironment.getApplication()

    private fun install(name: String, flags: Int) {
        val app = ApplicationInfo().also { it.packageName = name; it.flags = flags or FLAG_INSTALLED }
        shadowOf(context.packageManager).installPackage(
            PackageInfo().also { it.packageName = name; it.applicationInfo = app },
        )
    }

    private fun isProtected(name: String) = name in ProtectedAppsFinder(context).find()

    @Test
    fun `an app that was added later can't borrow the name of a phone's own app`() {
        install("com.samsung.android.dialer", flags = 0)
        assertFalse(isProtected("com.samsung.android.dialer"))
    }

    @Test
    fun `what came with the phone stays protected, also after an update`() {
        install("com.android.settings", FLAG_SYSTEM)
        install("com.miui.securitycenter", FLAG_SYSTEM or FLAG_UPDATED_SYSTEM_APP)
        assertTrue(isProtected("com.android.settings") && isProtected("com.miui.securitycenter"))
    }

    @Test
    fun `an app that Android says nothing about stays protected`() =
        ProtectedApps.ALWAYS.forEach { assertTrue(it, isProtected(it)) }

    @Test
    fun `a clock, a phone and a safety app from the store stay protected`() {
        val fromStore = listOf(
            "com.google.android.deskclock", "com.google.android.dialer", "com.google.android.apps.safetyhub",
        )
        fromStore.forEach { install(it, flags = 0) }
        fromStore.forEach { assertTrue(it, isProtected(it)) }
    }

    @Test
    fun `the phone app that the owner chose stays protected, wherever it is from`() {
        install("com.android.dialer", flags = 0)
        shadowOf(context.getSystemService(TelecomManager::class.java)).setDefaultDialerPackage("com.android.dialer")
        assertTrue(isProtected("com.android.dialer"))
    }
}
