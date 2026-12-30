package enough.core.insights

import enough.core.CHROME
import enough.core.INSTAGRAM
import enough.core.at
import enough.core.time.DayStart
import org.junit.Assert.assertEquals
import org.junit.Test

class DayReportsTest {
    private val today = "2026-12-30"
    private val midnight = DayStart(0).windowAt(at("12:00"))

    @Test
    fun `sites are listed but not added to the total`() {
        val record = RecordBuilder()
            .used("app:$CHROME", today, "10:00", 20)
            .used("site:instagram.com", today, "10:00", 15)
            .used("section:INSTAGRAM_REELS", today, "10:00", 5)
            .used("app:$INSTAGRAM", today, "11:00", 30)
        val report = DayReports(record.build()).of(midnight)
        assertEquals(50 * 60L, report.totalSeconds)
        assertEquals(listOf(TargetTime(INSTAGRAM, 1800), TargetTime(CHROME, 1200)), report.apps)
        assertEquals(listOf(TargetTime("instagram.com", 900)), report.sites)
        assertEquals(listOf(TargetTime("INSTAGRAM_REELS", 300)), report.sections)
    }

    @Test
    fun `home screens and this app aren't counted`() {
        val record = RecordBuilder().used("app:home", today, "10:00", 20).used("app:$INSTAGRAM", today, "11:00", 5)
        val report = DayReports(record.build(), notCounted = setOf("home")).of(midnight)
        assertEquals(300, report.totalSeconds)
        assertEquals(300, report.quarters.sum())
        assertEquals(1, report.apps.size)
    }

    @Test
    fun `quarters start with the owner's day`() {
        val record = RecordBuilder().used("app:a", today, "03:10", 10).used("app:a", today, "02:50", 5).build()
        val report = DayReports(record).of(DayStart(3 * 60).windowAt(at("12:00")))
        assertEquals(96, report.quarters.size)
        assertEquals(listOf(300L, 300L), report.quarters.take(2))
        assertEquals(600, report.totalSeconds)
    }

    @Test
    fun `days on which the clock changes have fewer or more quarters`() {
        val nothing = DayReports(RecordBuilder().build())
        assertEquals(92, nothing.of(DayStart(0).windowAt(at("12:00", "2027-03-26"))).quarters.size)
        assertEquals(100, nothing.of(DayStart(0).windowAt(at("12:00", "2026-10-25"))).quarters.size)
    }

    @Test
    fun `two apps side by side don't make a quarter longer than it is`() {
        val record = RecordBuilder().used("app:a", today, "10:00", 15).used("app:b", today, "10:00", 15).build()
        val report = DayReports(record).of(midnight)
        assertEquals(900, report.quarters.max())
        assertEquals(1800, report.totalSeconds)
    }

    @Test
    fun `unlocks and blocks belong to the day they happened on`() {
        val record = RecordBuilder()
            .unlocked(today, "00:00", 2).unlocked(today, "23:45", 3).unlocked("2026-12-31", "00:00", 9)
            .blocked(today, "23:59", "app:a").blocked("2026-12-31", "00:00", "app:a")
        val report = DayReports(record.build()).of(midnight)
        assertEquals(5, report.unlocks)
        assertEquals(1, report.blocks)
    }
}
