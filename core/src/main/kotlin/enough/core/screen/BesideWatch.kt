package enough.core.screen

/**
 * Tells two apps side by side from one app replacing another. While an app opens over another one, both are visible
 * for a moment, and the one that leaves must not count as open any more. Over a home screen there is nothing to
 * confuse, so an app that is just opening counts at once.
 */
class BesideWatch {
    private val since = HashMap<String, Long>()

    /** How long after the last look an app that was left out for now will count. Null when none was. */
    var millisToSettle: Long? = null
        private set

    fun settle(seen: VisibleApps, homeScreens: Set<String>, nowMillis: Long): VisibleApps {
        since.keys.retainAll(seen.beside)
        seen.beside.forEach { since.putIfAbsent(it, nowMillis) }
        if (seen.front == null || seen.front in homeScreens) return seen.also { millisToSettle = null }

        val (settled, unsettled) = seen.beside.partition { nowMillis - since.getValue(it) >= SETTLE_MILLIS }
        millisToSettle = unsettled.minOfOrNull { since.getValue(it) + SETTLE_MILLIS - nowMillis }
        return seen.copy(beside = settled.toSet())
    }

    private companion object {
        const val SETTLE_MILLIS = 700L
    }
}
