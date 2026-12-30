package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/** The door through which Android tells us what is on the screen. All the work is in [Guard]. */
class GuardService : AccessibilityService() {
    private var guard: Guard? = null

    override fun onServiceConnected() {
        guard?.stop()
        guard = Guard(this).also(Guard::start)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        guard?.onEvent(event)
    }

    override fun onInterrupt() = Unit

    /** Android says goodbye only when the owner switches the service off. A killed service hears nothing. */
    override fun onUnbind(intent: Intent?): Boolean {
        guard?.stop()
        guard = null
        return false
    }
}
