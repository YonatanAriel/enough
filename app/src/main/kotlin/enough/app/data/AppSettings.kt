package enough.app.data

import enough.core.challenge.ChallengeText
import kotlinx.serialization.Serializable

/** Preferences that don't decide what is blocked. */
@Serializable
data class AppSettings(
    val language: Language = Language.HEBREW,
    val challengeLength: Int = ChallengeText.DEFAULT_LENGTH,
    val warnBeforeLimit: Boolean = true,
    val showStatus: Boolean = true,
    val alertWhenStopped: Boolean = true,
    val quietAlertsAtNight: Boolean = false,
    /** Reminds after this many minutes in one app without a break. Null is off. */
    val nudgeMinutes: Int? = null,
    val weeklySummary: Boolean = true,
    val recordSites: Boolean = true,
)

@Serializable
enum class Language(val tag: String) { HEBREW("iw"), ENGLISH("en") }
