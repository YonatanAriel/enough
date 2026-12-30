package enough.app.guard.read

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import enough.core.screen.ScreenWindow
import enough.core.screen.ScreenWindow.Kind
import enough.core.screen.VisibleApps

/** Asks Android which windows are on the screen. */
class WindowReader(private val service: AccessibilityService) {
    /** Which app owns a window. Events say so for free; asking an app that is just starting can take long. */
    private val owners = LinkedHashMap<Int, String>()
    private var windows: List<AccessibilityWindowInfo> = emptyList()

    fun remember(event: AccessibilityEvent) {
        val owner = event.packageName?.toString() ?: return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || event.windowId < 0) return
        owners[event.windowId] = owner
        if (owners.size > MAX_OWNERS) owners.remove(owners.keys.first())
    }

    /** Null when Android gives no usable answer. */
    fun visibleApps(): VisibleApps? {
        windows = service.windows
        return VisibleApps.from(windows.map(::describe))
    }

    fun rootOf(app: String): AccessibilityNodeInfo? =
        windows.firstOrNull { !it.isInPictureInPictureMode && it.isApp && ownerOf(it) == app }?.root

    fun floatingWindowOf(app: String): AccessibilityWindowInfo? =
        windows.firstOrNull { it.isInPictureInPictureMode && it.isApp && ownerOf(it) == app }

    private fun describe(window: AccessibilityWindowInfo) = ScreenWindow(
        packageName = if (window.isApp) ownerOf(window) else null,
        kind = when (window.type) {
            AccessibilityWindowInfo.TYPE_APPLICATION -> Kind.APP
            AccessibilityWindowInfo.TYPE_INPUT_METHOD -> Kind.KEYBOARD
            AccessibilityWindowInfo.TYPE_SYSTEM -> Kind.SYSTEM
            else -> Kind.OTHER
        },
        isFocused = window.isFocused,
        isActive = window.isActive,
        isFloatingVideo = window.isInPictureInPictureMode,
    )

    private fun ownerOf(window: AccessibilityWindowInfo): String? =
        owners[window.id] ?: window.root?.packageName?.toString()?.also { owners[window.id] = it }

    private val AccessibilityWindowInfo.isApp get() = type == AccessibilityWindowInfo.TYPE_APPLICATION

    private companion object {
        const val MAX_OWNERS = 64
    }
}
