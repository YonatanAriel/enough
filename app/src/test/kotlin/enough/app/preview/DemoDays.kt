package enough.app.preview

import enough.core.insights.DayReport
import enough.core.insights.TargetTime
import enough.core.time.DayStart
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.exp
import kotlin.random.Random

val DEMO_NOW: ZonedDateTime = ZonedDateTime.of(2027, 3, 9, 20, 47, 0, 0, ZoneId.of("Asia/Jerusalem"))
const val DEMO_DAY_START = 4 * 60

/** Fifteen made-up days that look like days: a little in the morning, a little at noon, most of it in the evening. */
fun demoDays(count: Int = 15): List<DayReport> = (count - 1 downTo 0).map { daysAgo ->
    val random = Random(daysAgo * 7 + 3)
    val window = DayStart(DEMO_DAY_START).windowAt(DEMO_NOW.minusDays(daysAgo.toLong()))
    val soFar = if (daysAgo == 0) (DEMO_NOW.toEpochSecond() - window.start.toEpochSecond()) / 900 else 96
    val busy = if (daysAgo > 7) 1.25 else 1.0
    val quarters = List(96) { quarter ->
        val hour = quarter / 4.0
        val chance = 0.75 * hump(hour, 4.0) + 0.45 * hump(hour, 9.0) + 0.95 * hump(hour, 16.5) + 0.04
        val isUsed = quarter < soFar && random.nextDouble() < chance
        if (isUsed) (random.nextDouble(0.15, 0.95) * 900 * busy).toLong().coerceAtMost(900) else 0L
    }
    val total = quarters.sum()
    DayReport(
        window = window,
        totalSeconds = total,
        apps = listOf(
            TargetTime(INSTAGRAM, if (daysAgo == 0) 18 * 60 + 20 else total * 30 / 100),
            TargetTime(YOUTUBE, if (daysAgo == 0) 60 * 60 else total * 24 / 100),
            TargetTime(CHROME, total * 18 / 100),
            TargetTime(REDDIT, if (daysAgo == 0) 0 else total * 9 / 100),
            TargetTime(NEWS, total * 5 / 100),
        ).filter { it.seconds > 0 },
        sites = listOf(
            TargetTime("news.example.com", total * 9 / 100),
            TargetTime("wiki.example.org", total * 5 / 100),
            TargetTime("shop.example.com", total * 3 / 100),
        ),
        sections = emptyList(),
        quarters = quarters,
        unlocks = 38,
        blocks = 4,
    )
}

private fun hump(hour: Double, center: Double) = exp(-(hour - center) * (hour - center) / 5)
