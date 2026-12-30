package enough.app.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.Heading
import enough.app.ui.components.LeftToRight
import enough.app.ui.components.pageMargin
import enough.app.ui.contract.WeekTotals
import enough.app.ui.theme.palette
import enough.app.ui.words.durationWords

/** This week beside the same part of last week, so that a week that has just begun is compared fairly. */
@Composable
fun WeekBars(weeks: WeekTotals) {
    val longest = maxOf(weeks.thisWeek, weeks.lastWeekUntilNow, 1).toFloat()
    Column(Modifier.pageMargin(), Arrangement.spacedBy(12.dp)) {
        Heading(stringResource(R.string.weeks_title))
        WeekBar(R.string.this_week, weeks.thisWeek, weeks.thisWeek / longest, palette.used)
        WeekBar(R.string.last_week, weeks.lastWeekUntilNow, weeks.lastWeekUntilNow / longest, palette.outline)
    }
}

@Composable
private fun WeekBar(name: Int, seconds: Long, share: Float, color: Color) {
    Column(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(4.dp)) {
        Text(stringResource(name, durationWords((seconds / 60).toInt())))
        ShareBar(share, color)
    }
}

/** A thin bar for comparing rows with each other. */
@Composable
fun ShareBar(share: Float, color: Color) {
    LeftToRight {
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth(share.coerceIn(0.01f, 1f)).height(10.dp).clip(BAR_END).background(color))
        }
    }
}

private val BAR_END = RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)
