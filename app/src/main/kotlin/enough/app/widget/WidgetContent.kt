package enough.app.widget

import kotlinx.serialization.Serializable

/** Everything the widget shows, in whole minutes. [validUntil] is when the owner's day ends, in Unix milliseconds. */
@Serializable
data class WidgetContent(
    val totalMinutes: Int,
    val closest: ClosestLimit?,
    val isBlocking: Boolean,
    val validUntil: Long,
) {
    /** After the day ended its numbers would be wrong, and a new day starts from nothing. */
    fun at(now: Long): WidgetContent = if (now < validUntil) this else copy(totalMinutes = 0, closest = null)
}

/** The daily limit with the least time left. [name] is what the owner calls it. */
@Serializable
data class ClosestLimit(val name: String, val minutesLeft: Int, val minutesPerDay: Int)
