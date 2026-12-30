package enough.app.data

import android.content.Context
import android.text.BidiFormatter
import enough.app.R
import enough.core.insights.WeeklySummary

/** Puts a [WeeklySummary] into words. [texts] speaks the owner's language. */
class WeeklyWords(private val texts: Context, private val nameOf: (packageName: String) -> String) {

    fun title(summary: WeeklySummary): String = texts.getString(R.string.weekly_title, duration(summary.secondsPerDay))

    fun body(summary: WeeklySummary): String = listOfNotNull(
        summary.changePercent?.let(::change),
        summary.blocks.takeIf { it > 0 }?.let { texts.resources.getQuantityString(R.plurals.weekly_blocks, it, it) },
        summary.mostUsedApp?.let {
            texts.getString(R.string.weekly_most_used, isolated(it.name), duration(it.seconds))
        },
    ).joinToString(" ")

    private fun change(percent: Int): String = when {
        percent < 0 -> texts.getString(R.string.weekly_less, -percent)
        percent > 0 -> texts.getString(R.string.weekly_more, percent)
        else -> texts.getString(R.string.weekly_same)
    }

    /** Keeps an English app name from scrambling a Hebrew sentence, and the other way round. */
    private fun isolated(packageName: String): String = BidiFormatter.getInstance().unicodeWrap(nameOf(packageName))

    private fun duration(seconds: Long): String {
        val minutes = (seconds / 60).toInt()
        return if (minutes < 60) {
            texts.getString(R.string.weekly_minutes, minutes)
        } else {
            texts.getString(R.string.weekly_hours, minutes / 60, minutes % 60)
        }
    }
}
