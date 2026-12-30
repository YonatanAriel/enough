package enough.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import enough.app.R

private val Plex = FontFamily(
    Font(R.font.plex_hebrew_regular, FontWeight.Normal),
    Font(R.font.plex_hebrew_semibold, FontWeight.SemiBold),
)

private val Karantina = FontFamily(
    Font(R.font.karantina_regular, FontWeight.Normal),
    Font(R.font.karantina_bold, FontWeight.Bold),
)

private fun plex(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Plex, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

/** Words. Five sizes are enough for every screen; the roles left out fall back to the nearest one. */
val AppTypography = Typography(
    displayLarge = plex(32, 38, FontWeight.SemiBold),
    displayMedium = plex(32, 38, FontWeight.SemiBold),
    displaySmall = plex(32, 38, FontWeight.SemiBold),
    headlineLarge = plex(26, 32, FontWeight.SemiBold),
    headlineMedium = plex(26, 32, FontWeight.SemiBold),
    headlineSmall = plex(26, 32, FontWeight.SemiBold),
    titleLarge = plex(19, 26, FontWeight.SemiBold),
    titleMedium = plex(19, 26, FontWeight.SemiBold),
    titleSmall = plex(16, 24, FontWeight.SemiBold),
    bodyLarge = plex(16, 24),
    bodyMedium = plex(14, 20),
    bodySmall = plex(14, 20),
    labelLarge = plex(16, 24, FontWeight.SemiBold),
    labelMedium = plex(13, 18),
    labelSmall = plex(13, 18),
)

/**
 * Big times. The tall, narrow figures are kept for this alone, so that a time is recognised at a glance. The smaller
 * sizes use the lighter weight, because the holes in the bold figures close up.
 */
object TimeType {
    val huge = karantina(80, 68, FontWeight.Bold)
    val large = karantina(52, 46, FontWeight.Normal)
    val small = karantina(30, 28, FontWeight.Normal)

    private fun karantina(size: Int, line: Int, weight: FontWeight) =
        TextStyle(fontFamily = Karantina, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)
}
