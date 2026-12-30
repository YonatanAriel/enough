package enough.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The colours of one theme, named after what they mean on the screen. */
@Immutable
data class Palette(
    val ground: Color,
    val sheet: Color,
    val ink: Color,
    val quietInk: Color,
    val outline: Color,
    /** Deep water: the strongest surface, for the one thing that matters most on a screen. */
    val deep: Color,
    val onDeep: Color,
    val onDeepQuiet: Color,
    /** The part of the day that has passed, and the part still ahead. */
    val band: Color,
    val bandAhead: Color,
    /** Time that was used. */
    val used: Color,
    /** Closed hours, and time on the day line that falls inside them. */
    val blocked: Color,
    /** The line at both ends of closed hours, where the dark fill alone wouldn't stand out. */
    val blockedEdge: Color,
    val onBlocked: Color,
    val blockedText: Color,
    /** Time that is left. */
    val left: Color,
    val onLeft: Color,
)

val LightPalette = Palette(
    ground = Color(0xFFE9EFF0),
    sheet = Color(0xFFFAFCFC),
    ink = Color(0xFF10262A),
    quietInk = Color(0xFF466166),
    outline = Color(0xFF6F898D),
    deep = Color(0xFF0E3A40),
    onDeep = Color(0xFFF2F7F7),
    onDeepQuiet = Color(0xFFA9C4C6),
    band = Color(0xFFC6D7D9),
    bandAhead = Color(0xFFD8E4E5),
    used = Color(0xFF0E3A40),
    blocked = Color(0xFF6A2C5B),
    blockedEdge = Color(0xFF6A2C5B),
    onBlocked = Color(0xFFF3DDEC),
    blockedText = Color(0xFF6A2C5B),
    left = Color(0xFFEDA420),
    onLeft = Color(0xFF10262A),
)

val DarkPalette = Palette(
    ground = Color(0xFF0A2226),
    sheet = Color(0xFF123238),
    ink = Color(0xFFDCE8E8),
    quietInk = Color(0xFF9DB8BA),
    outline = Color(0xFF6F9095),
    deep = Color(0xFF1B4950),
    onDeep = Color(0xFFF2F7F7),
    onDeepQuiet = Color(0xFFB5CED0),
    band = Color(0xFF1D464D),
    bandAhead = Color(0xFF153A40),
    used = Color(0xFFB9D6D8),
    blocked = Color(0xFF96558A),
    blockedEdge = Color(0xFFDDA5CF),
    onBlocked = Color(0xFFFBEAF6),
    blockedText = Color(0xFFDDA5CF),
    left = Color(0xFFEDA420),
    onLeft = Color(0xFF10262A),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }
