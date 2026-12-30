package enough.core.rules

import enough.core.EVERY_DAY
import enough.core.at
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlockedHoursTest {
    private val night = BlockedHours(EVERY_DAY, startMinute = 22 * 60, endMinute = 7 * 60)

    @Test
    fun `an overnight block runs into the next morning`() {
        assertEquals(at("07:00", "2026-12-31"), night.activeUntil(at("23:00")))
        assertEquals(at("07:00"), night.activeUntil(at("06:59")))
        assertNull(night.activeUntil(at("07:00")))
    }

    @Test
    fun `the start minute is blocked`() {
        assertNull(night.activeUntil(at("21:59")))
        assertEquals(at("07:00", "2026-12-31"), night.activeUntil(at("22:00")))
    }

    @Test
    fun `the day is the one on which the block starts`() {
        val saturday = BlockedHours(setOf(DayOfWeek.SATURDAY), 22 * 60, 7 * 60)
        assertEquals(at("07:00", "2027-01-03"), saturday.activeUntil(at("03:00", "2027-01-03")))
        assertNull(saturday.activeUntil(at("23:00", "2027-01-03")))
    }

    @Test
    fun `equal start and end last a whole day`() {
        val wednesday = BlockedHours(setOf(DayOfWeek.WEDNESDAY), 0, 0)
        assertEquals(at("00:00", "2026-12-31"), wednesday.activeUntil(at("12:00")))
        assertNull(wednesday.activeUntil(at("12:00", "2026-12-31")))
    }

    @Test
    fun `the next start may be a week away`() {
        val wednesday = BlockedHours(setOf(DayOfWeek.WEDNESDAY), 8 * 60, 9 * 60)
        assertEquals(at("08:00"), wednesday.nextStart(at("07:59")))
        assertEquals(at("08:00", "2027-01-06"), wednesday.nextStart(at("08:00")))
    }

    @Test
    fun `no days means never`() {
        val never = BlockedHours(emptySet(), 0, 0)
        assertNull(never.activeUntil(at("12:00")))
        assertNull(never.nextStart(at("12:00")))
    }
}
