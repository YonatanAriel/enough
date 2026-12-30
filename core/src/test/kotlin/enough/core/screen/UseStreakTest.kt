package enough.core.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UseStreakTest {
    private val streak = UseStreak()
    private val every = 600_000L

    private fun see(app: String?, seconds: Int) = streak.see(app, seconds * 1000L)

    @Test
    fun `reminds after the chosen time in one app, and again after the same time`() {
        see("a", 0)
        assertEquals(every, streak.millisToNextLook(every))
        see("a", 600)
        assertTrue(streak.isDue(every))
        assertEquals(every, streak.reminded())
        assertFalse(streak.isDue(every))
        see("a", 1_200)
        assertTrue(streak.isDue(every))
        assertEquals(2 * every, streak.reminded())
    }

    @Test
    fun `a quick look elsewhere is no break, and doesn't count either`() {
        see("a", 0)
        see("b", 500)
        assertEquals(60_000L, streak.millisToNextLook(every))
        see("a", 530)
        see("a", 629)
        assertFalse(streak.isDue(every))
        see("a", 630)
        assertTrue(streak.isDue(every))
    }

    @Test
    fun `a minute elsewhere starts over`() {
        see("a", 0)
        see("b", 500)
        see("b", 560)
        see("a", 561)
        see("a", 700)
        assertFalse(streak.isDue(every))
    }

    @Test
    fun `a dark screen for a minute starts over`() {
        see("a", 0)
        see(null, 500)
        assertNull(streak.millisToNextLook(every))
        see("a", 5_000)
        assertEquals(every, streak.millisToNextLook(every))
    }

    @Test
    fun `nothing in use needs no look`() {
        see(null, 0)
        assertNull(streak.millisToNextLook(every))
        assertFalse(streak.isDue(every))
    }
}
