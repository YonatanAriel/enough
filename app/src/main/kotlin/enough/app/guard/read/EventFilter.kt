package enough.app.guard.read

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Asks Android for as little as possible. Changes inside an app are reported only while an app that has to be read is
 * open. Everything else stays silent and costs no battery.
 */
class EventFilter(private val service: AccessibilityService) {
    private var hearsInside = false

    fun hearInside(isNeeded: Boolean) {
        if (isNeeded == hearsInside) return
        val info = service.serviceInfo ?: return
        info.eventTypes = if (isNeeded) WINDOWS or INSIDE else WINDOWS
        service.serviceInfo = info
        hearsInside = isNeeded
    }

    private companion object {
        const val WINDOWS = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_WINDOWS_CHANGED
        const val INSIDE = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or AccessibilityEvent.TYPE_VIEW_SCROLLED
    }
}
