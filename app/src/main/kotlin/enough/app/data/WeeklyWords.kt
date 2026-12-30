package enough.app.data

import android.content.Context
import enough.app.R
import enough.app.system.isolated
import enough.core.insights.WeeklySummary

/** Puts a [WeeklySummary] into words. [texts] speaks the owner's language. */
class WeeklyWords(private val texts: Context, private val nameOf: (packageName: String) -> String) {

    fun title(summary: WeeklySummary): String = texts.getString(R.string.weekly_title, duration(summary.secondsPerDay))

    fun body(summary: WeeklySummary): String = listOfNotNull(
        summary.changePercent?.let(::change),
        summary.blocks.takeIf { it > 0 }?.let { texts.resources.getQuantityString(R.plurals.weekly_blocks, it, it) },
        summary.mostUsedApp?.let {
            texts.getString(R.string.weekly_most_used, texts.isolated(nameOf(it.name)), duration(it.seconds))
        },
    ).joinToString(" ")

    private fun change(percent: Int): String = when {
        percent < 0 -> texts.getString(R.string.weekly_less, -percent)
        percent > 0 -> texts.getString(R.string.weekly_more, percent)
        else -> texts.getString(R.string.weekly_same)
    }

    private fun duration(seconds: Long): String {
        val minutes = (seconds / 60).toInt()
        return if (minutes < 60) {
            texts.getString(R.string.widget_minutes, minutes)
        } else {
            texts.getString(R.string.weekly_hours, minutes / 60, minutes % 60)
        }
    }
}
