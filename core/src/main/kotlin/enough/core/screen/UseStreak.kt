package enough.core.screen

/**
 * Measures how long one app has been used without a break. A quick look at something else, or a screen that was dark
 * for a few seconds, is no break.
 */
class UseStreak {
    private var app: String? = null
    private var front: String? = null
    private var usedMillis = 0L
    private var remindedAtMillis = 0L
    private var lastLook = 0L
    private var awaySince = 0L

    /** Call on every look. [newFront] is null while nothing that counts is in front. */
    fun see(newFront: String?, nowMillis: Long) {
        if (front == app) usedMillis += nowMillis - lastLook
        if (front == app && newFront != app) awaySince = nowMillis
        val hadBreak = newFront != app && nowMillis - awaySince >= BREAK_MILLIS
        val cameBackLate = newFront == app && front != app && nowMillis - awaySince >= BREAK_MILLIS
        if (newFront != null && (app == null || hadBreak || cameBackLate)) start(newFront)
        front = newFront
        lastLook = nowMillis
    }

    /** Time until it's worth looking again, or null when nothing is in use. Reminds when [isDue]. */
    fun millisToNextLook(everyMillis: Long): Long? = when (front) {
        null -> null
        app -> remindedAtMillis + everyMillis - usedMillis
        else -> BREAK_MILLIS - (lastLook - awaySince)
    }

    fun isDue(everyMillis: Long): Boolean =
        front != null && front == app && usedMillis - remindedAtMillis >= everyMillis

    /** Notes that the owner was reminded, and returns how long the streak is. */
    fun reminded(): Long {
        remindedAtMillis = usedMillis
        return usedMillis
    }

    private fun start(newApp: String) {
        app = newApp
        usedMillis = 0
        remindedAtMillis = 0
    }

    private companion object {
        const val BREAK_MILLIS = 60_000L
    }
}
