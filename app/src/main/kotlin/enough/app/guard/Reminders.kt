package enough.app.guard

import android.os.SystemClock
import enough.app.guard.cover.Pill
import enough.core.screen.Upcoming
import enough.core.screen.UseStreak
import enough.core.screen.WarningMemo

/** The friendly words before anything closes: one minute left, and a long time without a break. */
class Reminders(private val pill: Pill) {
    private val streak = UseStreak()
    private val memo = WarningMemo()

    fun warn(upcoming: Upcoming, book: Rulebook) {
        if (!book.settings.warnBeforeLimit) return
        val rule = upcoming.ruleToWarnAbout() ?: return
        if (memo.shouldWarn(rule.id, SystemClock.elapsedRealtime())) pill.show(book.text.warning(rule), vibrate = true)
    }

    /** [app] is the one in front, or null when nothing that counts is. Returns when to look again. */
    fun nudge(app: String?, book: Rulebook): Long? {
        streak.see(app, SystemClock.elapsedRealtime())
        val everyMillis = (book.settings.nudgeMinutes?.takeIf { it > 0 } ?: return null) * MINUTE_MILLIS
        if (app != null && streak.isDue(everyMillis)) {
            pill.show(book.text.noBreak(app, (streak.reminded() / MINUTE_MILLIS).toInt()))
        }
        return streak.millisToNextLook(everyMillis)
    }

    private companion object {
        const val MINUTE_MILLIS = 60_000L
    }
}
