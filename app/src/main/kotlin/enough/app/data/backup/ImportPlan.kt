package enough.app.data.backup

import enough.app.data.AppSettings
import enough.core.challenge.ChallengeText
import enough.core.rules.EditedRules
import enough.core.rules.RuleEditor
import enough.core.rules.RuleSet
import enough.core.rules.Strictness
import enough.core.usage.UsageRecord
import java.time.ZonedDateTime

/** What reading a backup would do. Nothing happens until it is applied. */
data class ImportPlan(
    val rules: RuleSet,
    val settings: AppSettings,
    val history: UsageRecord,
    /** The present text has to be typed first, because something would be less blocked than now. */
    val needsText: Boolean,
) {
    companion object {
        /**
         * Rules and settings are replaced, history is added to. Whether blocking is on stays as it is. Null when the
         * file holds more rules than there is room for.
         */
        fun of(backup: Backup, rules: RuleSet, settings: AppSettings, now: ZonedDateTime): ImportPlan? {
            val newSettings = backup.settings.usable(settings)
            val isShorterText = Strictness.isShorterText(settings.challengeLength, newSettings.challengeLength)
            fun plan(rules: RuleSet, needsText: Boolean) =
                ImportPlan(rules, newSettings, backup.history(now), needsText || isShorterText)

            return when (val edited = RuleEditor().edit(rules, backup.rules.copy(paused = rules.paused), now)) {
                is EditedRules.Free -> plan(edited.rules, needsText = false)
                is EditedRules.NeedsText -> plan(edited.rules, needsText = true)
                is EditedRules.TooMuch -> null
            }
        }

        /**
         * Values the screens never offer, like a text without letters, are replaced by the present ones. What is
         * recorded or sent, and when the alert comes, are decided on this phone and never by a file.
         */
        private fun AppSettings.usable(present: AppSettings) = copy(
            challengeLength = challengeLength.takeIf { it in ChallengeText.lengths } ?: present.challengeLength,
            alertWhenStopped = present.alertWhenStopped,
            quietAlertsAtNight = present.quietAlertsAtNight,
            recordSites = present.recordSites,
            syncSites = present.syncSites,
            nudgeMinutes = nudgeMinutes?.takeIf { it in 1..MINUTES_PER_DAY },
        )

        private const val MINUTES_PER_DAY = 24 * 60
    }
}
