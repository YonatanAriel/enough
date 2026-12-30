package enough.app.guard.read

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import enough.app.guard.Worker

/**
 * Knows which app a window belongs to. Events say so for free. Only when no event came is the app itself asked, away
 * from the main thread, because an app that is just starting can take seconds to answer. Android gives every window a
 * new number, and a newer event always replaces an older name.
 */
class OwnerNames(private val onFound: () -> Unit) {
    private val worker = Worker("owners")
    private val names = LinkedHashMap<Int, String>()
    private val questions = HashMap<Int, Int>()

    fun remember(event: AccessibilityEvent) {
        val name = event.packageName?.toString() ?: return
        val isNewScreen = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (isNewScreen && event.windowId >= 0) keep(event.windowId, name)
    }

    /** Null while the answer is on its way. */
    fun of(window: AccessibilityWindowInfo): String? = names[window.id] ?: null.also { ask(window) }

    /** Drops windows that are gone. */
    fun keepOnly(windows: List<AccessibilityWindowInfo>) {
        val ids = windows.mapTo(HashSet()) { it.id }
        questions.keys.retainAll(ids)
        if (names.size > MAX_NAMES) names.keys.retainAll(ids)
    }

    fun stop() = worker.stop()

    private fun ask(window: AccessibilityWindowInfo) {
        val asked = questions[window.id] ?: 0
        if (asked >= MAX_QUESTIONS) return
        questions[window.id] = asked + 1
        worker.ask("owner of a window", work = { window.root?.packageName?.toString() }) { name ->
            if (name != null && window.id !in names) {
                keep(window.id, name)
                onFound()
            }
        }
    }

    private fun keep(windowId: Int, name: String) {
        names[windowId] = name
    }

    private companion object {
        const val MAX_NAMES = 64

        /** A window that never answers, such as a protected one, must not be asked forever. */
        const val MAX_QUESTIONS = 10
    }
}
