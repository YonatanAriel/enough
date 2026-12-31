package enough.core.sync

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ConnectionCodeTest {
    private val key = "k".repeat(43)

    private fun code(json: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(json.encodeToByteArray())
    private fun read(url: String, key: String = this.key) = ConnectionCode.read(code("""{"url":"$url","key":"$key"}"""))

    @Test
    fun `reads what the server shows`() {
        assertEquals(Connection("https://enough.example.dev", key), read("https://enough.example.dev/"))
    }

    @Test
    fun `the address is shown whole, with everything that decides who gets the data`() {
        assertEquals("enough.example.dev", read("https://enough.example.dev/")?.address)
        assertEquals("shared.example:8443/someone/else", read("HTTPS://shared.example:8443/someone/else/")?.address)
    }

    @Test
    fun `nothing in an address can hide or turn around the rest of it`() {
        val address = read("https://a.example/\u202Eelpmaxe.b\u2069\u05D0")?.address
        assertEquals("a.example/%E2%80%AEelpmaxe.b%E2%81%A9%D7%90", address)
    }

    @Test
    fun `line breaks and padding from copying don't matter`() {
        val json = """{"url":"https://a.example","key":"$key"}"""
        val padded = Base64.getUrlEncoder().encodeToString(json.encodeToByteArray())
        assertEquals("https://a.example", ConnectionCode.read(" " + padded.chunked(20).joinToString("\n"))?.url)
    }

    @Test
    fun `only plain https addresses are accepted`() {
        val refused = listOf(
            "http://a.example", "ftp://a.example", "a.example", "https://", "https://user@a.example",
            "https://user:pass@a.example", "https://a.example?x=1", "https://a.example#x", "https://a b", "file:///etc",
        )
        refused.forEach { assertNull(it, read(it)) }
    }

    @Test
    fun `a key that could break a request is refused`() {
        val refused = listOf("", "short", "k".repeat(20) + "\\r\\nX: 1", "k".repeat(600))
        refused.forEach { assertNull(read("https://a.example", it)) }
    }

    @Test
    fun `anything else is refused quietly`() {
        listOf("", "%%%", "aGVsbG8", code("[]"), code("""{"url":"https://a.example"}"""), "a".repeat(10_000)).forEach {
            assertNull(ConnectionCode.read(it))
        }
    }

    @Test
    fun `the key isn't shown when a connection is printed`() {
        assertFalse(Connection("https://a.example", key).toString().contains(key))
    }
}
