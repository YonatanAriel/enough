package enough.core.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenNodeTest {
    @Test
    fun `web pages are never walked`() {
        val page = FakeNode(className = "android.webkit.WebView", inside = List(10_000) { FakeNode() })
        assertEquals(2, screen(page).nearestFirst(500).count())
        assertEquals(0, page.childrenRead)
    }

    @Test
    fun `a walk ends at its limit and asks for no more than that`() {
        val long = FakeNode(inside = List(10_000) { FakeNode() })
        assertEquals(50, long.nearestFirst(50).count())
        assertEquals(49, long.childrenRead)
    }

    @Test
    fun `hidden copies are not visible`() =
        assertNull(screen(FakeNode(id = "a", isVisible = false)).visible("a"))
}
