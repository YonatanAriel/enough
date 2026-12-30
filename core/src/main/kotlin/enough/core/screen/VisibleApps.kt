package enough.core.screen

/** The apps in use: the one in front, others beside it, and videos floating above. */
data class VisibleApps(
    val front: String?,
    val beside: Set<String> = emptySet(),
    val floating: Set<String> = emptySet(),
) {
    val all: Set<String> get() = setOfNotNull(front) + beside + floating

    companion object {
        val NOTHING = VisibleApps(front = null)

        /**
         * Reads the window list. Returns null when it says nothing about apps, for example while only a keyboard or
         * the notification shade is reported. The caller then keeps what it knew before.
         */
        fun from(windows: List<ScreenWindow>): VisibleApps? {
            val apps = windows.filter { it.kind == ScreenWindow.Kind.APP && it.packageName != null }
            val floating = apps.filter { it.isFloatingVideo }
            val normal = apps - floating.toSet()
            val front = normal.firstOrNull { it.isFocused } ?: normal.firstOrNull { it.isActive } ?: normal.firstOrNull()
            if (front == null && floating.isEmpty()) return null

            return VisibleApps(
                front = front?.packageName,
                beside = normal.mapNotNull { it.packageName }.toSet() - setOfNotNull(front?.packageName),
                floating = floating.mapNotNull { it.packageName }.toSet(),
            )
        }
    }
}
