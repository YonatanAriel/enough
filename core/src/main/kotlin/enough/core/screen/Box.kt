package enough.core.screen

/** Where something is on the screen, in pixels. */
data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)

    /** Percent of the width of [other] this box takes up. */
    fun widthShare(other: Box): Int = share(width, other.width)

    /** Percent of the height of [other] this box takes up. */
    fun heightShare(other: Box): Int = share(height, other.height)

    /** The part that lies inside [other]. */
    fun within(other: Box) =
        Box(maxOf(left, other.left), maxOf(top, other.top), minOf(right, other.right), minOf(bottom, other.bottom))

    private fun share(part: Int, whole: Int) = if (whole <= 0) 0 else (part * 100L / whole).toInt()
}
