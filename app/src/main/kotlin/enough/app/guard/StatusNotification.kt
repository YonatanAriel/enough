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
import enough.app.data.AppSettings
import enough.app.system.speaking
import enough.app.ui.MainActivity

/** The one silent notification. It also tells Android that the guard is doing something the owner wants. */
class StatusNotification(private val service: Service) {
    private val manager = service.getSystemService(NotificationManager::class.java)

    fun show(settings: AppSettings, isOn: Boolean) {
        val texts = service.speaking(settings.language)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, texts.getString(R.string.status_channel), NotificationManager.IMPORTANCE_MIN),
        )
        if (!settings.showStatus || !isOn) {
            service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
            return
        }
        val open = PendingIntent.getActivity(
            service, 0, Intent(service, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(service, CHANNEL)
            .setSmallIcon(R.drawable.ic_mark)
            .setContentTitle(texts.getString(R.string.status_title))
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        startForeground(notification)
    }

    private fun startForeground(notification: Notification) = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            service.startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            service.startForeground(ID, notification)
        }
    } catch (refused: IllegalStateException) {
        // Blocking works without it; Android only gives the guard a little less priority.
        Log.w("Guard", "foreground refused", refused)
        manager.notify(ID, notification)
    }

    private companion object {
        const val CHANNEL = "status"
        const val ID = 1
    }
}
