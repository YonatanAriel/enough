package enough.core.usage

import enough.core.INSTAGRAM
import enough.core.NOTES
import enough.core.at
import enough.core.usage.PhoneEvent.Kind
import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneDiaryTest {
    private val home = "com.example.home"

    private fun millis(time: String, date: String = "2026-12-30") = at(time, date).toInstant().toEpochMilli()

    private fun read(vararg events: PhoneEvent) =
        PhoneDiary(notCounted = setOf(home)).apply { events.forEach(::add) }.until(events.last().atMillis)

    private fun event(time: String, kind: Kind, app: String = "", date: String = "2026-12-30") =
        PhoneEvent(millis(time, date), kind, app, "Main")

    @Test
    fun `time across midnight is split between the days`() {
        val midnight = Bucket.at(millis("00:00", "2026-12-31"))
        val record = read(
            event("23:50", Kind.RESUMED, INSTAGRAM),
            event("00:05", Kind.PAUSED, INSTAGRAM, "2026-12-31"),
        )
        assertEquals(
            setOf(
                UsageEntry(midnight - 1, "app:$INSTAGRAM", 10 * 60_000L),
                UsageEntry(midnight, "app:$INSTAGRAM", 5 * 60_000L),
            ),
            record.usage.toSet(),
        )
    }

    @Test
    fun `home screens are left out but end the app before them`() {
        val record = read(
            event("10:00", Kind.RESUMED, NOTES),
            event("10:05", Kind.RESUMED, home),
            event("10:10", Kind.PAUSED, home),
        )
        assertEquals(listOf(UsageEntry(Bucket.at(millis("10:00")), "app:$NOTES", 5 * 60_000L)), record.usage)
    }

    @Test
    fun `unlocks are counted per quarter of an hour`() {
        val record = read(
            event("10:00", Kind.UNLOCKED),
            event("10:01", Kind.UNLOCKED),
            event("10:02", Kind.LOCKED),
            event("10:03", Kind.UNLOCKED),
            event("10:14", Kind.STARTED_UP),
            event("10:16", Kind.UNLOCKED),
        )
        val ten = Bucket.at(millis("10:00"))
        assertEquals(mapOf(ten to 2, ten + 1 to 1), record.unlocks)
    }
}
