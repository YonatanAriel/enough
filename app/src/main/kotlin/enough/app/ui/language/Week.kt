package enough.app.ui.language

import androidx.compose.runtime.Composable
import enough.app.data.Language
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** The days in the order the owner reads them. */
@Composable
fun weekInOrder(): List<DayOfWeek> = weekStartingOn(firstDayOfWeek(LocalLanguage.current, Locale.getDefault()))

fun weekStartingOn(first: DayOfWeek): List<DayOfWeek> = List(DayOfWeek.entries.size) { first.plus(it.toLong()) }

/** Sunday in Hebrew and in Israel, otherwise whatever is usual where the phone lives. */
fun firstDayOfWeek(language: Language, phone: Locale): DayOfWeek =
    if (language == Language.HEBREW || phone.country == "IL") DayOfWeek.SUNDAY else WeekFields.of(phone).firstDayOfWeek

/** One or two letters, for a chip. */
fun DayOfWeek.chipName(language: Language): String =
    getDisplayName(if (language == Language.HEBREW) TextStyle.NARROW else TextStyle.SHORT, language.locale)

fun DayOfWeek.fullName(language: Language): String {
    val name = getDisplayName(TextStyle.FULL, language.locale)
    return if (language == Language.HEBREW) name.removePrefix("יום ") else name
}
