@file:Suppress("DEPRECATION")

package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.graphics.Rect
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import enough.app.data.Stores
import enough.core.rules.RuleSet
import java.time.Duration
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowAccessibilityRecord
import org.robolectric.shadows.ShadowAccessibilityWindowInfo
import org.robolectric.shadows.ShadowWindowManagerImpl

const val HOME_SCREEN = "test.home"

class TestService : AccessibilityService() {
    override fun attachBaseContext(base: Context) = super.attachBaseContext(FakeResourcesContext(base))
    override fun getSystemService(name: String): Any? {
        val isInflater = name == Context.LAYOUT_INFLATER_SERVICE
        return if (isInflater) baseContext.getSystemService(name) else super.getSystemService(name)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) = Unit
    override fun onInterrupt() = Unit
}

/** A phone whose windows the test arranges by hand. */
class FakePhone {
    val service: TestService = Robolectric.buildService(TestService::class.java).create().get()
    val guard = Guard(service)
    private var lastId = 0

    fun start(rules: RuleSet) {
        shadowOf(service.getSystemService(KeyguardManager::class.java)).setKeyguardLocked(false)
        Stores(service).rules = rules
        guard.start()
        settle()
    }

    fun window(
        app: String,
        focused: Boolean = true,
        floating: Boolean = false,
        bounds: Rect = Rect(0, 0, 320, 470),
        root: AccessibilityNodeInfo = node(app),
    ): AccessibilityWindowInfo = AccessibilityWindowInfo.obtain().also { window ->
        root.packageName = app
        Shadow.extract<ShadowAccessibilityWindowInfo>(window).apply {
            setId(++lastId)
            setType(AccessibilityWindowInfo.TYPE_APPLICATION)
            setFocused(focused)
            setPictureInPicture(floating)
            setBoundsInScreen(bounds)
            setRoot(root)
        }
    }

    fun show(vararg windows: AccessibilityWindowInfo) {
        shadowOf(service).setWindows(windows.toList())
        guard.onEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
        settle()
    }

    /** Something changed inside [app]. */
    fun event(type: Int, app: String, window: Int = -1) = guard.onEvent(
        AccessibilityEvent.obtain(type).apply {
            packageName = app
            Shadow.extract<ShadowAccessibilityRecord>(this).setWindowId(window)
        },
    )

    /** [patience] is real time. Little of it only means that some answers are a tick late, as on a busy phone. */
    fun pass(millis: Long, patience: Long = 8) {
        repeat((millis / 50).toInt()) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            settle(patience)
        }
    }

    /** Lets the threads beside the main one finish what they were asked. */
    fun settle(patience: Long = 8) = repeat(3) {
        Thread.sleep(patience)
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** Waits for what another thread is about to write. Returns null when it doesn't come within ten seconds. */
    fun <T : Any> soon(read: () -> T?): T? = generateSequence { settle() }.take(400).firstNotNullOfOrNull { read() }

    /** One sound of the kind [usage] plays, and nothing else. */
    fun sound(usage: Int) {
        val attributes = AudioAttributes.Builder().setUsage(usage).build()
        val audio = service.getSystemService(AudioManager::class.java)
        shadowOf(audio).setActivePlaybackConfigurationsFor(listOf(attributes), true)
    }

    val pressed: List<Int> get() = shadowOf(service).globalActionsPerformed

    fun overlays(): List<String> =
        overlayViews().map { (it.layoutParams as WindowManager.LayoutParams).title.toString() }

    fun overlayViews(): List<View> =
        Shadow.extract<ShadowWindowManagerImpl>(service.getSystemService(WindowManager::class.java)).views

    fun node(app: String, id: String? = null, bounds: Rect = Rect(0, 0, 320, 470)): AccessibilityNodeInfo =
        AccessibilityNodeInfo.obtain().apply {
            packageName = app
            viewIdResourceName = id
            setBoundsInScreen(bounds)
            isVisibleToUser = true
        }
}
