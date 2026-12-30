package enough.app.preview

import enough.core.rules.BlockedHours
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Section
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY

private val EVERY_DAY = DayOfWeek.entries.toSet()

fun demoRules(isHebrew: Boolean): RuleSet = RuleSet(
    dayStartMinute = DEMO_DAY_START,
    sections = setOf(Section.INSTAGRAM_REELS, Section.YOUTUBE_SHORTS),
    rules = listOf(
        Rule(
            id = "social",
            name = if (isHebrew) "רשתות" else "Social",
            apps = setOf(INSTAGRAM, REDDIT),
            limit = DailyLimit(30, byDay = mapOf(FRIDAY to 45)),
            blockedHours = listOf(BlockedHours(EVERY_DAY, 22 * 60, 7 * 60)),
        ),
        Rule(
            id = "video",
            name = "YouTube",
            apps = setOf(YOUTUBE),
            limit = DailyLimit(60),
        ),
        Rule(
            id = "news",
            name = if (isHebrew) "חדשות בבוקר" else "Morning news",
            apps = setOf(NEWS),
            sites = setOf("news.example.com"),
            blockedHours = listOf(BlockedHours(EVERY_DAY, 6 * 60, 9 * 60)),
        ),
    ),
)
