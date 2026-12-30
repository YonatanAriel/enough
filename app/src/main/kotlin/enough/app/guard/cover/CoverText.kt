package enough.app.guard.cover

import android.content.Context
import android.text.BidiFormatter
import enough.app.R
import enough.app.system.InstalledApps
import enough.core.decide.Verdict
import enough.core.decide.Verdict.Reason
import enough.core.rules.Rule
import enough.core.rules.Section
import enough.core.rules.Visit
import enough.core.screen.ClosestLimit
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** Puts a verdict into words. [context] already speaks the owner's language. */
class CoverText(private val context: Context, private val apps: InstalledApps) {
    private val locale = context.resources.configuration.locales[0]
    private val clock = DateTimeFormatter.ofPattern("HH:mm", locale)

    fun blocked(visit: Visit, verdict: Verdict.Blocked, isSite: Boolean, day: DayOfWeek): CoverContent {
        val name = isolated(if (isSite) visit.host!! else apps.nameOf(visit.app))
        return CoverContent(
            title = context.getString(titleFor(verdict.reason), name),
            reopens = reopens(verdict.reopensAt),
            rule = describe(verdict, day),
            leave = context.getString(if (isSite) R.string.cover_keep_browsing else R.string.cover_go_home),
            change = context.getString(R.string.cover_change_rule),
            layoutDirection = context.resources.configuration.layoutDirection,
        )
    }

    fun section(section: Section): String =
        context.getString(R.string.section_blocked, context.getString(nameOf(section)))

    fun warning(rule: Rule): String = context.getString(R.string.warning_one_minute, isolated(rule.name))

    fun closed(visit: Visit): String = context.getString(R.string.cover_hours_title, isolated(apps.nameOf(visit.app)))

    fun noBreak(app: String, minutes: Int): String =
        context.getString(R.string.nudge_no_break, isolated(apps.nameOf(app)), minutes(minutes))

    fun timeLeft(limit: ClosestLimit): String =
        context.getString(R.string.status_time_left, isolated(limit.rule.name), minutes(limit.minutesLeft))

    private fun minutes(count: Int) = context.resources.getQuantityString(R.plurals.minutes, count, count)

    private fun titleFor(reason: Reason) = when (reason) {
        Reason.DAILY_LIMIT -> R.string.cover_limit_title
        Reason.BLOCKED_HOURS -> R.string.cover_hours_title
    }

    private fun describe(verdict: Verdict.Blocked, day: DayOfWeek): String {
        val name = isolated(verdict.rule.name)
        val minutes = verdict.rule.limit?.minutesOn(day)
        return if (verdict.reason == Reason.DAILY_LIMIT && minutes != null) {
            context.getString(R.string.cover_rule_limit, name, minutes(minutes))
        } else {
            context.getString(R.string.cover_rule_hours, name)
        }
    }

    private fun reopens(moment: ZonedDateTime?): String {
        if (moment == null) return context.getString(R.string.cover_reopens_never)
        val today = ZonedDateTime.now(moment.zone).toLocalDate()
        val time = isolated(clock.format(moment))
        return when (moment.toLocalDate()) {
            today -> context.getString(R.string.cover_reopens_today, time)
            today.plusDays(1) -> context.getString(R.string.cover_reopens_tomorrow, time)
            else -> {
                val day = moment.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
                context.getString(R.string.cover_reopens_later, day, time)
            }
        }
    }

    private fun nameOf(section: Section) = when (section) {
        Section.INSTAGRAM_REELS -> R.string.section_instagram_reels
        Section.INSTAGRAM_STORIES -> R.string.section_instagram_stories
        Section.FACEBOOK_REELS -> R.string.section_facebook_reels
        Section.FACEBOOK_STORIES -> R.string.section_facebook_stories
        Section.YOUTUBE_SHORTS -> R.string.section_youtube_shorts
    }

    /** Keeps names in Latin letters from scrambling a Hebrew sentence. */
    private fun isolated(text: String): String = BidiFormatter.getInstance(locale).unicodeWrap(text)
}
