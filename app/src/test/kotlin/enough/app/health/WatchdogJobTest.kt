package enough.app.health

import android.app.job.JobScheduler
import android.content.Context
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class WatchdogJobTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val waiting get() = context.getSystemService(JobScheduler::class.java).allPendingJobs

    @Test
    fun `the regular check comes every 15 minutes and outlives a restart`() {
        WatchdogJob.keepScheduled(context)
        val job = waiting.single()
        assertEquals(15 * 60 * 1000L, job.intervalMillis)
        assertTrue(job.isPersisted)
    }

    @Test
    fun `a restart and an update bring one early check more`() {
        StartupReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        StartupReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertEquals(2, waiting.size)
    }

    @Test
    fun `other messages are ignored`() {
        StartupReceiver().onReceive(context, Intent("something.else"))
        assertTrue(waiting.isEmpty())
    }
}
