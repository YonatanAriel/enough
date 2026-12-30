package enough.app.guard.read

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import enough.core.screen.Box
import enough.core.screen.ScreenWindow
import enough.core.screen.ScreenWindow.Kind
import enough.core.screen.VisibleApps

/** Asks Android which windows are on the screen. */
class WindowReader(private val service: AccessibilityService, onOwnerAnswer: () -> Unit) {
    private val owners = OwnerNames(onOwnerAnswer)
    private val display = ScreenSize(service)
    private var windows: List<AccessibilityWindowInfo> = emptyList()

    val isNameOnItsWay: Boolean get() = owners.isNameOnItsWay

    fun millisToNextQuestion(): Long? = owners.millisToNextQuestion()

    fun remember(event: AccessibilityEvent) = owners.remember(event)

    /** Null when Android gives no usable answer. */
    fun visibleApps(): VisibleApps? {
        windows = service.windows
        owners.keepOnly(windows)
        return VisibleApps.from(windows.map(::describe), display.box())
    }

    /** The window of [app], as it was at the last look. */
    fun windowOf(app: String): AccessibilityWindowInfo? =
        windows.filter { it.isApp && !it.isInPictureInPictureMode && owners.of(it) == app }
            .maxByOrNull { it.box().height }

    fun floatingWindowOf(app: String): AccessibilityWindowInfo? =
        windows.firstOrNull { it.isApp && it.isInPictureInPictureMode && owners.of(it) == app }

    fun stop() = owners.stop()

    private fun describe(window: AccessibilityWindowInfo) = ScreenWindow(
        packageName = if (window.isApp) owners.of(window) else null,
        kind = when (window.type) {
            AccessibilityWindowInfo.TYPE_APPLICATION -> Kind.APP
            AccessibilityWindowInfo.TYPE_INPUT_METHOD -> Kind.KEYBOARD
            AccessibilityWindowInfo.TYPE_SYSTEM -> Kind.SYSTEM
            else -> Kind.OTHER
        },
        isFocused = window.isFocused,
        isActive = window.isActive,
        isFloatingVideo = window.isInPictureInPictureMode,
        box = window.box(),
    )

    private val AccessibilityWindowInfo.isApp get() = type == AccessibilityWindowInfo.TYPE_APPLICATION
}

internal fun AccessibilityWindowInfo.box(): Box = Rect().also(::getBoundsInScreen).toBox()
