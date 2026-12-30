package enough.app.health

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import enough.app.R
import enough.app.data.History
import enough.app.data.Stores
import enough.app.data.WeeklyWords
import enough.app.system.InstalledApps
import enough.app.system.speaking
import enough.app.ui.MainActivity
import enough.core.insights.WeeklySummary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/** The quiet summary of last week, once each Sunday. */
class WeeklyNotice(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val notices = NoticeLog(context)

    suspend fun showIfDue(now: LocalDateTime = LocalDateTime.now()) {
        val settings = Stores(context).settings
        if (!settings.weeklySummary || !isDue(now, notices.weeklySummaryOn)) return
        val history = History(context)
        history.fillGaps()
        history.weeklySummary()?.let { show(it, context.speaking(settings.language)) }
        notices.weeklySummaryOn = now.toLocalDate()
    }

    private fun show(summary: WeeklySummary, texts: Context) {
        val words = WeeklyWords(texts, InstalledApps(context)::nameOf)
        val body = words.body(summary)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, texts.getString(R.string.weekly_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_mark)
            .setContentTitle(words.title(summary))
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(ID, notification)
    }

    companion object {
        private const val CHANNEL = "weekly"
        private const val ID = 3
        private val HOURS = 9..21

        /** On Sunday from the morning until the evening. A phone that was off all day skips that week. */
        fun isDue(now: LocalDateTime, lastShown: LocalDate?): Boolean =
            now.dayOfWeek == DayOfWeek.SUNDAY && now.hour in HOURS && lastShown != now.toLocalDate()
    }
}
