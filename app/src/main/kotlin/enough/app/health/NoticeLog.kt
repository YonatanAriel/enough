package enough.app.health

import android.content.Context
import java.time.LocalDate

/** Remembers which messages were shown, so none comes too often. Used only by the screens' process. */
class NoticeLog(context: Context) {
    private val saved = context.getSharedPreferences("notices", Context.MODE_PRIVATE)

    var stopAlertAt: Long?
        get() = saved.getLong(STOP_ALERT, 0).takeIf { it > 0 }
        set(value) = saved.edit().putLong(STOP_ALERT, value ?: 0).apply()

    var weeklySummaryOn: LocalDate?
        get() = saved.getString(WEEKLY_SUMMARY, null)?.let(LocalDate::parse)
        set(value) = saved.edit().putString(WEEKLY_SUMMARY, value?.toString()).apply()

    private companion object {
        const val STOP_ALERT = "stop_alert_at"
        const val WEEKLY_SUMMARY = "weekly_summary_on"
    }
}
