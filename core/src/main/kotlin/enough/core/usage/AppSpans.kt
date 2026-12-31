package enough.core.usage

import enough.core.usage.PhoneEvent.Kind

/** A stretch of time during which [app] was in front. */
data class AppSpan(val app: String, val fromMillis: Long, val untilMillis: Long)

/**
 * Works out which app was in front, and when, from Android's diary. Events must come in order of time.
 *
 * One app is in front at a time, so the next one closes the last even when its end was never written down. An end that
 * has to be guessed is never more than [LONGEST_GUESS] away.
 */
class AppSpans {
    private data class Activity(val app: String, val name: String?)
    private data class Front(val activity: Activity, val since: Long)

    private val spans = ArrayList<AppSpan>()
    private val awaitingStop = HashSet<Activity>()
    private var front: Front? = null
    private var lastSignOfLife = Long.MIN_VALUE

    /** The app that was opened last, unless it has left the front since. */
    val appInFront: String? get() = front?.activity?.app

    fun add(event: PhoneEvent) {
        val activity = Activity(event.app, event.activity)
        when (event.kind) {
            Kind.RESUMED -> {
                closeByGuess(event.atMillis)
                if (!event.isScreenSaver) front = Front(activity, event.atMillis)
            }
            Kind.PAUSED -> {
                awaitingStop += activity
                if (front?.activity == activity) close(event.atMillis)
            }
            Kind.STOPPED -> stop(activity, event.atMillis)
            Kind.SCREEN_OFF, Kind.LOCKED, Kind.SHUT_DOWN -> close(event.atMillis)
            Kind.STARTED_UP -> closeByGuess(lastSignOfLife)
            Kind.UNLOCKED, Kind.OTHER -> Unit
        }
        lastSignOfLife = event.atMillis
    }

    /** All spans up to [nowMillis]. The app now in front is included. */
    fun until(nowMillis: Long): List<AppSpan> = spans + listOfNotNull(front?.guessedUntil(nowMillis))

    /**
     * A screen that was paused and opened again reports "stopped" for its older copy a moment later. Only a stop
     * without a pause before it means that the pause was lost.
     */
    private fun stop(activity: Activity, atMillis: Long) {
        val isOlderCopy = awaitingStop.remove(activity)
        if (!isOlderCopy && front?.activity == activity) close(atMillis)
    }

    private fun close(atMillis: Long) {
        front?.let { spans += AppSpan(it.activity.app, it.since, atMillis) }
        front = null
    }

    private fun closeByGuess(atMillis: Long) {
        front?.let { spans += it.guessedUntil(atMillis) }
        front = null
    }

    private fun Front.guessedUntil(atMillis: Long) =
        AppSpan(activity.app, since, minOf(atMillis, since + LONGEST_GUESS))

    companion object {
        const val LONGEST_GUESS = 4 * 60 * 60 * 1000L
    }
}
