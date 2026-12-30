package enough.app.health

import android.content.Context
import android.os.Looper
import android.provider.Settings
import enough.app.data.Stores
import enough.app.guard.GuardLink
import enough.core.rules.RuleSet
import java.util.concurrent.TimeUnit.SECONDS
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class HealthCheckTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun `a new phone is not set up`() {
        assertEquals(Diagnosis(GuardHealth.NOT_SET_UP), check())
    }

    @Test
    fun `a guard that is on and answers is running`() {
        switchOn()
        GuardLog(context).connected()
        GuardLink.listen(context, isWorking = { true }, onRulesChanged = {})
        assertEquals(Diagnosis(GuardHealth.RUNNING), check())
    }

    @Test
    fun `a guard that is on and silent has stopped`() {
        switchOn()
        GuardLog(context).connected()
        assertEquals(Diagnosis(GuardHealth.STOPPED, StopCause.ON_BUT_SILENT), check())
    }

    @Test
    fun `a goodbye makes it the owner's choice`() {
        GuardLog(context).connected()
        GuardLog(context).goodbye()
        assertEquals(Diagnosis(GuardHealth.OFF_BY_OWNER), check())
    }

    @Test
    fun `no goodbye makes it a stop`() {
        GuardLog(context).connected()
        assertEquals(Diagnosis(GuardHealth.STOPPED, StopCause.REMOVED), check())
    }

    @Test
    fun `a paused guard is paused`() {
        switchOn()
        GuardLog(context).connected()
        Stores(context).rules = RuleSet(paused = true)
        assertEquals(Diagnosis(GuardHealth.PAUSED), check())
    }

    @Test
    fun `the guard is found among other services, in the short spelling too`() {
        val short = EnabledServices.guard(context).flattenToShortString()
        setServices("other.app/.Service:$short")
        assertTrue(EnabledServices.hasGuard(context))
    }

    private fun switchOn() = setServices(EnabledServices.guard(context).flattenToString())

    private fun setServices(list: String) {
        Settings.Secure.putString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, list)
    }

    /** The answer arrives on the main thread, which is this one, so it is kept running until the check is done. */
    @OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)
    private fun check(): Diagnosis {
        val diagnosis: Deferred<Diagnosis> = GlobalScope.async { HealthCheck(context).check(tries = 1) }
        val deadline = System.nanoTime() + SECONDS.toNanos(20)
        while (!diagnosis.isCompleted && System.nanoTime() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
        return diagnosis.getCompleted()
    }
}
