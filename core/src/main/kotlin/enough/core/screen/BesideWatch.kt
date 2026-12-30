package enough.core.screen

/**
 * Tells two apps side by side from one app replacing another. While an app opens over another one, both are visible
 * for a moment, and the one that leaves must not count as open any more. Over a home screen there is nothing to
 * confuse, so an app that is just opening counts at once.
 */
class BesideWatch(private val homeScreens: Set<String>) {
    private val since = HashMap<String, Long>()

    /** True when an app was left out for now and it's worth looking again after [SETTLE_MILLIS]. */
    var isUnsettled = false
        private set

    fun settle(seen: VisibleApps, nowMillis: Long): VisibleApps {
        since.keys.retainAll(seen.beside)
        seen.beside.forEach { since.putIfAbsent(it, nowMillis) }
        if (seen.front == null || seen.front in homeScreens) return seen.also { isUnsettled = false }

        val settled = seen.beside.filterTo(HashSet()) { nowMillis - since.getValue(it) >= SETTLE_MILLIS }
        isUnsettled = settled.size < seen.beside.size
        return seen.copy(beside = settled)
    }

    companion object {
        const val SETTLE_MILLIS = 700L
    }
}
