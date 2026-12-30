package enough.core.screen

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnceTest {
    @Test
    fun `tapping a closed app again and again is one block`() {
        val streak = BlockStreak()
        assertTrue(streak.isNew("a", 0))
        (1..10).forEach { assertFalse(streak.isNew("a", it * 20_000L)) }
        assertTrue(streak.isNew("b", 200_000))
        assertTrue(streak.isNew("a", 231_000))
    }

    @Test
    fun `each rule warns for itself, and once`() {
        val memo = WarningMemo()
        assertTrue(memo.shouldWarn("evening", 0))
        assertFalse(memo.shouldWarn("evening", 30_000))
        assertTrue(memo.shouldWarn("news", 30_000))
        assertTrue("the limit was raised meanwhile", memo.shouldWarn("evening", 300_000))
    }
}
