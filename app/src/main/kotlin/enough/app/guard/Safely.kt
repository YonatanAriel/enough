package enough.app.guard

import android.util.Log

internal const val TAG = "Guard"

/**
 * Runs [work] and carries on if it fails. An exception that nobody catches would end the whole process, and with it all
 * blocking. Returns null after a failure.
 */
internal inline fun <T> safely(what: String, work: () -> T): T? = try {
    work()
} catch (failure: RuntimeException) {
    Log.e(TAG, "$what failed", failure)
    null
}
