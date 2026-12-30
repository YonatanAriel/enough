package enough.app.ui.dayline

import enough.core.rules.BlockedHours
import enough.core.time.DayStart
import enough.core.time.DayWindow
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DayPictureTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private val everyDay = DayOfWeek.entries.toSet()
    private val tuesday = window(9)

    private fun window(day: Int, month: Int = 3): DayWindow =
        DayStart(4 * 60).windowAt(ZonedDateTime.of(2027, month, day, 12, 0, 0, 0, zone))

    @Test
    fun `a night block shows at both ends of the day`() {
        val spans = blockedSpans(listOf(BlockedHours(everyDay, 22 * 60, 7 * 60)), tuesday)
        assertEquals(listOf(Span(0, 180), Span(1080, 1440)), spans)
    }

    @Test
    fun `a block belongs to the days it starts on`() {
        val spans = blockedSpans(listOf(BlockedHours(setOf(DayOfWeek.TUESDAY), 22 * 60, 7 * 60)), tuesday)
        assertEquals(listOf(Span(1080, 1440)), spans)
    }

    @Test
    fun `overlapping blocks become one`() {
        val spans = blockedSpans(listOf(BlockedHours(everyDay, 540, 660), BlockedHours(everyDay, 600, 720)), tuesday)
        assertEquals(listOf(Span(300, 480)), spans)
    }

    @Test
    fun `a block for the whole day fills the line`() {
        assertEquals(listOf(Span(0, 1440)), blockedSpans(listOf(BlockedHours(everyDay, 0, 0)), tuesday))
    }

    @Test
    fun `clock hours stay true on the day the clock moves`() {
        val shortDay = window(25)
        val spans = blockedSpans(listOf(BlockedHours(everyDay, 22 * 60, 7 * 60)), shortDay)
        assertEquals(23 * 60, shortDay.minutes())
        assertEquals(Span(1080, 1380), spans.last())
    }

    @Test
    fun `labels keep away from the start and the end`() {
        assertEquals(listOf(0, 360, 720, 1080), hourLabels(0, 1440).map { it.at })
        assertEquals(listOf(240, 720, 1080, 0), hourLabels(240, 1440).map { it.minuteOfDay })
    }

    private fun DayWindow.minutes() = Duration.between(start, end).toMinutes().toInt()
}
