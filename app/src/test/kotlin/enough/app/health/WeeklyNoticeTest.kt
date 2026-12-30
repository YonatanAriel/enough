package enough.app.health

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyNoticeTest {
    private val sunday = LocalDate.of(2026, 3, 1)

    @Test
    fun `due once on Sunday`() {
        assertTrue(WeeklyNotice.isDue(sunday.atTime(9, 5), lastShown = null))
        assertTrue(WeeklyNotice.isDue(sunday.atTime(9, 5), lastShown = sunday.minusWeeks(1)))
        assertFalse(WeeklyNotice.isDue(sunday.atTime(9, 20), lastShown = sunday))
    }

    @Test
    fun `not at night`() {
        assertFalse(WeeklyNotice.isDue(sunday.atTime(8, 59), lastShown = null))
        assertTrue(WeeklyNotice.isDue(sunday.atTime(21, 59), lastShown = null))
        assertFalse(WeeklyNotice.isDue(sunday.atTime(22, 0), lastShown = null))
    }

    @Test
    fun `not on other days`() {
        for (day in 1L..6L) assertFalse(WeeklyNotice.isDue(noonAfter(day), lastShown = null))
    }

    private fun noonAfter(days: Long): LocalDateTime = sunday.plusDays(days).atTime(12, 0)
}
