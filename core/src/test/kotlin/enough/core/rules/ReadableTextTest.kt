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
    fun `characters that take part without showing are left out, each range to its ends`() {
        val ranges = listOf(
            0x00AD..0x00AD, 0x034F..0x034F, 0x061C..0x061C, 0x115F..0x1160, 0x17B4..0x17B5, 0x180B..0x180F,
            0x200B..0x200F, 0x202A..0x202E, 0x2060..0x206F, 0x2800..0x2800, 0x3164..0x3164, 0xFE00..0xFE0F,
            0xFEFF..0xFEFF, 0xFFA0..0xFFA0, 0xFFF0..0xFFF8, 0xE0000..0xE0FFF,
        )
        val left = ranges.flatten().filter { "Ga${text(it)}me".asReadableName(60) != "Game" }
        assertEquals(emptyList<String>(), left.map(Integer::toHexString))
    }

    @Test
    fun `their neighbours stay`() {
        val neighbours = listOf(
            0x00AC, 0x00AE, 0x034E, 0x0350, 0x061B, 0x115E, 0x1161, 0x17B3, 0x17B6, 0x180A, 0x1810, 0x2010, 0x2027,
            0x2030, 0x2070, 0x27FF, 0x2801, 0x3163, 0x3165, 0xFE10, 0xFF9F, 0xFFA1, 0xFFFD,
        )
        neighbours.forEach { assertEquals("Ga${text(it)}me", "Ga${text(it)}me".asReadableName(60)) }
    }

    @Test
    fun `Hebrew and Arabic keep their vowel points`() {
        val pointed = listOf("שָׁעוֹת הָעֶרֶב", "בְּרֵאשִׁ֖ית", "وَقْتُ ٱلْمَسَاءِ")
        pointed.forEach { assertEquals(it, it.asReadableName(60)) }
    }

    private fun text(codePoint: Int) = String(Character.toChars(codePoint))

    @Test
    fun `everything that can be seen stays, also when it is cut`() {
        assertEquals("שעות הערב 🎮 é", " שעות\n הערב 🎮 é ".asReadableName(60))
        assertEquals("ab", "ab🎮".asReadableName(3))
    }
}
