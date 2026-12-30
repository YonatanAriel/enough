package enough.app.ui.insights

import enough.app.preview.demoDays
import enough.core.insights.DayReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartsTest {
    private val days = demoDays()

    @Test
    fun `averages leave out today, which isn't over`() {
        assertEquals(days.subList(7, 14), days.recentDays())
    }

    @Test
    fun `the first day stands for itself`() {
        assertEquals(days.take(1), days.take(1).recentDays())
    }

    @Test
    fun `hours add up to the average day`() {
        val recent = days.recentDays()
        val expected = recent.sumOf(DayReport::totalSeconds) / recent.size.toFloat()
        assertEquals(expected, recent.hourPattern().sum() * 3600, 30f)
    }

    @Test
    fun `targets come longest first`() {
        val seconds = days.recentDays().averages(DayReport::apps).map { it.seconds }
        assertEquals(seconds.sortedDescending(), seconds)
    }

    @Test
    fun `small labels all fit and large ones make room for the picked one`() {
        assertEquals(14, placedLabels(List(14) { 10 }, picked = 13, room = 400f, gap = 4f).size)
        val large = placedLabels(List(14) { 40 }, picked = 6, room = 400f, gap = 4f)
        assertTrue(large.size in 5..8)
        assertTrue(large.any { it.index == 6 })
    }
}
