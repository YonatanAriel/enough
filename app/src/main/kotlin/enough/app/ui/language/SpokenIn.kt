package enough.app.ui.language

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import enough.app.data.Language
import enough.app.system.speaking
import java.util.Locale

val LocalLanguage = staticCompositionLocalOf { Language.HEBREW }

/**
 * Shows [content] in [language], whatever the phone speaks. Changing the language only draws the words again, so
 * nothing that was typed or opened is lost.
 */
@Composable
fun SpokenIn(language: Language, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val phone = LocalConfiguration.current
    val spoken = remember(context, phone, language) { SpokenContext(context, language) }
    CompositionLocalProvider(
        LocalContext provides spoken,
        LocalConfiguration provides spoken.resources.configuration,
        LocalLayoutDirection provides language.layoutDirection,
        LocalLanguage provides language,
        content = content,
    )
}

/** Wraps the activity instead of replacing it, because the back gesture and file pickers look for it. */
private class SpokenContext(activity: Context, language: Language) : ContextWrapper(activity) {
    private val spoken = activity.speaking(language).resources

    override fun getResources(): Resources = spoken
}

val Language.layoutDirection: LayoutDirection
    get() = if (this == Language.HEBREW) LayoutDirection.Rtl else LayoutDirection.Ltr

val Language.locale: Locale get() = Locale.forLanguageTag(tag)

val Language.other: Language get() = if (this == Language.HEBREW) Language.ENGLISH else Language.HEBREW
