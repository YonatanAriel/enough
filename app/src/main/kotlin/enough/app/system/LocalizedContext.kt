package enough.app.system

import android.content.Context
import android.content.res.Configuration
import android.text.BidiFormatter
import enough.app.data.Language
import java.util.Locale

/** The app's own language, whatever the phone's language is. Switching needs no restart. */
fun Context.speaking(language: Language): Context {
    val configuration = Configuration(resources.configuration)
    val locale = Locale.forLanguageTag(language.tag)
    configuration.setLocale(locale)
    configuration.setLayoutDirection(locale)
    return createConfigurationContext(configuration)
}

/** Keeps a name in Latin letters from scrambling a Hebrew sentence, and the other way round. */
fun Context.isolated(text: String): String =
    BidiFormatter.getInstance(resources.configuration.locales[0]).unicodeWrap(text)
