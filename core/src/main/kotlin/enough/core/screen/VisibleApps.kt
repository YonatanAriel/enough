package enough.core.screen

import enough.core.screen.ScreenWindow.Kind

/**
 * The apps in use: the one in front, others beside it, and videos floating above. Apps in [small] are in front or
 * beside too, but only in a small window over something else.
 */
data class VisibleApps(
    val front: String?,
    val beside: Set<String> = emptySet(),
    val floating: Set<String> = emptySet(),
    val small: Set<String> = emptySet(),
) {
    val all: Set<String> get() = setOfNotNull(front) + beside + floating

    companion object {
        val NOTHING = VisibleApps(front = null)

        /** A split half fills the screen in one direction. A small window fills it in neither. */
        private const val SMALL_PERCENT = 90

        /**
         * Reads the window list. Returns null when it says nothing about apps, for example while only a keyboard or
         * the notification shade is reported. The caller then keeps what it knew before.
         */
        fun from(windows: List<ScreenWindow>, screen: Box? = null): VisibleApps? {
            val apps = windows.filter { it.kind == Kind.APP && it.packageName != null }
            val (floating, normal) = apps.partition { it.isFloatingVideo }
            val front = normal.firstOrNull { it.isFocused }
                ?: normal.firstOrNull { it.isActive }
                ?: normal.firstOrNull()
            if (front == null && floating.isEmpty()) return null

            val shown = normal.groupBy { it.packageName!! }
            return VisibleApps(
                front = front?.packageName,
                beside = shown.keys - setOfNotNull(front?.packageName),
                floating = floating.mapNotNull { it.packageName }.toSet(),
                small = shown.filterValues { all -> screen != null && all.all { it.isSmallOn(screen) } }.keys,
            )
        }

        private fun ScreenWindow.isSmallOn(screen: Box) =
            box != null && box.widthShare(screen) < SMALL_PERCENT && box.heightShare(screen) < SMALL_PERCENT
    }
}
