package enough.app.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SecretBoxTest {
    private val box = testBox()

    @Test
    fun `opens what it sealed, and never seals the same way twice`() {
        val sealed = checkNotNull(box.seal("key", "https://a.example"))
        assertEquals("key", box.open(sealed, "https://a.example"))
        assertNotEquals(sealed, box.seal("key", "https://a.example"))
    }

    @Test
    fun `a key can't be used with another address`() {
        val sealed = checkNotNull(box.seal("key", "https://a.example"))
        assertNull(box.open(sealed, "https://b.example"))
    }

    @Test
    fun `damaged text doesn't open`() {
        listOf("", "%%%", "AAAA", "A".repeat(80)).forEach { assertNull(box.open(it, "https://a.example")) }
    }
}
