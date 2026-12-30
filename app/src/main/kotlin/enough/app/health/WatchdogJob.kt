package enough.app.health

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import enough.app.widget.HomeWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch

/** Looks after the guard every 15 minutes, the shortest interval Android allows. Also brings Sunday's summary. */
class WatchdogJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val repair: GuardRepair by lazy { AskOwner(this) }

    override fun onStartJob(params: JobParameters): Boolean {
        scope.launch {
            lookAfterGuard()
            WeeklyNotice(this@WatchdogJob, NoSummary).showIfDue()
            jobFinished(params, false)
        }
        return true
    }

    /** The next regular check comes soon enough. */
    override fun onStopJob(params: JobParameters): Boolean {
        scope.coroutineContext.cancelChildren()
        return false
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun lookAfterGuard() {
        val diagnosis = HealthCheck(this).check(TRIES)
        if (diagnosis.cause == null) StopAlert(this).clear() else repair.attempt(diagnosis.cause)
        if (diagnosis.health != GuardHealth.RUNNING) HomeWidget.blockingStopped(this)
    }

    companion object {
        private const val REGULAR = 1
        private const val SOON = 2
        private const val EVERY_MILLIS = 15 * 60 * 1000L
        private const val SOON_MILLIS = 30 * 1000L

        /** After a restart or an update Android may need several seconds to start the guard again. */
        private const val TRIES = 5

        /** Scheduling again would start the 15 minutes from the beginning, so a waiting job is left alone. */
        fun keepScheduled(context: Context) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            if (jobs.getPendingJob(REGULAR) != null) return
            jobs.schedule(job(context, REGULAR).setPeriodic(EVERY_MILLIS).setPersisted(true).build())
        }

        fun checkSoon(context: Context) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            val job = job(context, SOON).setMinimumLatency(SOON_MILLIS).setOverrideDeadline(2 * SOON_MILLIS)
            jobs.schedule(job.build())
        }

        private fun job(context: Context, id: Int) =
            JobInfo.Builder(id, ComponentName(context, WatchdogJob::class.java))
    }
}
