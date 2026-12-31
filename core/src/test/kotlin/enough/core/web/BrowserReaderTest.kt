package enough.core.web

import enough.core.screen.FakeNode
import enough.core.screen.screen
import enough.core.web.BrowserSight.Hidden
import enough.core.web.BrowserSight.NoPage
import enough.core.web.BrowserSight.Page
import enough.core.web.BrowserSight.Typing
import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserReaderTest {
    private val chrome = Browsers.find("com.android.chrome")!!
    private val firefox = Browsers.find("org.mozilla.firefox")!!

    private fun view(name: String, text: String? = null, focused: Boolean = false, hint: Boolean = false) =
        FakeNode(id = "com.android.chrome:id/$name", text = text, isFocused = focused, isShowingHint = hint)

    private fun inChrome(vararg views: FakeNode) = BrowserReader.look(chrome, screen(*views))

    private fun inFirefox(description: String) = BrowserReader.look(
        firefox,
        screen(FakeNode(inside = listOf(FakeNode(id = "ADDRESSBAR_URL_BOX", text = "", description = description)))),
    )

    private fun page(host: String, isPrivate: Boolean = false) = Page(WebAddress(host, ""), isPrivate)

    @Test
    fun `reads the address bar`() = assertEquals(page("example.com"), inChrome(view("url_bar", "example.com")))

    @Test
    fun `a search or a browser page is a page without a site`() =
        assertEquals(Page(null), inChrome(view("url_bar", "chrome://flags")))

    @Test
    fun `typing and a hidden bar say nothing`() {
        assertEquals(Typing, inChrome(view("url_bar", "exam", focused = true)))
        assertEquals(Hidden, inChrome())
    }

    @Test
    fun `a new tab and the list of tabs show no page`() {
        assertEquals(NoPage, inChrome(view("url_bar", "Search or type URL", hint = true)))
        assertEquals(NoPage, inChrome(view("search_box_text")))
        assertEquals(NoPage, inChrome(view("tab_list_recycler_view"), view("url_bar", "example.com")))
    }

    @Test
    fun `a preview over another page is the page being read`() =
        assertEquals(
            page("preview.example"),
            inChrome(view("url_bar", "example.com"), view("origin", "preview.example")),
        )

    @Test
    fun `private pages are marked`() =
        assertEquals(
            page("example.com", isPrivate = true),
            inChrome(view("url_bar", "example.com"), view("incognito_badge")),
        )

    @Test
    fun `Firefox tells the address in a description`() {
        assertEquals(page("example.com"), inFirefox("example.com. Search or enter address"))
        assertEquals(page("example.com"), inFirefox("Mr. Smith's page. example.com. Search or enter address"))
        assertEquals(page("example.com"), inFirefox("example.com. חיפוש או הזנת כתובת"))
        assertEquals(Page(null), inFirefox("Search or enter address"))
    }

    @Test
    fun `words that Firefox searched for aren't a visited site`() {
        assertEquals(page("example.com"), inFirefox(" example.com. Search or enter address"))
        assertEquals(Page(null), inFirefox(" is it down example.com. Search or enter address"))
        assertEquals(Page(null), inFirefox(" what. is. example.com. Search or enter address"))
        assertEquals(page("example.com"), inFirefox("A page with a title example.com. Search or enter address"))
    }

    @Test
    fun `a page that names itself like Firefox's address bar isn't believed`() {
        val bar = FakeNode(id = "ADDRESSBAR_URL_BOX", description = "real.example. Search or enter address")
        val pageText = FakeNode(id = "ADDRESSBAR_URL_BOX", text = "inner.example")
        val page = FakeNode("ADDRESSBAR_URL_BOX", "android.webkit.WebView", "fake.example", inside = listOf(pageText))
        val toolbar = FakeNode(inside = listOf(bar))
        assertEquals(page("real.example"), BrowserReader.look(firefox, screen(page, toolbar)))
        assertEquals(page("real.example"), BrowserReader.look(firefox, screen(toolbar, page)))
        assertEquals(Hidden, BrowserReader.look(firefox, screen(page)))
    }

    @Test
    fun `every browser is known by its package`() {
        assertEquals("com.brave.browser:id/url_bar", Browsers.find("com.brave.browser")?.run { id(barIds.first()) })
        assertEquals(null, Browsers.find("com.example"))
    }
}
