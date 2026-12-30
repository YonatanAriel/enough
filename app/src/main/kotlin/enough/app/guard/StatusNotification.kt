package enough.app.guard

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import enough.app.R
import enough.app.ui.MainActivity

/** The one silent notification. It also tells Android that the guard is in use, so it is stopped last. */
class StatusNotification(private val service: Service) {
    private val manager = service.getSystemService(NotificationManager::class.java)
    private var shown: String? = null

    val isShown: Boolean get() = shown != null

    fun createChannel(name: String) = manager.createNotificationChannel(
        NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_MIN),
    )

    /** Call as often as you like: the notification changes only when [title] does. */
    fun show(title: String) {
        if (title == shown) return
        val isFirst = shown == null
        shown = title
        if (isFirst) startForeground(notification(title)) else manager.notify(ID, notification(title))
    }

    fun hide() {
        shown = null
        service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
        manager.cancel(ID)
    }

    private fun notification(title: String): Notification {
        val open = PendingIntent.getActivity(
            service, 0, Intent(service, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(service, CHANNEL)
            .setSmallIcon(R.drawable.ic_mark)
            .setContentTitle(title)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    /** Blocking works without it; Android only gives the guard a little less priority. */
    private fun startForeground(notification: Notification) = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            service.startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            service.startForeground(ID, notification)
        }
    } catch (refused: IllegalStateException) {
        Log.w(TAG, "foreground refused", refused)
        manager.notify(ID, notification)
    } catch (refused: SecurityException) {
        Log.w(TAG, "foreground refused", refused)
        manager.notify(ID, notification)
    }

    private companion object {
        const val CHANNEL = "status"
        const val ID = 1
    }
}
