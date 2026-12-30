package enough.app.sync

import android.app.job.JobParameters
import android.app.job.JobService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch

/** Android starts this when it is time to send and the phone is online. */
class SyncJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onStartJob(params: JobParameters): Boolean {
        scope.launch {
            val result = Sender(this@SyncJob).send()
            jobFinished(params, result == SendResult.TRY_LATER)
            if (result == SendResult.MORE_TO_SEND) SyncSchedule(this@SyncJob).soon()
            if (result == SendResult.STOPPED) SyncSchedule(this@SyncJob).stop()
        }
        return true
    }

    /** The connection was lost, or Android needs the time for something else. What was confirmed isn't sent again. */
    override fun onStopJob(params: JobParameters): Boolean {
        scope.coroutineContext.cancelChildren()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
