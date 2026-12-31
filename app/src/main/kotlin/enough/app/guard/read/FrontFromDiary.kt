package enough.app.guard.read

import android.content.Context
import enough.app.data.SystemUsage
import enough.app.guard.Worker

/**
 * A second source for the name of the app in front: Android's own diary. Only for a window that never says whose it
 * is. Without usage access there is no answer, and the window stays without a name.
 */
class FrontFromDiary(context: Context, private val onAnswer: () -> Unit) {
    private class Question(var answer: String? = null)

    private val worker = Worker("diary")
    private val diary by lazy { SystemUsage(context) }
    private var question: Question? = null

    /** Null while the answer is on its way, and when there is none. */
    fun name(): String? = (question ?: ask()).answer

    /** Call when something else is in front, because the answer was only about that one moment. */
    fun forget() {
        question = null
    }

    fun stop() = worker.stop()

    private fun ask() = Question().also { asked ->
        question = asked
        worker.ask("app in front", work = { diary.appInFront() }) { name ->
            asked.answer = name
            if (name != null) onAnswer()
        }
    }
}
