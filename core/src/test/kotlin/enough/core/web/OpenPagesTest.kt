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
        assertEquals(page, pages.see("chrome", BrowserSight.Unclear))
        assertNull(pages.see("firefox", BrowserSight.Unclear))
    }

    @Test
    fun `a new tab ends it, and so does being sent elsewhere`() {
        pages.see("chrome", page)
        assertNull(pages.see("chrome", BrowserSight.NoPage))
        assertNull(pages.see("chrome", BrowserSight.Unclear))
        pages.see("chrome", page)
        pages.forget("chrome")
        assertNull(pages.see("chrome", BrowserSight.Unclear))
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
