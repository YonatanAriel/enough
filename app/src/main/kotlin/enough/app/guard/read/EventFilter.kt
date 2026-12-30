package enough.app.guard.read

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import enough.core.rules.RuleSet
import enough.core.web.Browsers

/**
 * Asks Android for as little as possible. Changes inside an app are reported only while a browser, or an app with a
 * switched-off section, is in front. Everything else stays silent and costs no battery.
 */
class EventFilter(private val service: AccessibilityService) {
    private var looksInside = false

    fun follow(front: String?, rules: RuleSet) {
        val shouldLook = front != null && (Browsers.isBrowser(front) || rules.activeSections.any { it.app == front })
        if (shouldLook == looksInside) return
        looksInside = shouldLook
        service.serviceInfo = service.serviceInfo.apply { eventTypes = if (shouldLook) WINDOWS or INSIDE else WINDOWS }
    }

    private companion object {
        const val WINDOWS = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_WINDOWS_CHANGED
        const val INSIDE = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or AccessibilityEvent.TYPE_VIEW_SCROLLED
    }
}
