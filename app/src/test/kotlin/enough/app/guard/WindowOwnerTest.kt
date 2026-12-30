@file:Suppress("DEPRECATION")

package enough.app.guard

import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
import android.view.accessibility.AccessibilityEvent.TYPE_WINDOWS_CHANGED
import android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowAccessibilityWindowInfo

/** Which app a window belongs to: late answers, no answers, and wrong ones. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE, shadows = [SearchableNode::class])
@LooperMode(LooperMode.Mode.PAUSED)
class WindowOwnerTest {
    private val phone = FakePhone()

    @Before
    fun block() {
        val rule = Rule("r", "Evening", apps = setOf("test.game"), limit = DailyLimit(0))
        phone.start(RuleSet(rules = listOf(rule)))
    }

    private fun silentWindow(app: String) = phone.window(app).also { it.answerWith(null) }

    private fun AccessibilityWindowInfo.answerWith(root: AccessibilityNodeInfo?) =
        Shadow.extract<ShadowAccessibilityWindowInfo>(this).setRoot(root)

    @Test
    fun `nothing is pressed while the app in front hasn't said its name`() {
        phone.show(phone.window("test.game"))
        assertEquals(listOf(GLOBAL_ACTION_HOME), phone.pressed)
        phone.show(silentWindow("test.bank"))
        phone.pass(20_000)
        assertEquals("a window that never answers isn't the old app", 1, phone.pressed.size)
    }

    @Test
    fun `an app behind one that hasn't said its name is no reason to go home`() {
        phone.show(silentWindow("test.bank"), phone.window("test.game", focused = false))
        phone.pass(3_000)
        assertTrue(phone.pressed.isEmpty())
    }

    @Test
    fun `a blocked app that takes seconds to start is closed when it answers`() {
        val window = silentWindow("test.game")
        phone.show(window)
        repeat(40) {
            phone.event(TYPE_WINDOWS_CHANGED, "test.game")
            phone.pass(100)
        }
        assertTrue(phone.pressed.isEmpty())
        window.answerWith(phone.node("test.game"))
        phone.pass(5_000)
        assertTrue(GLOBAL_ACTION_HOME in phone.pressed)
    }

    @Test
    fun `no other app can put its name on the window of a blocked one`() {
        val window = phone.window("test.game")
        phone.event(TYPE_WINDOW_STATE_CHANGED, "test.game", window.id)
        phone.event(TYPE_WINDOW_STATE_CHANGED, "test.liar", window.id)
        phone.show(window)
        phone.pass(100)
        assertEquals(listOf(GLOBAL_ACTION_HOME), phone.pressed)
    }

    @Test
    fun `a name that came first and was wrong is corrected by the window itself`() {
        val window = phone.window("test.game")
        phone.event(TYPE_WINDOW_STATE_CHANGED, "test.liar", window.id)
        phone.event(TYPE_WINDOW_STATE_CHANGED, "test.game", window.id)
        phone.show(window)
        phone.pass(200)
        assertTrue(GLOBAL_ACTION_HOME in phone.pressed)
    }
}
