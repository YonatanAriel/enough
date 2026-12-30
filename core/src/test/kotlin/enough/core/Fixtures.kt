package enough.core

import enough.core.rules.BlockedHours
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

const val INSTAGRAM = "com.instagram.android"
const val FACEBOOK = "com.facebook.katana"
const val CHROME = "com.android.chrome"
const val NOTES = "com.example.notes"

val JERUSALEM: ZoneId = ZoneId.of("Asia/Jerusalem")
val EVERY_DAY = DayOfWeek.entries.toSet()

/** Wednesday 30 December 2026 unless told otherwise. */
fun at(time: String, date: String = "2026-12-30", zone: ZoneId = JERUSALEM): ZonedDateTime =
    LocalDateTime.parse("${date}T$time").atZone(zone)

fun limitRule(minutes: Int, vararg apps: String, shared: Boolean = true) =
    Rule(id = "limit-$minutes", name = "Limit", apps = apps.toSet(), limit = DailyLimit(minutes, shared = shared))

fun hoursRule(start: Int, end: Int, vararg apps: String, days: Set<DayOfWeek> = EVERY_DAY) =
    Rule(id = "hours-$start-$end", name = "Hours", apps = apps.toSet(), blockedHours = listOf(BlockedHours(days, start, end)))
