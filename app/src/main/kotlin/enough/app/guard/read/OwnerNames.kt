package enough.app.guard.read

import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import enough.app.guard.Worker

/**
 * Knows which app a window belongs to. Events say so for free. Only when no event came is the app itself asked, away
 * from the main thread, because an app that is just starting can take seconds to answer.
 *
 * Android checks which app sent an event, but not whether the window in it is really that app's. So a second name for
 * the same window counts only when the window itself confirms it. Android never uses a window's number again.
 */
class OwnerNames(private val onAnswer: () -> Unit) {
    private val worker = Worker("owners")
    private val names = LinkedHashMap<Int, String>()
    private val disputed = HashSet<Int>()
    private val questions = HashMap<Int, Question>()

    /** False once a window had enough time to answer. Some never do, and nothing may wait for them forever. */
    val isNameOnItsWay: Boolean
        get() = questions.any { (window, question) -> window !in names && question.age() < PATIENCE_MILLIS }

    fun remember(event: AccessibilityEvent) {
        val name = event.packageName?.toString() ?: return
        val window = event.windowId
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || window < 0) return
        when (names[window]) {
            name -> Unit
            null -> names[window] = name
            else -> disputed += window
        }
    }

    /** Null while the answer is on its way. */
    fun of(window: AccessibilityWindowInfo): String? {
        if (window.id !in names || window.id in disputed) ask(window)
        return names[window.id]
    }

    fun millisToNextQuestion(): Long? = questions.values.filterNot { it.isOpen }.minOfOrNull { it.millisToNext() }

    /** Drops windows that are gone. */
    fun keepOnly(windows: List<AccessibilityWindowInfo>) {
        val ids = windows.mapTo(HashSet()) { it.id }
        questions.keys.removeAll { it !in ids || it in names && it !in disputed }
        if (names.size > MAX_NAMES) names.keys.retainAll(ids)
        disputed.retainAll(names.keys)
    }

    fun stop() = worker.stop()

    private fun ask(window: AccessibilityWindowInfo) {
        val question = questions.getOrPut(window.id, ::Question)
        if (question.isOpen || question.millisToNext() > 0) return
        question.isOpen = true
        worker.ask("owner of a window", work = { window.root?.packageName?.toString() }) { name ->
            question.close()
            if (name != null) settle(window.id, name)
            onAnswer()
        }
    }

    private fun settle(window: Int, name: String) {
        names[window] = name
        disputed -= window
        questions -= window
    }

    /** Asked again after longer and longer pauses, so a window that never answers costs next to nothing. */
    private class Question {
        private val firstAskedAt = SystemClock.uptimeMillis()
        private var nextAt = firstAskedAt
        var isOpen = false

        fun age() = SystemClock.uptimeMillis() - firstAskedAt

        fun millisToNext() = nextAt - SystemClock.uptimeMillis()

        fun close() {
            isOpen = false
            nextAt = SystemClock.uptimeMillis() + age().coerceIn(SHORTEST_PAUSE_MILLIS, LONGEST_PAUSE_MILLIS)
        }
    }

    private companion object {
        const val MAX_NAMES = 64
        const val PATIENCE_MILLIS = 5_000L
        const val SHORTEST_PAUSE_MILLIS = 200L
        const val LONGEST_PAUSE_MILLIS = 30_000L
    }
}
