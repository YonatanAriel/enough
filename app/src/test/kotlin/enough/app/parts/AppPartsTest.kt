package enough.app.parts

import android.app.Application
import android.content.pm.PackageInstaller
import android.os.Looper
import enough.app.health.GuardHealth
import enough.app.ui.contract.SaveResult
import enough.core.rules.RuleSet
import enough.core.rules.Section
import java.util.concurrent.TimeUnit.SECONDS
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class AppPartsTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val parts = AppParts(context)

    @Before
    fun comeFromStore() = shadowOf(context.packageManager)
        .setInstallSourceInfo(context.packageName, null, null, null, null, null, PackageInstaller.PACKAGE_SOURCE_STORE)

    /** The guard's answer arrives on the main thread, which is this one, so it is kept running. */
    private fun waitUntil(isDone: () -> Boolean) {
        val deadline = System.nanoTime() + SECONDS.toNanos(20)
        while (!isDone() && System.nanoTime() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
        assertTrue(isDone())
    }

    @Test
    fun `nothing is claimed before it was looked up, and one refresh finds everything`() {
        assertNull(parts.guard.health.value)
        assertNull(parts.setup.steps.value)
        assertNull(parts.insights.days.value)
        parts.refresh()
        waitUntil { listOf(parts.guard.health, parts.setup.steps, parts.insights.days).all { it.value != null } }
        assertEquals(GuardHealth.NOT_SET_UP, parts.guard.health.value)
        assertEquals("accessibility", parts.setup.steps.value?.last { it.isRequired }?.id)
        assertEquals(15, parts.insights.days.value?.size)
        assertNull(parts.connection.status.value)
    }

    @Test
    fun `after a change of the rules everything is looked up again by itself`() {
        val rules = RuleSet(sections = setOf(Section.YOUTUBE_SHORTS))
        assertEquals(SaveResult.SAVED, runBlocking { parts.rules.save(rules) })
        waitUntil { parts.guard.health.value != null }
        assertEquals(setOf(Section.YOUTUBE_SHORTS), parts.rules.current.value.sections)
    }
}
