package enough.app.ui.time

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay

/** The present, to the minute. */
val LocalNow = compositionLocalOf<ZonedDateTime> { ZonedDateTime.now() }

/** Calls [onMinute] at the start of every minute while it is on the screen. */
@Composable
fun EveryMinute(onMinute: (ZonedDateTime) -> Unit) {
    LaunchedEffect(Unit) {
        while (true) {
            val now = ZonedDateTime.now()
            onMinute(now)
            delay(Duration.between(now, now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)).toMillis())
        }
    }
}
