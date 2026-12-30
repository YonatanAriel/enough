package enough.app.guard

import android.os.Handler
import android.os.Looper
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Does slow work on a thread of its own and brings the answer back to the main thread. */
class Worker(name: String) {
    private val main = Handler(Looper.getMainLooper())
    private val thread: ExecutorService = Executors.newSingleThreadExecutor { Thread(it, name) }

    /** Call this and [stop] on the main thread. [answer] gets null when the work failed. */
    fun <T : Any> ask(what: String, work: () -> T?, answer: (T?) -> Unit) = run(what) {
        val result = safely(what, work)
        main.post { if (!thread.isShutdown) safely("answer to $what") { answer(result) } }
    }

    fun run(what: String, work: () -> Unit) {
        if (!thread.isShutdown) thread.execute { safely(what, work) }
    }

    /** Finishes what was already asked for, then ends. */
    fun stop() = thread.shutdown()
}
