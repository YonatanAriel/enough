package enough.core.sync

import enough.core.EVERY_DAY
import enough.core.JERUSALEM
import enough.core.rules.BlockedHours
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleLimits
import enough.core.rules.RuleSet
import enough.core.rules.Section
import enough.core.usage.BlockEntry
import enough.core.usage.UsageEntry
import enough.core.usage.UsageRecord
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The worst that the phone can have to send, against the numbers in the server's own code. */
class SyncLimitsTest {
    private val source = File("../server/src/sync/limits.ts").readText()
    private val health = SyncHealth("RUNNING", 1_798_600_000)
    private val farBucket = 4_557_000L

    private fun server(name: String): Int =
        checkNotNull(Regex("""\b$name\b[ :=]+([\d_]+)(?: \* (\d+))?""").find(source)) { "no $name" }.groupValues
            .drop(1).filter(String::isNotEmpty).map { it.replace("_", "").toInt() }.reduce(Int::times)

    private fun longApp(index: Int) = "p$index".padEnd(255, 'a')

    private fun rows(count: Int) = UsageRecord(
        usage = List(count) { UsageEntry(farBucket + it, "app:" + longApp(it), 900_000) },
        unlocks = (0L until count).associate { farBucket + it to 900 },
        blocks = List(count) { BlockEntry((farBucket + it) * 900_000, "app:" + longApp(count + it), "BLOCKED_HOURS") },
    )

    /** As large as rules can be: the number of ranges is raised until nothing more fits. */
    private fun largestRules(): RuleSet {
        val ranges = List(RuleLimits.HOURS_IN_RULE) { BlockedHours(EVERY_DAY, 1300 + it, 1200 + it) }
        fun rules(count: Int) = RuleSet(
            sections = Section.entries.toSet(),
            rules = List(count) { rule ->
                val sites = (0 until RuleLimits.SITES / RuleLimits.RULES).map { "site-$it.rule-$rule.example" }.toSet()
                val limit = DailyLimit(1440, EVERY_DAY.associateWith { 1439 })
                Rule("r$rule".padEnd(64, 'r'), "\u05D0".repeat(60), sites = sites, limit = limit, blockedHours = ranges)
            },
        )
        return (1..RuleLimits.RULES).map(::rules).last { RuleLimits.excessOf(it) == null }
    }

    private fun checkFits(piece: SyncPiece) = with(piece.body) {
        assertTrue(SyncJson.encode(this).encodeToByteArray().size <= server("MAX_BODY_BYTES"))
        assertTrue(usage.size <= server("usage") && unlocks.size <= server("unlocks"))
        assertTrue(blocks.size <= server("blocks") && appNames.size <= server("appNames"))
        assertTrue(appNames.values.all { it.length <= server("MAX_NAME_LENGTH") })
    }

    @Test
    fun `both sides know the same numbers`() {
        assertEquals(server("MAX_BODY_BYTES"), SyncLimits.BYTES)
        assertEquals(server("usage"), SyncLimits.USAGE)
        assertEquals(server("unlocks"), SyncLimits.UNLOCKS)
        assertEquals(server("blocks"), SyncLimits.BLOCKS)
        assertEquals(server("appNames"), SyncLimits.APP_NAMES)
        assertEquals(server("MAX_NAME_LENGTH"), SyncLimits.NAME_LENGTH)
    }

    @Test
    fun `the server takes every set of rules the editor lets through`() {
        assertTrue(RuleLimits.RULES <= server("rules"))
        assertTrue(RuleLimits.APPS_IN_RULE <= server("targetsPerRule"))
        assertTrue(RuleLimits.SITES_IN_RULE <= server("targetsPerRule"))
        assertTrue(RuleLimits.HOURS_IN_RULE <= server("blockedHoursPerRule"))
        assertTrue(RuleLimits.BYTES < server("MAX_BODY_BYTES"))
        assertNull(RuleLimits.excessOf(largestRules()))
    }

    @Test
    fun `the largest rules and a long history go in pieces that fit, and nothing is left out`() {
        var left = rows(3000)
        val sent = HashSet<String>()
        while (left != UsageRecord()) {
            val piece = SyncBodies.piece(left, largestRules(), health, JERUSALEM) { "\u20AC\"".repeat(80) }
            checkFits(piece)
            assertNotNull(piece.body.rules)
            assertTrue(piece.rows != UsageRecord())
            assertEquals(piece.rows.usage.size, piece.body.usage.size)
            piece.body.usage.mapTo(sent) { it.target }
            left = UsageRecord(
                left.usage - piece.rows.usage.toSet(),
                left.unlocks - piece.rows.unlocks.keys,
                left.blocks - piece.rows.blocks.toSet(),
            )
        }
        assertEquals(3000, sent.size)
    }

    @Test
    fun `an ordinary day of rows goes in one piece`() {
        val day = UsageRecord(List(1000) { UsageEntry(farBucket + it, "app:com.example.app${it % 40}", 60_000) })
        assertEquals(day, SyncBodies.piece(day, null, health, JERUSALEM) { "Name" }.rows)
    }

    @Test
    fun `a row the server would refuse is left out and doesn't hold up the others`() {
        val rows = UsageRecord(
            usage = listOf(UsageEntry(farBucket, "site:Not A Site", 1000), UsageEntry(farBucket, "app:a", 1000)),
            blocks = listOf(BlockEntry(0, "app:a", "BECAUSE"), BlockEntry(0, "x", "SECTION")),
        )
        val piece = SyncBodies.piece(rows, null, health, JERUSALEM) { "A" }
        assertEquals(listOf("app:a"), piece.body.usage.map { it.target })
        assertTrue(piece.body.blocks.isEmpty())
        assertEquals(rows, piece.rows)
    }
}
