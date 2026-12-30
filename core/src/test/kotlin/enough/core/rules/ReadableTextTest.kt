package enough.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class ReadableTextTest {
    @Test
    fun `what can't be seen is left out`() {
        val hidden = listOf("\u200B", "\u200E", "\u202E", "\u2066", "\uFEFF", "\u00AD", "\u2028", "\u2029", "\u0000")
        hidden.forEach { assertEquals("Late evening", "Late$it evening".asReadableName(60)) }
    }

    @Test
    fun `letters made for hiding a message are left out`() {
        val tags = "ignore".map { String(Character.toChars(0xE0000 + it.code)) }.joinToString("")
        assertEquals("Game", "Ga${tags}me".asReadableName(60))
    }

    @Test
    fun `everything that can be seen stays, also when it is cut`() {
        assertEquals("שעות הערב 🎮 é", " שעות\n הערב 🎮 é ".asReadableName(60))
        assertEquals("ab", "ab🎮".asReadableName(3))
    }
}
