package enough.core.usage

import enough.core.INSTAGRAM
import enough.core.at
import enough.core.rules.Section
import enough.core.rules.Visit
import enough.core.time.DayStart
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageMeterTest {
    private val tally = UsageTally()
    private val meter = UsageMeter(tally)
    private val keys = UsageKey.of(Visit(INSTAGRAM))
    private val noon = at("12:00")

    private fun moment(time: ZonedDateTime, clockError: Long = 0) =
        Moment(time.toInstant().toEpochMilli() + clockError, time.toInstant().toEpochMilli())

    private fun used(window: ZonedDateTime = noon) = tally.during(DayStart(0).windowAt(window)).ofApp(INSTAGRAM)

    @Test
    fun `counts only while something is shown`() {
        meter.switchTo(keys, moment(noon))
        meter.switchTo(emptySet(), moment(noon.plusSeconds(90)))
        meter.switchTo(keys, moment(noon.plusSeconds(500)))
        meter.countUpTo(moment(noon.plusSeconds(510)))
        assertEquals(100, used())
    }

    @Test
    fun `time across midnight is split between the days`() {
        val late = at("23:59")
        meter.switchTo(keys, moment(late))
        meter.countUpTo(moment(late.plusSeconds(150)))
        assertEquals(60, used(late))
        assertEquals(90, used(late.plusMinutes(5)))
    }

    @Test
    fun `moving the clock doesn't change how long it was`() {
        meter.switchTo(keys, moment(noon))
        meter.countUpTo(moment(noon.plusSeconds(60), clockError = -3_600_000))
        meter.countUpTo(moment(noon.plusSeconds(120), clockError = 60_000))
        assertEquals(120, used())
    }

    @Test
    fun `the same time can be read with another start of day`() {
        val one = at("01:00")
        meter.switchTo(keys, moment(one))
        meter.countUpTo(moment(one.plusSeconds(60)))
        assertEquals(60, tally.during(DayStart(180).windowAt(at("23:00", "2026-12-29"))).ofApp(INSTAGRAM))
        assertEquals(0, tally.during(DayStart(180).windowAt(noon)).ofApp(INSTAGRAM))
    }

    @Test
    fun `filling a gap never lowers a value`() {
        val bucket = Bucket.at(noon.toInstant().toEpochMilli())
        tally.add(bucket, "app:$INSTAGRAM", 5000)
        tally.raiseTo(bucket, "app:$INSTAGRAM", 3000)
        assertEquals(5, used())
        tally.raiseTo(bucket, "app:$INSTAGRAM", 8000)
        assertEquals(8, used())
    }

    @Test
    fun `changes are handed over once`() {
        tally.add(1, "app:a", 10)
        assertEquals(mapOf(UsageTally.Slot(1, "app:a") to 10L), tally.takeChanges())
        assertTrue(tally.takeChanges().isEmpty())
    }

    @Test
    fun `a visit is time in the app, on the site and in the section`() {
        assertEquals(
            setOf("app:a", "site:instagram.com", "section:INSTAGRAM_REELS"),
            UsageKey.of(Visit("a", "instagram.com", Section.INSTAGRAM_REELS)),
        )
    }
}
