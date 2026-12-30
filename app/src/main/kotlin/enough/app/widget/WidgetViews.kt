package enough.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.text.BidiFormatter
import android.view.View
import android.widget.RemoteViews
import enough.app.R
import enough.app.ui.MainActivity

/** Fills the widget's layouts. [context] speaks the owner's language, which may differ from the home screen's. */
class WidgetViews(private val context: Context) {
    private val resources = context.resources

    fun build(content: WidgetContent, isWide: Boolean): RemoteViews {
        val layout = if (isWide) R.layout.widget_wide else R.layout.widget_small
        return RemoteViews(context.packageName, layout).apply {
            setInt(R.id.widget, "setLayoutDirection", resources.configuration.layoutDirection)
            setOnClickPendingIntent(R.id.widget, openApp())
            setTextViewText(R.id.widget_today, context.getString(R.string.widget_today))
            setTextViewText(R.id.widget_total, duration(content.totalMinutes))
            if (content.isBlocking) showLimit(content.closest) else showOff()
        }
    }

    private fun RemoteViews.showLimit(limit: ClosestLimit?) {
        val visibility = if (limit == null) View.GONE else View.VISIBLE
        listOf(R.id.widget_limit, R.id.widget_left, R.id.widget_bar).forEach { setViewVisibility(it, visibility) }
        if (limit == null) return
        setTextViewText(R.id.widget_limit, isolated(limit.name))
        setTextViewText(R.id.widget_left, left(limit.minutesLeft))
        setProgressBar(R.id.widget_bar, limit.minutesPerDay, limit.minutesLeft, false)
    }

    private fun RemoteViews.showOff() {
        listOf(R.id.widget_limit, R.id.widget_bar).forEach { setViewVisibility(it, View.GONE) }
        setViewVisibility(R.id.widget_left, View.VISIBLE)
        setTextViewText(R.id.widget_left, context.getString(R.string.widget_off))
    }

    private fun left(minutes: Int): String =
        if (minutes > 0) {
            context.getString(R.string.widget_left, duration(minutes))
        } else {
            context.getString(R.string.widget_used_up)
        }

    /** Keeps names in Latin letters from scrambling Hebrew ones. */
    private fun isolated(name: String): String =
        BidiFormatter.getInstance(resources.configuration.locales[0]).unicodeWrap(name)

    private fun duration(minutes: Int): String =
        if (minutes < HOUR) {
            context.getString(R.string.widget_minutes, minutes)
        } else {
            context.getString(R.string.widget_hours, minutes / HOUR, minutes % HOUR)
        }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        private const val HOUR = 60
        private const val WIDE_FROM_DP = 220

        fun isWide(manager: AppWidgetManager, id: Int): Boolean =
            manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) >= WIDE_FROM_DP
    }
}
