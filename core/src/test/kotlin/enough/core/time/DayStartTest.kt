package enough.core.time

import enough.core.at
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DayStartTest {
    private val threeAm = DayStart(3 * 60)

    @Test
    fun `before the start hour it is still yesterday`() {
        val window = threeAm.windowAt(at("02:59"))
        assertEquals(at("03:00", "2026-12-29"), window.start)
        assertEquals(DayOfWeek.TUESDAY, window.weekday)
    }

    @Test
    fun `the start hour belongs to the new day`() {
        assertEquals(at("03:00"), threeAm.windowAt(at("03:00")).start)
    }

    @Test
    fun `a day is 23 or 25 hours long when the clock changes`() {
        val midnight = DayStart(0)
        val spring = midnight.windowAt(at("12:00", "2027-03-26"))
        val autumn = midnight.windowAt(at("12:00", "2026-10-25"))
        assertEquals(Duration.ofHours(23), Duration.between(spring.start, spring.end))
        assertEquals(Duration.ofHours(25), Duration.between(autumn.start, autumn.end))
    }

    @Test
    fun `a start hour that the clock skips moves to the next real minute`() {
        val window = DayStart(2 * 60 + 30).windowAt(at("12:00", "2027-03-26"))
        assertEquals(at("03:30", "2027-03-26"), window.start)
    }

    @Test
    fun `the day follows local time on a trip`() {
        val sofia = ZoneId.of("Europe/Sofia")
        val sameMoment = at("03:30").withZoneSameInstant(ZoneId.of("Europe/Warsaw"))
        assertEquals(at("03:00", "2026-12-29", ZoneId.of("Europe/Warsaw")), threeAm.windowAt(sameMoment).start)
        assertEquals(at("03:00", zone = sofia), threeAm.windowAt(at("03:30", zone = sofia)).start)
    }

    @Test
    fun `a short gap makes today longer`() {
        val moved = DayStart(0).movedTo(3 * 60, at("22:00"))
        val today = moved.windowAt(at("23:00"))
        assertEquals(at("00:00"), today.start)
        assertEquals(at("03:00", "2026-12-31"), today.end)
        assertEquals(at("03:00", "2026-12-31"), moved.windowAt(at("03:00", "2026-12-31")).start)
    }

    @Test
    fun `a long gap becomes a day of its own`() {
        val moved = DayStart(0).movedTo(23 * 60, at("22:00"))
        assertEquals(at("00:00", "2026-12-31"), moved.windowAt(at("23:30")).end)
        val next = moved.windowAt(at("12:00", "2026-12-31"))
        assertEquals(at("00:00", "2026-12-31"), next.start)
        assertEquals(at("23:00", "2026-12-31"), next.end)
    }

    @Test
    fun `days before a change keep their old hours`() {
        val moved = DayStart(0).movedTo(3 * 60, at("22:00"))
        val yesterday = moved.windowAt(at("12:00", "2026-12-29"))
        assertEquals(at("00:00", "2026-12-29"), yesterday.start)
        assertEquals(at("00:00"), yesterday.end)
    }

    @Test
    fun `changing back and forth never ends today early`() {
        val now = at("22:59")
        var start = DayStart(0)
        for (minute in listOf(23 * 60, 60, 23 * 60 + 15, 0, 12 * 60)) {
            start = start.movedTo(minute, now)
            assertTrue(start.windowAt(now).end >= at("00:00", "2026-12-31"))
            assertEquals(at("00:00"), start.windowAt(now).start)
        }
    }

    @Test
    fun `windows after a change have no holes and no overlaps`() {
        for (from in 0 until 1440 step 180) for (to in 0 until 1440 step 75) {
            val moved = DayStart(from).movedTo(to, at("10:20"))
            var window = moved.windowAt(at("10:20"))
            repeat(4) {
                val next = moved.windowAt(window.end)
                assertEquals("from $from to $to", window.end, next.start)
                assertEquals(window, moved.windowAt(window.end.minusSeconds(1)))
                window = next
            }
        }
    }
}
