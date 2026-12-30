package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Browser
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/** The ways out of something that isn't allowed. */
class Exits(private val service: AccessibilityService) {
    private var lastExit = 0L

    fun goHome() = atMostEvery(HOME_PAUSE) { service.performGlobalAction(GLOBAL_ACTION_HOME) }

    fun goBack() = atMostEvery(BACK_PAUSE) { service.performGlobalAction(GLOBAL_ACTION_BACK) }

    /**
     * Opens an empty search page in the same browser. Leaving by Home instead would bring the blocked page back each
     * time the browser is opened, and make the whole browser unusable.
     */
    fun openCleanTab(browser: String) = atMostEvery(TAB_PAUSE) {
        val page = Intent(Intent.ACTION_VIEW, Uri.parse(CLEAN_PAGE))
            .setPackage(browser)
            .putExtra(Browser.EXTRA_APPLICATION_ID, service.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            service.startActivity(page)
        } catch (_: ActivityNotFoundException) {
            service.performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    /** Floating videos offer a "dismiss" action to accessibility services. */
    fun closeFloating(window: AccessibilityWindowInfo?) = atMostEvery(BACK_PAUSE) {
        val closed = window?.root?.performAction(AccessibilityNodeInfo.ACTION_DISMISS) ?: false
        Log.i("Guard", "closing floating video: $closed")
    }

    private inline fun atMostEvery(pauseMillis: Long, exit: () -> Unit) {
        val now = SystemClock.uptimeMillis()
        if (now - lastExit < pauseMillis) return
        lastExit = now
        exit()
    }

    private companion object {
        const val HOME_PAUSE = 300L
        const val BACK_PAUSE = 700L
        const val TAB_PAUSE = 1500L
        const val CLEAN_PAGE = "https://www.google.com/"
    }
}
