package enough.app.ui.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.app.ui.language.LocalLanguage
import enough.app.ui.language.fullName
import enough.app.ui.language.weekInOrder
import enough.core.rules.DailyLimit
import enough.core.rules.Rule

/** What a rule does, for example "Instagram: up to 30 minutes a day. Closed from 22:00 to 07:00, every day." */
@Composable
fun ruleSentence(rule: Rule): String {
    val names = targetNames(rule)
    val closed = rule.blockedHours.filter { it.days.isNotEmpty() }.mapIndexed { index, hours ->
        val isFirst = index == 0 && rule.limit == null
        stringResource(if (isFirst) R.string.sentence_starts_closed else R.string.sentence_closed, hoursWords(hours))
    }
    val parts = listOfNotNull(rule.limit?.let { limitWords(it, names.size) }) + closed
    val text = parts.joinToString(" ")
    return if (names.isEmpty()) text else stringResource(R.string.sentence, listed(names), text)
}

@Composable
private fun limitWords(limit: DailyLimit, targets: Int): String {
    val duration = durationWords(limit.minutes)
    val usual = when {
        limit.minutes == 0 -> stringResource(R.string.sentence_limit_none)
        targets < 2 -> stringResource(R.string.sentence_limit, duration)
        limit.shared -> stringResource(R.string.sentence_limit_shared, duration)
        else -> stringResource(R.string.sentence_limit_each, duration)
    }
    val exceptions = weekInOrder().filter { limit.minutesOn(it) != limit.minutes }
    if (exceptions.isEmpty()) return usual
    val language = LocalLanguage.current
    val list = exceptions.map { day ->
        stringResource(R.string.sentence_exception, day.fullName(language), durationWords(limit.minutesOn(day)))
    }
    return "$usual " + stringResource(R.string.sentence_exceptions, list.joinToString())
}
