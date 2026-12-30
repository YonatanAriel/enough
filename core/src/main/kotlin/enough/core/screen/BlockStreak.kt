package enough.core.screen

/** Counts tapping a closed app again and again as one block. */
class BlockStreak {
    private val lastSeen = HashMap<Any, Long>()

    /** True when [block] wasn't seen during the last half minute. */
    fun isNew(block: Any, nowMillis: Long): Boolean {
        lastSeen.values.removeAll { nowMillis - it > PAUSE_MILLIS }
        return lastSeen.put(block, nowMillis) == null
    }

    private companion object {
        const val PAUSE_MILLIS = 30_000L
    }
}
