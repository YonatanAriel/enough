package enough.app.sync

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context

/** Decides when [SyncJob] runs. Does nothing while no server is connected. */
class SyncSchedule(private val context: Context) {
    private val jobs = context.getSystemService(JobScheduler::class.java)

    fun start() {
        keep()
        soon()
    }

    /**
     * Makes sure the regular job is waiting. It survives a restart, but not when the owner stops the app in Android's
     * settings. Scheduling again would start the half hour from the beginning, so a waiting job is left alone.
     */
    fun keep() {
        if (!ConnectionStore(context).exists || jobs.getPendingJob(REGULAR) != null) return
        jobs.schedule(job(REGULAR).setPeriodic(EVERY_MILLIS).setPersisted(true).build())
    }

    /** For a change of the rules. Waits a moment, so that several changes in a row are sent together. */
    fun soon() {
        if (!ConnectionStore(context).exists) return
        jobs.schedule(job(SOON).setMinimumLatency(SOON_MILLIS).setPersisted(true).build())
    }

    fun stop() {
        jobs.cancel(REGULAR)
        jobs.cancel(SOON)
    }

    /** After a failure Android waits twice as long each time, from one minute up to five hours. */
    private fun job(id: Int) = JobInfo.Builder(id, ComponentName(context, SyncJob::class.java))
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        .setBackoffCriteria(FIRST_WAIT_MILLIS, JobInfo.BACKOFF_POLICY_EXPONENTIAL)

    private companion object {
        const val REGULAR = 101
        const val SOON = 102
        const val EVERY_MILLIS = 30 * 60 * 1000L
        const val SOON_MILLIS = 10 * 1000L
        const val FIRST_WAIT_MILLIS = 60 * 1000L
    }
}
