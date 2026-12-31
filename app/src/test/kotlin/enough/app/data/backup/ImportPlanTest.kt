package enough.app.data.backup

import enough.app.data.AppSettings
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.usage.BlockEntry
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageLimits
import enough.core.usage.UsageRecord
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportPlanTest {
    private val now = ZonedDateTime.parse("2026-12-30T22:00:00+02:00[Asia/Jerusalem]")
    private val present = RuleSet(rules = listOf(rule("a", 30), rule("b", 30)))

    private fun rule(id: String, minutes: Int) = Rule(id, id, apps = setOf("app.$id"), limit = DailyLimit(minutes))

    private fun plan(rules: RuleSet, settings: AppSettings = AppSettings(), current: RuleSet = present) =
        checkNotNull(ImportPlan.of(Backup.of("", rules, settings, UsageRecord()), current, AppSettings(), now))

    @Test
    fun `the rules in the file take the place of the present ones, and losing one needs the text`() {
        val plan = plan(RuleSet(dayStartMinute = 180, rules = listOf(rule("a", 20), rule("c", 5))))
        assertEquals(listOf("a", "c"), plan.rules.rules.map(Rule::id))
        assertEquals(180, plan.rules.dayStartMinute)
        assertTrue(plan.needsText)
    }

    @Test
    fun `a file with more rules than there is room for is refused`() {
        val many = RuleSet(rules = List(51) { rule("r$it", 5) })
        assertNull(ImportPlan.of(Backup.of("", many, AppSettings(), UsageRecord()), present, AppSettings(), now))
    }

    @Test
    fun `the start of the day moves without giving back time`() {
        val plan = plan(present.copy(dayStartMinute = 21 * 60))
        assertFalse(plan.needsText)
        assertEquals(now.toLocalDate(), plan.rules.dayStart.windowAt(now).start.toLocalDate())
        assertEquals(0, plan.rules.dayStart.windowAt(now).start.hour)
    }

    @Test
    fun `a file can't switch blocking off or on`() {
        assertFalse(plan(present.copy(paused = true)).rules.paused)
        assertTrue(plan(present, current = present.copy(paused = true)).rules.paused)
    }

    @Test
    fun `a file can't change what is recorded or sent, or silence the alert`() {
        val present = AppSettings(recordSites = false, syncSites = false, alertWhenStopped = true)
        val file = AppSettings(recordSites = true, syncSites = true, alertWhenStopped = false, showStatus = false)
        val backup = Backup.of("", RuleSet(), file, UsageRecord())
        val settings = checkNotNull(ImportPlan.of(backup, RuleSet(), present, now)).settings
        assertEquals(present.copy(showStatus = false), settings)
    }

    @Test
    fun `a shorter text needs the present one, an impossible one is ignored`() {
        assertTrue(plan(present, AppSettings(challengeLength = 30)).needsText)
        val odd = plan(present, AppSettings(challengeLength = 0, nudgeMinutes = -5))
        assertFalse(odd.needsText)
        assertEquals(AppSettings().challengeLength, odd.settings.challengeLength)
        assertNull(odd.settings.nudgeMinutes)
    }

    @Test
    fun `a file can't bring time, unlocks or blocks that are still to come`() {
        val present = Bucket.at(now.toInstant().toEpochMilli())
        val atOnce = BlockEntry(now.toInstant().toEpochMilli(), "app:a", "DAILY_LIMIT")
        val sofar = UsageRecord(listOf(UsageEntry(present, "app:a", 5)), mapOf(present to 1), listOf(atOnce))
        val file = UsageRecord(
            usage = sofar.usage + UsageEntry(present + 1, "app:a", 5) + UsageEntry(present + 96 * 365, "app:a", 5),
            unlocks = sofar.unlocks + mapOf(present + 1 to 1),
            blocks = sofar.blocks + atOnce.copy(atMillis = atOnce.atMillis + 1),
        )
        assertEquals(sofar, history(file))
    }

    @Test
    fun `a file can't bring endless names`() {
        val bucket = Bucket.at(now.toInstant().toEpochMilli())
        val names = List(2_000) { UsageEntry(bucket, "site:h$it.example", 5) }
        assertEquals(UsageLimits.NAMES_PER_QUARTER_HOUR, history(UsageRecord(names)).usage.size)
    }

    private fun history(file: UsageRecord): UsageRecord {
        val backup = Backup.of("", present, AppSettings(), file)
        return checkNotNull(ImportPlan.of(backup, present, AppSettings(), now)).history
    }
}
