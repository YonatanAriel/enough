package enough.core.web

import org.junit.Assert.assertEquals
import org.junit.Test

class CleanPageTest {
    @Test
    fun `a search page comes first`() =
        assertEquals("https://www.google.com/", CleanPage.outside(setOf("instagram.com", "maps.google.com")))

    @Test
    fun `a page that a rule covers is never the clean one`() {
        assertEquals("https://www.duckduckgo.com/", CleanPage.outside(setOf("google.com")))
        assertEquals("https://www.example.com/", CleanPage.outside(setOf("google.com", "duckduckgo.com", "bing.com")))
    }
}
