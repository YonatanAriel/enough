package enough.app.health

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import enough.app.R
import enough.app.data.Language
import enough.app.health.setup.SettingsPages
import enough.app.system.speaking
import enough.app.ui.MainActivity

/** The loud message that blocking stopped. Its one button opens the page where it is switched on again. */
class StopAlert(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    /** False when the owner doesn't let the app show notifications. */
    fun show(cause: StopCause, language: Language): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        val texts = context.speaking(language)
        val text = texts.getString(textFor(cause))
        val channel = texts.getString(R.string.stopped_channel)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, channel, NotificationManager.IMPORTANCE_HIGH))
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_mark)
            .setCategory(Notification.CATEGORY_ERROR)
            .setContentTitle(texts.getString(R.string.stopped_title))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(opening(Intent(context, MainActivity::class.java)))
            .addAction(fix(texts.getString(R.string.stopped_fix)))
            .build()
        manager.notify(ID, notification)
        return true
    }

    fun clear() = manager.cancel(ID)

    private fun fix(label: String): Notification.Action {
        val page = SettingsPages(context).accessibility().first()
        val icon = Icon.createWithResource(context, R.drawable.ic_mark)
        return Notification.Action.Builder(icon, label, opening(page)).build()
    }

    private fun opening(intent: Intent): PendingIntent =
        PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    companion object {
        private const val CHANNEL = "stopped"
        private const val ID = 2

        /** What happened and what to do about it. The health screen says the same as the notification. */
        fun textFor(cause: StopCause): Int = when (cause) {
            StopCause.ON_BUT_SILENT -> R.string.stopped_on_but_silent
            StopCause.REMOVED -> R.string.stopped_removed
            StopCause.SWITCHED_OFF_AT_ONCE -> R.string.stopped_at_once
        }
    }
}
