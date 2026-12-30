package enough.core.decide

import enough.core.CHROME
import enough.core.FACEBOOK
import enough.core.INSTAGRAM
import enough.core.at
import enough.core.rules.BlockedHours
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Strictness
import enough.core.rules.Visit
import enough.core.usage.DayUsage
import java.time.DayOfWeek
import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Test

/** The promise behind "tightening is free": no change that skips the text may open something that was blocked. */
class TighteningNeverOpensTest {
    private val random = Random(20261230)
    private val apps = listOf(INSTAGRAM, FACEBOOK, CHROME)
    private val sites = listOf("example.com", "news.example.com", "instagram.com")
    private val visits =
        apps.map { Visit(it) } + sites.map { Visit(CHROME, it) } + Visit("org.mozilla.firefox", "instagram.com")

    @Test
    fun `random edits`() {
        var freeEdits = 0
        repeat(20_000) {
            val before = ruleSet()
            val after = if (random.nextBoolean()) ruleSet() else before.copy(rules = before.rules.map(::edited))
            if (Strictness.isLooser(before, after)) return@repeat
            freeEdits++
            repeat(10) { assertNothingOpened(before, after) }
        }
        assertTrue("too few free edits to prove anything: $freeEdits", freeEdits > 1000)
    }

    private fun assertNothingOpened(before: RuleSet, after: RuleSet) {
        val now = at("00:00").plusMinutes(random.nextLong(7L * 24 * 60))
        val chrome = random.nextLong(4000)
        val usage = DayUsage(
            mapOf(
                "app:$INSTAGRAM" to random.nextLong(3000),
                "app:$FACEBOOK" to random.nextLong(3000),
                "app:$CHROME" to chrome,
                "site:instagram.com" to random.nextLong(3000),
                "site:news.example.com" to random.nextLong(chrome + 1),
            ),
        )
        for (visit in visits) {
            if (Decider(before).decide(visit, now, usage) is Verdict.Blocked) {
                val verdict = Decider(after).decide(visit, now, usage)
                assertTrue("$visit at $now\n$before\n$after", verdict is Verdict.Blocked)
            }
        }
    }

    private fun ruleSet() = RuleSet(rules = List(random.nextInt(1, 3)) { rule(it) })

    private fun rule(index: Int) = Rule(
        id = "$index",
        name = "",
        enabled = random.nextInt(8) > 0,
        apps = apps.filter { random.nextBoolean() }.toSet(),
        sites = sites.filter { random.nextInt(3) == 0 }.toSet(),
        includeCompanionSites = random.nextBoolean(),
        limit = if (random.nextBoolean()) limit() else null,
        blockedHours = List(random.nextInt(2)) { hours() },
    )

    private fun limit() = DailyLimit(
        minutes = random.nextInt(5) * 15,
        byDay = DayOfWeek.entries.filter { random.nextInt(14) == 0 }.associateWith { random.nextInt(5) * 15 },
        shared = random.nextBoolean(),
    )

    private fun hours() = BlockedHours(
        days = DayOfWeek.entries.filter { random.nextInt(4) > 0 }.toSet(),
        startMinute = random.nextInt(8) * 180,
        endMinute = random.nextInt(8) * 180,
    )

    private fun edited(rule: Rule): Rule = when (random.nextInt(4)) {
        0 -> rule.copy(limit = limit())
        1 -> rule.copy(blockedHours = rule.blockedHours + hours())
        2 -> rule.copy(apps = rule.apps + apps.random(random))
        else -> rule.copy(sites = rule.sites + sites.random(random))
    }
}
