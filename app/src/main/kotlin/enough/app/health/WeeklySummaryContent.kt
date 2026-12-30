package enough.app.health

import android.content.Context

/** One short title and a sentence or two. */
data class SummaryText(val title: String, val body: String)

/** Puts last week into words. */
fun interface WeeklySummaryContent {
    /** [texts] speaks the owner's language. Null when there is nothing worth saying. */
    fun lastWeek(texts: Context): SummaryText?
}

/** Says nothing, so no notification is shown. */
val NoSummary = WeeklySummaryContent { null }
