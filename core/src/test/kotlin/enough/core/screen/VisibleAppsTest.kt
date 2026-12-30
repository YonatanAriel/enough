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
        assertNull(VisibleApps.from(listOf(ScreenWindow(null, Kind.APP))))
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
}
