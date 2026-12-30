package enough.core.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpenPagesTest {
    private val pages = OpenPages()
    private val page = BrowserSight.Page(WebAddress("example.com", ""))

    @Test
    fun `the last page counts while the address can't be read`() {
        pages.see("chrome", page)
        assertEquals(page, pages.see("chrome", BrowserSight.Hidden))
        assertEquals(page, pages.see("chrome", BrowserSight.Typing))
        assertNull(pages.see("firefox", BrowserSight.Hidden))
    }

    @Test
    fun `a new tab ends it`() {
        pages.see("chrome", page)
        assertNull(pages.see("chrome", BrowserSight.NoPage))
        assertNull(pages.see("chrome", BrowserSight.Hidden))
    }

    @Test
    fun `typing in the tab it was sent to ends it`() {
        pages.see("chrome", page)
        pages.leave("chrome")
        assertNull(pages.see("chrome", BrowserSight.Typing))
    }

    @Test
    fun `a page that never left still counts although its address is hidden`() {
        pages.see("chrome", page)
        pages.leave("chrome")
        assertEquals(page, pages.see("chrome", BrowserSight.Hidden))
        assertEquals(page, pages.see("chrome", page))
        assertEquals(page, pages.see("chrome", BrowserSight.Typing))
    }

    @Test
    fun `private pages are kept only under a site the owner named`() {
        val named = setOf("example.com", "news.example.com")
        assertEquals(
            "a.news.example.com",
            SiteRecord.nameFor("a.news.example.com", isPrivate = false, ruleSites = named),
        )
        assertEquals("news.example.com", SiteRecord.nameFor("a.news.example.com", isPrivate = true, ruleSites = named))
        assertNull(SiteRecord.nameFor("secret.example", isPrivate = true, ruleSites = named))
    }
}
