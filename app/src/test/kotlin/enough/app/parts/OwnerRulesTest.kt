package enough.app.parts

import android.app.Application
import enough.app.data.Stores
import enough.app.guard.Rulebook
import enough.app.ui.contract.SaveResult
import enough.core.decide.Verdict
import enough.core.rules.BlockedHours
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Section
import enough.core.rules.Visit
import enough.core.usage.DayUsage
import java.io.File
import java.time.DayOfWeek
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class OwnerRulesTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val stores = Stores(context)
    private val rules = OwnerRules(stores)
    private val evening = Rule("evening", "Evening", apps = setOf("test.game"), limit = DailyLimit(30))

    private fun save(after: RuleSet) = runBlocking { rules.save(after) }
    private fun saveTyped(after: RuleSet) = runBlocking { rules.saveTyped(after) }

    @Test
    fun `what a screen saves is what the guard decides by`() {
        val everyDay = BlockedHours(DayOfWeek.entries.toSet(), 0, 0)
        val rule = evening.copy(
            name = "  Evening ",
            sites = setOf("https://www.News.example/x"),
            limit = null,
            blockedHours = listOf(everyDay),
        )
        val after = RuleSet(sections = setOf(Section.YOUTUBE_SHORTS), rules = listOf(rule))
        assertEquals(SaveResult.SAVED, save(after))

        val book = Rulebook.read(context)
        fun verdict(visit: Visit) = book.decider.decide(visit, ZonedDateTime.now(), DayUsage.NONE)
        assertEquals("Evening", (verdict(Visit("test.game")) as Verdict.Blocked).rule.name)
        assertTrue(verdict(Visit("test.browser", host = "news.example")) is Verdict.Blocked)
        assertTrue(verdict(Visit("any", section = Section.YOUTUBE_SHORTS)) is Verdict.SectionBlocked)
        assertTrue(verdict(Visit("test.notes")) is Verdict.Allowed)
        assertEquals(rules.current.value, book.rules)
    }

    @Test
    fun `loosening waits for the text and changes nothing until then`() {
        val strict = RuleSet().withRule(evening)
        save(strict)
        assertEquals(SaveResult.NEEDS_TEXT, save(RuleSet()))
        assertEquals(listOf(evening), stores.rules.rules)
        assertEquals(SaveResult.SAVED, saveTyped(RuleSet()))
        assertTrue(stores.rules.rules.isEmpty() && rules.current.value.rules.isEmpty())
    }

    @Test
    fun `a new start of the day is saved without the text, and today still ends when it was going to`() {
        save(RuleSet().withRule(evening))
        val endBefore = rules.current.value.dayStart.windowAt(ZonedDateTime.now()).end
        assertEquals(SaveResult.SAVED, save(rules.current.value.copy(dayStartMinute = 180)))
        assertEquals(180, stores.rules.dayStartMinute)
        assertTrue(stores.rules.dayStart.windowAt(ZonedDateTime.now()).end >= endBefore)
    }

    @Test
    fun `too many rules are refused, also after typing`() {
        val many = RuleSet(rules = List(51) { evening.copy(id = "r$it") })
        assertEquals(SaveResult.TOO_MUCH, save(many))
        assertEquals(SaveResult.TOO_MUCH, saveTyped(many))
        assertTrue(rules.current.value.rules.isEmpty())
    }

    @Test
    fun `when nothing can be written the old rules still hold`() {
        save(RuleSet().withRule(evening))
        // A folder in the way of the new file fails like a full disk does.
        File(context.filesDir, "rules.json.new").mkdirs()
        assertEquals(SaveResult.FAILED, save(rules.current.value.copy(sections = setOf(Section.YOUTUBE_SHORTS))))
        assertTrue(rules.current.value.sections.isEmpty())
        assertEquals(listOf(evening), Stores(context).rules.rules)
    }
}
