package enough.core.usage

import enough.core.FACEBOOK
import enough.core.INSTAGRAM
import enough.core.at
import enough.core.usage.PhoneEvent.Kind
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSpansTest {
    private val spans = AppSpans()

    private fun millis(time: String, date: String = "2026-12-30") = at(time, date).toInstant().toEpochMilli()

    private fun happened(time: String, kind: Kind, app: String = INSTAGRAM, activity: String = "Main") =
        spans.add(PhoneEvent(millis(time), kind, app, activity))

    /** Minutes per span, in order. */
    private fun minutes(until: String = "23:59") =
        spans.until(millis(until)).map { it.app to (it.untilMillis - it.fromMillis) / 60_000 }

    @Test
    fun `counts from resumed to paused`() {
        happened("10:00", Kind.RESUMED)
        happened("10:20", Kind.PAUSED)
        happened("10:21", Kind.STOPPED)
        assertEquals(listOf(INSTAGRAM to 20L), minutes())
    }

    @Test
    fun `moving to another screen of the same app goes on counting`() {
        happened("10:00", Kind.RESUMED)
        happened("10:10", Kind.PAUSED)
        happened("10:10", Kind.RESUMED, activity = "Story")
        happened("10:11", Kind.STOPPED)
        happened("10:30", Kind.PAUSED, activity = "Story")
        assertEquals(listOf(INSTAGRAM to 10L, INSTAGRAM to 20L), minutes())
    }

    @Test
    fun `an app is in front until it leaves or the screen goes dark`() {
        happened("10:00", Kind.RESUMED)
        happened("10:01", Kind.RESUMED, FACEBOOK)
        happened("10:01", Kind.STOPPED)
        assertEquals(FACEBOOK, spans.appInFront)
        happened("10:02", Kind.PAUSED, FACEBOOK)
        assertEquals(null, spans.appInFront)
        happened("10:03", Kind.RESUMED)
        happened("10:04", Kind.SCREEN_OFF, app = "")
        assertEquals(null, spans.appInFront)
    }

    @Test
    fun `a pause of another screen doesn't end this one`() {
        happened("10:00", Kind.RESUMED, activity = "Story")
        happened("10:01", Kind.PAUSED)
        happened("10:30", Kind.PAUSED, activity = "Story")
        assertEquals(listOf(INSTAGRAM to 30L), minutes())
    }

    @Test
    fun `the late stop of an older copy doesn't end the new one`() {
        happened("10:00", Kind.RESUMED)
        happened("10:05", Kind.PAUSED)
        happened("10:05", Kind.RESUMED)
        happened("10:06", Kind.STOPPED)
        happened("10:30", Kind.PAUSED)
        assertEquals(listOf(INSTAGRAM to 5L, INSTAGRAM to 25L), minutes())
    }

    @Test
    fun `a stop ends an app whose pause was lost`() {
        happened("10:00", Kind.RESUMED)
        happened("10:20", Kind.STOPPED)
        assertEquals(listOf(INSTAGRAM to 20L), minutes())
    }

    @Test
    fun `the next app ends an app whose end was lost, within reason`() {
        happened("01:00", Kind.RESUMED)
        happened("18:00", Kind.RESUMED, FACEBOOK)
        happened("18:10", Kind.PAUSED, FACEBOOK)
        assertEquals(listOf(INSTAGRAM to 240L, FACEBOOK to 10L), minutes())
    }

    @Test
    fun `a dark or locked screen and a shutdown end the app`() {
        for (end in listOf(Kind.SCREEN_OFF, Kind.LOCKED, Kind.SHUT_DOWN)) {
            val spans = AppSpans()
            spans.add(PhoneEvent(0, Kind.RESUMED, INSTAGRAM, "Main"))
            spans.add(PhoneEvent(60_000, end))
            assertEquals("$end", listOf(AppSpan(INSTAGRAM, 0, 60_000)), spans.until(600_000))
        }
    }

    @Test
    fun `after a power cut the app ends at the last sign of life`() {
        happened("20:00", Kind.RESUMED)
        happened("20:40", Kind.OTHER, "com.example.clock")
        happened("23:00", Kind.STARTED_UP, "android")
        assertEquals(listOf(INSTAGRAM to 40L), minutes())
    }

    @Test
    fun `a screen saver is nobody's time`() {
        happened("10:00", Kind.RESUMED)
        happened("10:10", Kind.RESUMED, "com.example.clock", "android.service.dreams.DreamActivity")
        happened("12:00", Kind.PAUSED, "com.example.clock", "android.service.dreams.DreamActivity")
        assertEquals(listOf(INSTAGRAM to 10L), minutes())
    }

    @Test
    fun `the app in front counts up to now, within reason`() {
        happened("10:00", Kind.RESUMED)
        assertEquals(listOf(INSTAGRAM to 40L), minutes(until = "10:40"))
        assertEquals(listOf(INSTAGRAM to 240L), minutes(until = "23:00"))
    }

    @Test
    fun `an end without a beginning counts nothing`() {
        happened("10:00", Kind.PAUSED)
        happened("10:01", Kind.STOPPED)
        assertEquals(emptyList<Any>(), minutes())
    }
}
