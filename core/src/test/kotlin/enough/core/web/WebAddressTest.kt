package enough.core.web

import enough.core.rules.Section
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebAddressTest {
    private fun host(shown: String) = WebAddress.parse(shown)?.host

    @Test
    fun `reads hosts the way browsers show them`() {
        assertEquals("instagram.com", host("instagram.com"))
        assertEquals("instagram.com", host("https://www.instagram.com/reels/?x=1"))
        assertEquals("instagram.com", host("m.instagram.com/p/1"))
        assertEquals("example.com", host("http://example.com:8080/a"))
        assertEquals("example.com", host("\u200E\u202Aexample.com/\u202C "))
        assertEquals("example.com", host("EXAMPLE.com."))
        assertEquals("10.0.0.1", host("10.0.0.1/admin"))
    }

    @Test
    fun `a name before the at sign can't disguise the site`() {
        assertEquals("instagram.com", host("https://example.com@instagram.com/"))
    }

    @Test
    fun `Hebrew addresses become plain ones`() = assertEquals("xn--5dbedt4e.example", host("בדיקה.example"))

    @Test
    fun `searches and browser pages are no site`() {
        listOf(
            "", "  ", "how to stop scrolling", "instagram", "chrome://settings", "about:blank", "file:///sdcard/a.html",
            "1.5", "is it down example.com", "example.com is it down", "example.com/a or b", "example.com?\u00A0why",
        )
            .forEach { assertNull(it, host(it)) }
        assertNull(WebAddress.parse(null))
    }

    @Test
    fun `short domains keep their name`() {
        assertEquals("m.co", host("m.co"))
        assertEquals("x.com", host("www.x.com"))
        assertEquals("t.me", host("t.me/channel"))
    }

    @Test
    fun `sections are found by the first part of the path`() {
        assertEquals(Section.INSTAGRAM_REELS, WebAddress.parse("instagram.com/reels/abc")?.section)
        assertNull(WebAddress.parse("instagram.com/reel/abc")?.section)
        assertEquals(Section.YOUTUBE_SHORTS, WebAddress.parse("m.youtube.com/shorts/abc")?.section)
        assertNull(WebAddress.parse("example.com/shorts")?.section)
    }

    @Test
    fun `subdomains belong to a site, look-alikes don't`() {
        assertTrue("a.b.example.com".belongsTo("example.com"))
        assertTrue("example.com".belongsTo("example.com"))
        assertFalse("badexample.com".belongsTo("example.com"))
        assertFalse("example.com".belongsTo("a.example.com"))
    }
}
