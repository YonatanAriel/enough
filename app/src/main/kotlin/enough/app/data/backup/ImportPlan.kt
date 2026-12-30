package enough.app.data.backup

import enough.app.data.AppSettings
import enough.core.challenge.ChallengeText
import enough.core.rules.EditedRules
import enough.core.rules.Rule
import enough.core.rules.RuleChange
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
    val addedRules: List<Rule>,
    val changedRules: List<Rule>,
    val removedRules: List<Rule>,
    /** Minutes after midnight, or null when the start of the day stays. */
    val newDayStart: Int?,
    /** The present text has to be typed first, because something would be less blocked than now. */
    val needsText: Boolean,
) {
    companion object {
        /** Rules and settings are replaced, history is added to. Whether blocking is on stays as it is. */
        fun of(backup: Backup, rules: RuleSet, settings: AppSettings, now: ZonedDateTime): ImportPlan {
            val wanted = RuleChange.ReplaceAll(backup.rules.copy(paused = rules.paused))
            val edited = RuleEditor().edit(rules, wanted, now)
            val newSettings = backup.settings.usable(settings)
            val before = rules.rules.associateBy(Rule::id)
            val after = edited.rules.rules.associateBy(Rule::id)
            return ImportPlan(
                rules = edited.rules,
                settings = newSettings,
                history = backup.history(),
                addedRules = after.values.filter { it.id !in before },
                changedRules = after.values.filter { rule -> before[rule.id].let { it != null && it != rule } },
                removedRules = before.values.filter { it.id !in after },
                newDayStart = edited.rules.dayStartMinute.takeIf { it != rules.dayStartMinute },
                needsText = edited is EditedRules.NeedsText ||
                    Strictness.isShorterText(settings.challengeLength, newSettings.challengeLength),
            )
        }

        /** Values the screens never offer, like a text without letters, are replaced by the present ones. */
        private fun AppSettings.usable(present: AppSettings) = copy(
            challengeLength = challengeLength.takeIf { it in ChallengeText.lengths } ?: present.challengeLength,
            nudgeMinutes = nudgeMinutes?.takeIf { it in 1..MINUTES_PER_DAY },
        )

        private const val MINUTES_PER_DAY = 24 * 60
    }
}
