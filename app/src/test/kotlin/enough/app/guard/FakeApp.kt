@file:Suppress("DEPRECATION")

package enough.app.guard

import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import kotlin.random.Random
import org.robolectric.Shadows.shadowOf

/** What an app on the [FakePhone] shows, as the parts that can be read: the end of a name, and a text. */
typealias Parts = Map<String, String?>

/**
 * An open app that answers to Back, Home and links the way a real one does: a moment later. All the while it reports
 * changes at random times. Some apps hardly ever do, others all the time, and only some of them move windows as well.
 */
class FakeApp(
    private val phone: FakePhone,
    private val name: String,
    first: Parts,
    seed: Int,
    private val answers: Answers,
) {
    /** What the screen shows after each kind of step. Null means that nothing happens. */
    class Answers(val back: (Parts) -> Parts? = { null }, val link: (Parts) -> Parts? = { null })

    private val random = Random(seed)
    private val noisePercent = NOISE_PERCENTS[seed % NOISE_PERCENTS.size]
    private val noises = if (seed % 2 == 0) INSIDE else INSIDE + AccessibilityEvent.TYPE_WINDOWS_CHANGED
    private val coming = ArrayList<Pair<Long, Parts>>()
    private var pressesSeen = 0
    private var clock = 0L
    private var shown = first

    var links = 0
        private set
    var isHome = false
        private set
    val backs: Int get() = phone.pressed.count { it == GLOBAL_ACTION_BACK }
    val homes: Int get() = phone.pressed.count { it == GLOBAL_ACTION_HOME }

    init {
        phone.show(window())
    }

    fun shows(part: String, text: String? = null) = !isHome && part in shown && (text == null || shown[part] == text)

    fun change(parts: Parts) {
        shown = parts
        phone.show(window())
    }

    fun live(millis: Long) = repeat((millis / TICK).toInt()) {
        phone.pass(TICK, patience = 1)
        clock += TICK
        answer()
        if (!isHome && random.nextInt(100) < noisePercent) phone.event(noises.random(random), name)
    }

    private fun answer() {
        phone.pressed.drop(pressesSeen).forEach { press ->
            if (press == GLOBAL_ACTION_HOME) goHome() else schedule(answers.back(shown))
        }
        pressesSeen = phone.pressed.size
        while (shadowOf(phone.service).nextStartedActivity != null) {
            links++
            schedule(answers.link(shown))
        }
        coming.filter { it.first <= clock }.forEach { change(it.second) }
        coming.removeAll { it.first <= clock }
    }

    private fun schedule(next: Parts?) {
        if (next != null) coming += clock + LATENCY.random(random) to next
    }

    private fun goHome() {
        isHome = true
        phone.show(phone.window(HOME_SCREEN))
    }

    private fun window(): AccessibilityWindowInfo {
        val root: AccessibilityNodeInfo = phone.node(name)
        shown.forEach { (part, text) ->
            shadowOf(root).addChild(phone.node(name, "$name:id/$part").apply { this.text = text })
        }
        return phone.window(name, root = root)
    }

    private companion object {
        const val TICK = 50L
        val NOISE_PERCENTS = listOf(5, 40, 10, 2, 80)
        val LATENCY = 50L..350L
        val INSIDE = listOf(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, AccessibilityEvent.TYPE_VIEW_SCROLLED)
    }
}
