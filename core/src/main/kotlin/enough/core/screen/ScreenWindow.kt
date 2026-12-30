package enough.core.screen

/** One window as Android reports it, without anything that belongs to Android's own classes. */
data class ScreenWindow(
    val packageName: String?,
    val kind: Kind,
    val isFocused: Boolean = false,
    val isActive: Boolean = false,
    val isFloatingVideo: Boolean = false,
    val box: Box? = null,
) {
    enum class Kind { APP, KEYBOARD, SYSTEM, OUR_COVER, OTHER }
}
