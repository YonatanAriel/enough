package enough.app.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetContentTest {
    private val evening = WidgetContent(
        totalMinutes = 200,
        closest = ClosestLimit("News", minutesLeft = 3, minutesPerDay = 30),
        isBlocking = true,
        validUntil = 1_000,
    )

    @Test
    fun `numbers count until the day ends`() {
        assertEquals(evening, evening.at(999))
    }

    @Test
    fun `yesterday's numbers are not shown today`() {
        assertEquals(evening.copy(totalMinutes = 0, closest = null), evening.at(1_000))
    }
}
