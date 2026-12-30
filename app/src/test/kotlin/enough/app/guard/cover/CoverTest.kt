package enough.app.guard.cover

import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import enough.app.guard.FakePhone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29, 36], manifest = Config.NONE)
@LooperMode(LooperMode.Mode.PAUSED)
class CoverTest {
    private val phone = FakePhone()
    private val cover = Cover(phone.service)

    @Test
    fun `Back closes it, also on a phone used by touch, where nothing has the focus`() {
        val view = shown()
        (view as ViewGroup).descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        view.clearFocus()
        assertNull(view.findFocus())
        view.press(KeyEvent.ACTION_DOWN)
        assertEquals(listOf("EnoughCover"), phone.overlays())
        view.press(KeyEvent.ACTION_UP)
        assertTrue(phone.overlays().isEmpty())
    }

    @Test
    fun `it leaves by itself, so it can never trap anybody`() {
        shown()
        phone.pass(8_100)
        assertTrue(phone.overlays().isEmpty())
    }

    private fun shown(): View {
        cover.show("test.game", CoverContent("a", "b", "c", "d", "e", View.LAYOUT_DIRECTION_RTL), ruleId = "r")
        phone.settle()
        return phone.overlayViews().single()
    }

    private fun View.press(action: Int) = dispatchKeyEvent(KeyEvent(action, KeyEvent.KEYCODE_BACK))
}
