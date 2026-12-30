package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Browser
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/** The ways out of something that isn't allowed. When to use which is decided elsewhere. */
class Exits(private val service: AccessibilityService) {
    private val worker = Worker("exits")

    fun goHome() {
        service.performGlobalAction(GLOBAL_ACTION_HOME)
    }

    fun goBack() {
        service.performGlobalAction(GLOBAL_ACTION_BACK)
    }

    /**
     * Opens an empty search page in the same browser. Leaving by Home instead would bring the blocked page back each
     * time the browser is opened, and make the whole browser unusable. The name of this app comes along because
     * browsers reuse the last tab opened under the same name, so clean tabs don't pile up.
     */
    fun openCleanTab(browser: String) = start(
        Intent(Intent.ACTION_VIEW, Uri.parse(CLEAN_PAGE))
            .setPackage(browser)
            .putExtra(Browser.EXTRA_APPLICATION_ID, service.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    /** Opens the app at its first screen, without the part that was open. */
    fun restart(app: String) = start(
        service.packageManager.getLaunchIntentForPackage(app)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )

    /**
     * Android gives the top element of every floating video a "dismiss" action, meant for people who can't drag it
     * away. Asking for it can take long while the video starts, so it happens away from the main thread.
     */
    fun closeFloating(window: AccessibilityWindowInfo) = worker.run("close floating video") {
        val isClosed = window.root?.performAction(AccessibilityNodeInfo.ACTION_DISMISS) ?: false
        Log.i(TAG, "floating video dismissed: $isClosed")
    }

    fun stop() = worker.stop()

    private fun start(intent: Intent?) = try {
        if (intent != null) service.startActivity(intent) else goHome()
    } catch (_: ActivityNotFoundException) {
        goHome()
    }

    private companion object {
        const val CLEAN_PAGE = "https://www.google.com/"
    }
}
