package enough.app.guard

import android.content.Context
import enough.app.widget.HomeWidget
import enough.app.widget.WidgetContent
import enough.app.widget.WidgetLimit
import enough.core.rules.RuleSet
import enough.core.screen.ClosestLimit
import enough.core.time.DayWindow
import enough.core.usage.DayUsage

/** Hands the widget what the guard knows anyway. The widget itself decides how often it is drawn. */
class WidgetFeed(private val context: Context) {

    fun update(rules: RuleSet, usage: DayUsage, closest: ClosestLimit?, day: DayWindow) = HomeWidget.update(
        context,
        WidgetContent(
            totalMinutes = (usage.ofAllApps() / SECONDS_PER_MINUTE).toInt(),
            closest = closest?.let {
                WidgetLimit(it.rule.name, it.minutesLeft, it.rule.limit?.minutesOn(day.weekday) ?: 0)
            },
            isBlocking = !rules.paused,
            validUntil = day.end.toInstant().toEpochMilli(),
        ),
    )

    private companion object {
        const val SECONDS_PER_MINUTE = 60
    }
}
