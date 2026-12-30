package enough.app.health

import enough.app.data.AppSettings
import java.time.LocalTime

/** When a stopped guard is worth a loud message. One that is held back at night comes in the morning. */
object AlertRules {
    private val NIGHT_START = LocalTime.of(22, 0)
    private val NIGHT_END = LocalTime.of(7, 0)
    private const val REPEAT_MILLIS = 6 * 60 * 60 * 1000L

    fun allows(settings: AppSettings, time: LocalTime): Boolean {
        val isNight = time >= NIGHT_START || time < NIGHT_END
        return settings.alertWhenStopped && !(settings.quietAlertsAtNight && isNight)
    }

    /** [shownAt] is the last alert about this same stop. */
    fun isDue(cause: StopCause, now: Long, shownAt: Long?): Boolean = when {
        shownAt == null -> true
        // It may have been the owner after all, so saying it once is enough.
        cause == StopCause.SWITCHED_OFF_AT_ONCE -> false
        else -> now - shownAt !in 0 until REPEAT_MILLIS
    }
}
