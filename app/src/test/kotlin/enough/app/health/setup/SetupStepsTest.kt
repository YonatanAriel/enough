package enough.app.health.setup

import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageInstaller
import android.content.res.Resources
import android.provider.Settings
import enough.app.health.Disclosure
import enough.app.health.EnabledServices
import enough.app.health.SetupStep
import enough.app.health.SetupStep.State
import enough.core.phone.Certainty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class SetupStepsTest {
    private val app = RuntimeEnvironment.getApplication()
    private val context: Context = TextlessContext(app)

    @Test
    fun `an app from a store goes straight to the switch`() {
        installedFrom(PackageInstaller.PACKAGE_SOURCE_STORE)
        assertEquals(listOf("accessibility", "usage", "notifications", "battery", "pause"), steps().map { it.id })
        assertEquals(Disclosure.ACCESSIBILITY, steps().first().disclosure)
        assertEquals(Disclosure.USAGE_ACCESS, step("usage").disclosure)
    }

    @Test
    fun `a downloaded app first goes through the refusal`() {
        installedFrom(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
        val steps = steps().take(3)
        assertEquals(listOf("first_try", "restricted", "accessibility"), steps.map { it.id })
        assertEquals(listOf(Disclosure.ACCESSIBILITY, null, Disclosure.ACCESSIBILITY), steps.map { it.disclosure })
    }

    @Test
    fun `switching the guard on ticks the whole detour`() {
        installedFrom(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
        assertEquals(listOf(State.UNKNOWN, State.UNKNOWN, State.MISSING), steps().take(3).map { it.state })
        val guard = EnabledServices.guard(app).flattenToString()
        Settings.Secure.putString(app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, guard)
        assertTrue(steps().take(3).all { it.state == State.DONE })
    }

    @Test
    fun `a Xiaomi phone also needs autostart and the padlock`() {
        installedFrom(PackageInstaller.PACKAGE_SOURCE_STORE)
        useXiaomi("OS3.0.1.0.TEST")
        val ids = listOf("accessibility", "usage", "notifications", "autostart", "battery", "lock", "pause")
        assertEquals(ids, steps().map { it.id })
        assertEquals(Certainty.OFFICIAL, step("autostart").certainty)
    }

    @Test
    fun `what a Xiaomi phone doesn't say stays unknown`() {
        installedFrom(PackageInstaller.PACKAGE_SOURCE_STORE)
        useXiaomi("OS2.0.1.0.TEST")
        assertEquals(State.UNKNOWN, step("battery").state)
        assertEquals(State.UNKNOWN, step("lock").state)
    }

    @Test
    @Config(qualifiers = "iw")
    fun `names of settings follow the phone's language`() {
        installedFrom(PackageInstaller.PACKAGE_SOURCE_STORE)
        assertEquals("הגדרות (Settings)", step("accessibility").path.first())
        assertEquals("נגישות", step("accessibility").searchWord)
    }

    @Test
    @Config(sdk = [29])
    fun `an old phone has no refusal and no pausing of unused apps`() {
        assertEquals(listOf("accessibility", "usage", "notifications", "battery"), steps().map { it.id })
    }

    private fun steps(): List<SetupStep> = SetupSteps(context).all()

    private fun step(id: String): SetupStep = steps().first { it.id == id }

    private fun installedFrom(source: Int) {
        shadowOf(app.packageManager).setInstallSourceInfo(app.packageName, null, null, null, null, null, source)
    }

    private fun useXiaomi(build: String) {
        ShadowBuild.setManufacturer("Xiaomi")
        ShadowBuild.setVersionIncremental(build)
    }

    /** These tests are about steps, not words, so every text is simply its number. */
    @Suppress("DEPRECATION")
    private class TextlessContext(base: Context) : ContextWrapper(base) {
        private val real = base.resources
        private val numbers = object : Resources(base.assets, real.displayMetrics, real.configuration) {
            override fun getText(id: Int): CharSequence = id.toString()
        }

        override fun getResources(): Resources = numbers
    }
}
