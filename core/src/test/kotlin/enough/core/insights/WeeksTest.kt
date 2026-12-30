package enough.core.insights

import enough.core.at
import enough.core.time.DayStart
import enough.core.usage.Bucket
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeksTest {
    private val midnight = DayStart(0)
    private val longAgo = Bucket.at(at("12:00", "2026-11-01").toInstant().toEpochMilli())

    private fun compare(record: RecordBuilder, now: String = "12:00", countingSince: Long? = longAgo) =
        WeekComparison.of(DayReports(record.build()), TwoWeeks.at(at(now), midnight), at(now), countingSince)

    @Test
    fun `the last days end with today`() {
        val days = midnight.lastDays(14, at("12:00"))
        assertEquals(14, days.size)
        assertEquals(at("00:00"), days.last().start)
        assertEquals(at("00:00", "2026-12-17"), days.first().start)
    }

    @Test
    fun `weeks start on Sunday`() {
        val weeks = TwoWeeks.at(at("12:00"), midnight)
        assertEquals(at("00:00", "2026-12-27"), weeks.thisWeek.first().start)
        assertEquals(4, weeks.thisWeek.size)
        assertEquals(at("00:00", "2026-12-20"), weeks.lastWeek.first().start)
        assertEquals(7, weeks.lastWeek.size)
    }

    @Test
    fun `on Sunday the week has one day, and before the owner's day starts it is still Saturday`() {
        assertEquals(1, TwoWeeks.at(at("12:00", "2026-12-27"), midnight).thisWeek.size)
        val beforeStart = TwoWeeks.at(at("02:00", "2026-12-27"), DayStart(180))
        assertEquals(7, beforeStart.thisWeek.size)
        assertEquals(DayOfWeek.SATURDAY, beforeStart.thisWeek.last().weekday)
    }

    @Test
    fun `a week in which the start of the day moved has no holes`() {
        val moved = DayStart(0).movedTo(23 * 60, at("22:00", "2026-12-28"))
        val weeks = TwoWeeks.at(at("12:00"), moved)
        val days = weeks.lastWeek + weeks.thisWeek
        assertTrue(days.zipWithNext().all { (one, next) -> one.end == next.start })
    }

    @Test
    fun `only the same part of last week is compared`() {
        val record = RecordBuilder()
            .used("app:a", "2026-12-21", "10:00", 100)
            .used("app:a", "2026-12-23", "11:00", 60)
            .used("app:a", "2026-12-23", "13:00", 60)
            .used("app:a", "2026-12-25", "10:00", 500)
            .used("app:a", "2026-12-28", "10:00", 80)
        val week = compare(record)
        assertEquals(160 * 60L, week.lastWeekSecondsSoFar)
        assertEquals(80 * 60L, week.thisWeekSeconds)
        assertEquals(-50, week.changePercent)
    }

    @Test
    fun `nothing is compared before both weeks were counted from the start`() {
        val record = RecordBuilder().used("app:a", "2026-12-21", "10:00", 100).used("app:a", "2026-12-28", "10:00", 80)
        assertNull(compare(record, countingSince = null).changePercent)
        val monday = Bucket.at(at("10:00", "2026-12-21").toInstant().toEpochMilli())
        assertNull(compare(record, countingSince = monday).changePercent)
        assertNull(compare(RecordBuilder().used("app:a", "2026-12-28", "10:00", 80)).changePercent)
    }

    @Test
    fun `hours are averaged over the days with any use`() {
        val used = report(28, "a" to 60)
        val pattern = HourPattern.of(listOf(used, report(29, "a" to 20), report(30)))
        assertEquals(2, pattern.days)
        assertEquals(24, pattern.secondsByHour.size)
        assertEquals(40 * 60L, pattern.secondsByHour[12])
        assertEquals(0L, pattern.secondsByHour[11])
        assertEquals(0, HourPattern.of(emptyList()).days)
    }
}
