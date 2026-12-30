package enough.app

import android.app.job.JobScheduler
import enough.app.parts.AppParts
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowApplication

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = EnoughApplication::class, manifest = Config.NONE)
class EnoughApplicationTest {
    private val app = RuntimeEnvironment.getApplication() as EnoughApplication
    private val jobs = app.getSystemService(JobScheduler::class.java)

    @After
    fun leaveTheGuard() = ShadowApplication.setProcessName(app.packageName)

    private fun startIn(process: String) {
        ShadowApplication.setProcessName(process)
        jobs.cancelAll()
        app.onCreate()
    }

    @Test
    fun `the screens' process looks after the guard and has everything the screens need`() {
        startIn(app.packageName)
        assertTrue(jobs.allPendingJobs.isNotEmpty())
        assertTrue(app.screenParts is AppParts)
    }

    @Test
    fun `the guard's process gets nothing`() {
        startIn("${app.packageName}:guard")
        assertTrue(jobs.allPendingJobs.isEmpty())
        assertThrows(IllegalStateException::class.java) { app.screenParts }
    }
}
