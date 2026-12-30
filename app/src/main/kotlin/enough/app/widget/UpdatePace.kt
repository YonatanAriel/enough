package enough.app.widget

/** Keeps the widget from being redrawn more than once a minute. Only blocking going on or off can't wait. */
class UpdatePace {
    private var shown: WidgetContent? = null
    private var shownAt = 0L

    /** [now] is a clock that only moves forward, in milliseconds. A true answer counts as shown. */
    fun allows(content: WidgetContent, now: Long): Boolean {
        val last = shown
        val isDue = last == null ||
            content.isBlocking != last.isBlocking ||
            (content != last && now - shownAt >= MINUTE_MILLIS)
        if (isDue) {
            shown = content
            shownAt = now
        }
        return isDue
    }

    /** The next content is shown at once, whatever it is. */
    fun reset() {
        shown = null
    }

    private companion object {
        const val MINUTE_MILLIS = 60_000L
    }
}
