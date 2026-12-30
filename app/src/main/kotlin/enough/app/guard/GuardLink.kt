package enough.app.guard

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Context.RECEIVER_NOT_EXPORTED
import android.content.Intent
import android.content.IntentFilter
import android.os.Build

/** How the screens and the guard talk across processes. Only this app can send or receive these messages. */
object GuardLink {
    private const val RULES_CHANGED = "enough.app.RULES_CHANGED"
    private const val PING = "enough.app.PING"

    fun rulesChanged(context: Context) = context.sendBroadcast(message(context, RULES_CHANGED))

    /** Asks whether the guard is really running. Android's settings may say so when it isn't. */
    fun ping(context: Context, onAnswer: (isRunning: Boolean) -> Unit) {
        val answer = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = onAnswer(resultCode == Activity.RESULT_OK)
        }
        context.sendOrderedBroadcast(message(context, PING), null, answer, null, Activity.RESULT_CANCELED, null, null)
    }

    /** For the guard, which answers a ping only while it [isWorking]. Undo with [Context.unregisterReceiver]. */
    fun listen(context: Context, isWorking: () -> Boolean, onRulesChanged: () -> Unit): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when {
                    intent.action == RULES_CHANGED -> safely("rules changed", onRulesChanged)
                    isOrderedBroadcast && isWorking() -> resultCode = Activity.RESULT_OK
                }
            }
        }
        val filter = IntentFilter(RULES_CHANGED).apply { addAction(PING) }
        context.registerPrivately(receiver, filter)
        return receiver
    }

    /** Somebody is waiting for the effect, so Android should deliver this ahead of everyday messages. */
    private fun message(context: Context, action: String) =
        Intent(action).setPackage(context.packageName).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
}

/**
 * Registers a receiver that other apps can't reach. Older Android versions have no flag for that, so they get a
 * permission that only this app holds. The androidx.core library declares it under this name in every app.
 */
internal fun Context.registerPrivately(receiver: BroadcastReceiver, filter: IntentFilter) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
    } else {
        registerReceiver(receiver, filter, "$packageName.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION", null)
    }
}
