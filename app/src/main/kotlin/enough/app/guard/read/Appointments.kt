package enough.app.guard.read

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import enough.app.guard.safely

/** One appointment per name. An earlier one replaces a later one, never the other way round. */
class Appointments(private val keep: (String) -> Unit) {
    private class Appointment(val dueAt: Long, val run: Runnable)

    private val handler = Handler(Looper.getMainLooper())
    private val made = HashMap<String, Appointment>()

    fun make(name: String, delayMillis: Long) {
        val dueAt = SystemClock.uptimeMillis() + delayMillis
        made[name]?.let { if (it.dueAt <= dueAt) return else handler.removeCallbacks(it.run) }
        val run = Runnable {
            made -= name
            safely("look inside") { keep(name) }
        }
        made[name] = Appointment(dueAt, run)
        handler.postDelayed(run, delayMillis)
    }

    fun keepOnly(names: Set<String>) {
        (made.keys - names).forEach { name -> made.remove(name)?.let { handler.removeCallbacks(it.run) } }
    }
}
