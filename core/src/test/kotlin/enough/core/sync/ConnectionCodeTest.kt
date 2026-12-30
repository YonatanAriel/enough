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
        assertEquals("enough.example.dev", read("https://enough.example.dev")?.host)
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
