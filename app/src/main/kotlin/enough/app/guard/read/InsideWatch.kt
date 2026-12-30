package enough.app.guard.read

import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import enough.app.guard.Worker
import enough.app.guard.trace
import enough.core.web.Browsers

/**
 * Keeps an up-to-date answer to "what is open inside this app?". Reading happens on a thread of its own, so an app
 * that hangs can't hold up the closing of another one.
 */
class InsideWatch(private val windows: WindowReader, private val onChange: () -> Unit) {
    private class Known(val inside: Inside, val readAt: Long)

    private val reader = InsideReader()
    private val hints = Hints()
    private val worker = Worker("inside")
    private val looks = Appointments(::look)
    private val known = HashMap<String, Known>()
    private val followed = HashSet<String>()
    private val underway = HashSet<String>()
    private val awaited = HashSet<String>()

    operator fun get(app: String): Inside = known[app]?.inside ?: Inside()

    fun wasReadSince(app: String, uptimeMillis: Long): Boolean = (known[app]?.readAt ?: 0) >= uptimeMillis

    fun remember(event: AccessibilityEvent) {
        hints.remember(event)
        val app = event.packageName?.toString()?.takeIf { it in followed } ?: return
        val isNewScreen = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        lookIn(app, if (isNewScreen) 0 else pauseFor(app))
    }

    /** Reads these apps from now on and forgets the others. */
    fun follow(apps: Set<String>) {
        followed.retainAll(apps)
        known.keys.retainAll(apps)
        awaited.retainAll(apps)
        looks.keepOnly(apps)
        apps.filter(followed::add).forEach { lookIn(it, 0) }
    }

    /** Looks after [delayMillis] and reports the answer even if nothing changed. */
    fun confirm(app: String, delayMillis: Long) {
        if (app !in followed) return
        awaited += app
        lookIn(app, delayMillis)
    }

    /** The browser was sent to another page. */
    fun leavePage(browser: String) = worker.run("leave page") { reader.leavePage(browser) }

    fun stop() {
        looks.keepOnly(emptySet())
        worker.stop()
    }

    /** Many calls in a row lead to one look, which then sees the newest state. */
    private fun lookIn(app: String, delayMillis: Long) = looks.make(app, delayMillis)

    private fun look(app: String) {
        if (app !in followed) return
        val window = windows.windowOf(app)
        if (window == null || !underway.add(app)) return lookIn(app, pauseFor(app))

        val startedAt = SystemClock.uptimeMillis()
        val activity = hints.activityIn(window.id)
        val page = hints.pageIn(window.id)
        worker.ask("read inside", work = { reader.read(app, window, activity, page) }) { answer ->
            underway -= app
            trace { "reads $app: ${answer ?: "no answer"}" }
            if (answer != null && app in followed) keep(app, answer, startedAt)
            if (answer == null && app in awaited) lookIn(app, pauseFor(app))
        }
    }

    private fun keep(app: String, answer: InsideReader.Answer, readAt: Long) {
        val before = known.put(app, Known(answer.inside, readAt))?.inside
        answer.lookAgainMillis?.let { lookIn(app, it) }
        if (awaited.remove(app) || before != answer.inside) onChange()
    }

    /** Web pages change all the time while they load, and a new address is worth waiting a moment for. */
    private fun pauseFor(app: String) = if (Browsers.isBrowser(app)) 250L else 120L
}
