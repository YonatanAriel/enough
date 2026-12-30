package enough.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

/** Colours, type and shapes for everything inside [content]. */
@Composable
fun EnoughTheme(isDark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (isDark) DarkPalette else LightPalette
    MaterialTheme(
        colorScheme = palette.toColorScheme(isDark),
        typography = AppTypography,
        shapes = AppShapes,
    ) {
        CompositionLocalProvider(
            LocalPalette provides palette,
            LocalContentColor provides palette.ink,
            LocalTextStyle provides AppTypography.bodyLarge,
            content = content,
        )
    }
}

/** Shortcut for the colours in use. */
val palette: Palette
    @Composable @ReadOnlyComposable
    get() = LocalPalette.current

/** Two radii only: a slight one for things on the page, a larger one for what lies above it. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

/** Material's ready-made parts (switches, dialogs, text fields) take their colours from here. */
private fun Palette.toColorScheme(isDark: Boolean): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    val strong = if (isDark) ink else deep
    val onStrong = if (isDark) ground else onDeep
    return base.copy(
        primary = strong,
        onPrimary = onStrong,
        primaryContainer = deep,
        onPrimaryContainer = onDeep,
        secondary = strong,
        onSecondary = onStrong,
        secondaryContainer = deep,
        onSecondaryContainer = onDeep,
        tertiary = left,
        onTertiary = onLeft,
        background = ground,
        onBackground = ink,
        surface = ground,
        onSurface = ink,
        surfaceVariant = band,
        onSurfaceVariant = quietInk,
        surfaceContainerLowest = sheet,
        surfaceContainerLow = sheet,
        surfaceContainer = sheet,
        surfaceContainerHigh = sheet,
        surfaceContainerHighest = bandAhead,
        surfaceTint = sheet,
        inverseSurface = deep,
        inverseOnSurface = onDeep,
        inversePrimary = left,
        outline = outline,
        outlineVariant = band,
        error = blockedText,
        onError = if (isDark) ground else onDeep,
    )
}
