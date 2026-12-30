package enough.app.data

import android.app.Application
import android.app.usage.UsageEvents.Event
import android.app.usage.UsageStatsManager
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.usage.Bucket
import enough.core.usage.UsageTally.Slot
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowUsageStatsManager.EventBuilder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HistoryTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val android = shadowOf(context.getSystemService(UsageStatsManager::class.java))
    private val database = UsageDatabase(context)
    private val stores = Stores(context)
    private val history = History(context, stores, database)

    /** Noon, so that nothing here crosses midnight. */
    private val now = ZonedDateTime.now().truncatedTo(ChronoUnit.DAYS).plusHours(12)

    @After
    fun close() = database.close()

    private fun happened(at: ZonedDateTime, type: Int, app: String = "app.a") = android.addEvent(
        EventBuilder.buildEvent().setTimeStamp(at.toInstant().toEpochMilli()).setEventType(type)
            .setPackage(app).setClass("Main").build(),
    )

    private fun bucket(at: ZonedDateTime) = Bucket.at(at.toInstant().toEpochMilli())

    @Test
    fun `gaps are filled from Android's diary, and filling twice changes nothing`() = runBlocking {
        happened(now.minusHours(3), Event.KEYGUARD_HIDDEN)
        happened(now.minusHours(3), Event.ACTIVITY_RESUMED)
        happened(now.minusHours(3).plusMinutes(10), Event.ACTIVITY_PAUSED)
        happened(now.minusHours(2), Event.ACTIVITY_RESUMED, context.packageName)
        happened(now.minusHours(1), Event.ACTIVITY_PAUSED, context.packageName)
        repeat(2) { history.fillGaps(now) }
        val today = history.days(1, now).single()
        assertEquals(600, today.totalSeconds)
        assertEquals(1, today.unlocks)
    }

    @Test
    fun `without usage access the same time is asked for again later`() = runBlocking {
        history.fillGaps(now)
        assertNull(database.filledUntil())
        happened(now.minusDays(5), Event.ACTIVITY_RESUMED)
        happened(now.minusDays(5).plusMinutes(1), Event.ACTIVITY_PAUSED)
        history.fillGaps(now)
        assertEquals(60, history.days(now = now)[8].totalSeconds)
    }

    @Test
    fun `fourteen days, the last one is today`() = runBlocking {
        val days = history.days(now = now)
        assertEquals(14, days.size)
        assertTrue(now in days.last().window)
    }

    @Test
    fun `an empty history has nothing to say`() = runBlocking {
        assertTrue(history.observations(now).isEmpty())
        assertNull(history.weeklySummary(now))
        assertNull(history.week(now).changePercent)
    }

    @Test
    fun `deleting keeps today only while a limit counts on it`() = runBlocking {
        val yesterday = Slot(bucket(now.minusDays(1)), "app:app.a")
        val today = Slot(bucket(now.minusHours(1)), "app:app.a")
        database.save(mapOf(yesterday to 60_000L, today to 60_000L))
        stores.rules = RuleSet(rules = listOf(Rule("a", "", apps = setOf("app.a"), limit = DailyLimit(5))))
        val tomorrow = Slot(bucket(now.plusDays(1)), "app:app.a")
        database.save(mapOf(tomorrow to 60_000L))
        assertTrue(history.delete(now))
        assertEquals("not even from a clock that was ahead", listOf(today.bucket), storedBuckets())

        stores.rules = RuleSet()
        assertTrue(history.delete(now))
        assertNull(database.firstBucket())
    }

    private fun storedBuckets() = database.usage(0..Long.MAX_VALUE).map { it.bucket }
}
