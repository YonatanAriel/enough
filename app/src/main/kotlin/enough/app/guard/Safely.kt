package enough.app.guard

import android.util.Log

internal const val TAG = "Guard"

/** For finding faults. Says which apps are open, so it stays silent until a developer asks for it through adb. */
internal inline fun trace(message: () -> String) {
    if (Faults.isDeveloperBuild && Log.isLoggable(TAG, Log.VERBOSE)) Log.v(TAG, message())
}

/**
 * Runs [work] and carries on if it fails. An exception that nobody catches would end the whole process, and with it all
 * blocking. Returns null after a failure.
 */
internal inline fun <T> safely(what: String, work: () -> T): T? = try {
    work()
} catch (failure: RuntimeException) {
    Faults.log(what, failure)
    null
}
