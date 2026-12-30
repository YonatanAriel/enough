package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import enough.app.health.HealthWatch

/** The door through which Android tells us what is on the screen. All the work is in [Guard]. */
class GuardService : AccessibilityService() {
    private var guard: Guard? = null

    override fun onServiceConnected() {
        stopGuard()
        guard = safely("connect") { Guard(this).also(Guard::start) }
        safely("note the start") { HealthWatch.guardConnected(this) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        safely("event") { guard?.onEvent(event) }
    }

    override fun onInterrupt() = Unit

    /**
     * Android unbound the service, most often because the owner switched it off. A killed service hears nothing. This
     * alone proves nothing, so [enough.app.health.HealthCheck] also reads the list of services that are switched on.
     */
    override fun onUnbind(intent: Intent?): Boolean {
        safely("note the goodbye") { HealthWatch.guardSaidGoodbye(this) }
        stopGuard()
        return false
    }

    override fun onDestroy() {
        stopGuard()
        super.onDestroy()
    }

    private fun stopGuard() {
        guard?.stop()
        guard = null
    }
}
