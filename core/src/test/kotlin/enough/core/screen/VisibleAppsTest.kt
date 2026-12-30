package enough.core.screen

import enough.core.screen.ScreenWindow.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VisibleAppsTest {
    private fun app(name: String, focused: Boolean = false, active: Boolean = false, floating: Boolean = false) =
        ScreenWindow(name, Kind.APP, focused, active, floating)

    @Test
    fun `the focused app is in front, even if the old one is still called active`() {
        assertEquals(
            VisibleApps("home", beside = setOf("old")),
            VisibleApps.from(listOf(app("old", active = true), app("home", focused = true))),
        )
    }

    @Test
    fun `a keyboard, the shade or our cover don't replace the app`() {
        val windows = listOf(
            ScreenWindow("keyboard", Kind.KEYBOARD, isFocused = true),
            ScreenWindow("system", Kind.SYSTEM, isFocused = true),
            ScreenWindow("us", Kind.OUR_COVER, isFocused = true),
            app("a", active = true),
        )
        assertEquals(VisibleApps("a"), VisibleApps.from(windows))
    }

    @Test
    fun `a list without apps is no evidence`() {
        assertNull(VisibleApps.from(emptyList()))
        assertNull(VisibleApps.from(listOf(ScreenWindow("system", Kind.SYSTEM))))
    }

    @Test
    fun `an app that hasn't said its name replaces the one before it`() {
        val nameless = ScreenWindow(null, Kind.APP, isFocused = true)
        val visible = VisibleApps.from(listOf(nameless, app("old", active = true)))
        assertEquals(VisibleApps(front = null, beside = setOf("old"), isFrontUnknown = true), visible)
    }

    @Test
    fun `a floating video counts but isn't in front`() {
        val visible = VisibleApps.from(listOf(app("video", floating = true, active = true), app("home")))
        assertEquals(VisibleApps("home", floating = setOf("video")), visible)
    }

    @Test
    fun `both halves of a split screen are visible`() {
        assertEquals(setOf("a", "b"), VisibleApps.from(listOf(app("a", focused = true), app("b")))?.all)
    }

    @Test
    fun `only a window that fills the screen in neither direction is small`() {
        fun window(name: String, box: Box) = ScreenWindow(name, Kind.APP, box = box)
        val windows = listOf(
            window("popup", Box(100, 300, 800, 1500)),
            window("half", Box(0, 0, 1000, 990)),
            window("dialog", Box(100, 800, 900, 1200)),
            window("dialog", PHONE),
        )
        assertEquals(setOf("popup"), VisibleApps.from(windows, PHONE)?.small)
    }
}
