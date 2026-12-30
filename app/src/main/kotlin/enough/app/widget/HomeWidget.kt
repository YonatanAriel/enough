package enough.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.util.Log
import enough.app.data.Stores
import enough.app.system.speaking
import java.util.concurrent.Executors

/** The home screen widget. Everything that waits happens in the background, so the guard may call this at any time. */
object HomeWidget {
    private val pace = UpdatePace()
    private val background = Executors.newSingleThreadExecutor()

    /** Called by the guard, on its main thread, as often as it likes. */
    fun update(context: Context, content: WidgetContent) {
        if (!pace.allows(content, SystemClock.elapsedRealtime())) return
        inBackground {
            WidgetMemory(context).write(content)
            draw(context, content)
        }
    }

    /** Time left means nothing while nobody watches, so the widget says that blocking is off. */
    fun blockingStopped(context: Context) {
        pace.reset()
        inBackground {
            val memory = WidgetMemory(context)
            val last = memory.read() ?: return@inBackground
            if (!last.isBlocking) return@inBackground
            val content = last.copy(isBlocking = false)
            memory.write(content)
            draw(context, content)
        }
    }

    /** Draws the last content again, after a restart or a change of size or language. */
    fun redraw(context: Context) = inBackground { draw(context, WidgetMemory(context).read() ?: EMPTY) }

    private fun draw(context: Context, content: WidgetContent) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, HomeWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val views = WidgetViews(context.speaking(Stores(context).settings.language))
        val current = content.at(System.currentTimeMillis())
        ids.forEach { manager.updateAppWidget(it, views.build(current, WidgetViews.isWide(manager, it))) }
    }

    /** A widget that can't be drawn must never take blocking down with it. */
    private fun inBackground(work: () -> Unit) = background.execute {
        try {
            work()
        } catch (failure: RuntimeException) {
            Log.w("Widget", "not drawn", failure)
        }
    }

    private val EMPTY = WidgetContent(totalMinutes = 0, closest = null, isBlocking = true, validUntil = 0)
}
