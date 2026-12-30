package enough.app.guard

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager

/** Knows whether somebody can be looking at the screen, and when the clock was changed. */
class ScreenWatch(private val context: Context, private val onChange: () -> Unit, private val onOff: () -> Unit) {
    private val power = context.getSystemService(PowerManager::class.java)
    private val keyguard = context.getSystemService(KeyguardManager::class.java)

    val isInUse: Boolean get() = power.isInteractive && !keyguard.isKeyguardLocked

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) safely("screen off", onOff)
            safely("screen changed", onChange)
        }
    }

    fun start() = context.registerPrivately(
        receiver,
        IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        },
    )

    fun stop() = context.unregisterReceiver(receiver)
}
