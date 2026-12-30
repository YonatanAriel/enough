package enough.app.ui.editor

import enough.app.ui.dayline.Span
import enough.core.rules.BlockedHours
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Test

class DayScaleTest {
    private val scale = DayScale(width = 980f, inset = 10f, dayStart = 240)
    private val night = BlockedHours(DayOfWeek.entries.toSet(), 22 * 60, 7 * 60)

    @Test
    fun `places are rounded to a quarter of an hour`() {
        assertEquals(240, scale.minuteAt(12f, HoursEnd.START))
        assertEquals(255, scale.minuteAt(19f, HoursEnd.START))
    }

    @Test
    fun `an end pulled to the right edge is the start of the next day`() {
        assertEquals(240, scale.minuteAt(2000f, HoursEnd.END))
        assertEquals(970f, scale.xOfEnd(240))
    }

    @Test
    fun `a start can't be pulled over the right edge`() {
        assertEquals(225, scale.minuteAt(2000f, HoursEnd.START))
    }

    @Test
    fun `the nearer end is the one that is pulled`() {
        assertEquals(HoursEnd.END, nearestEnd(night, scale, 100f))
        assertEquals(HoursEnd.START, nearestEnd(night, scale, 800f))
    }

    @Test
    fun `hours over the start of the day are drawn in two pieces`() {
        assertEquals(listOf(Span(0, 180), Span(1080, 1440)), night.spansFrom(240))
        assertEquals(listOf(Span(60, 120)), night.copy(startMinute = 300, endMinute = 360).spansFrom(240))
    }
}
