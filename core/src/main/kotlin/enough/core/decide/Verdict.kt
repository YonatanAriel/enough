package enough.core.decide

import enough.core.rules.Rule
import enough.core.rules.Section
import java.time.ZonedDateTime

/** The answer to "may this be on the screen now?" */
sealed interface Verdict {

    /** Nothing changes before [recheckAt]. When [blocksAt] is set, a rule takes effect at that moment. */
    data class Allowed(val recheckAt: ZonedDateTime?, val blocksAt: ZonedDateTime? = null, val rule: Rule? = null) : Verdict

    /** [reopensAt] is null when only changing the rule will open it again. */
    data class Blocked(val rule: Rule, val reason: Reason, val reopensAt: ZonedDateTime?) : Verdict

    /** The app may stay open, but not this part of it. */
    data class SectionBlocked(val section: Section) : Verdict

    enum class Reason { DAILY_LIMIT, BLOCKED_HOURS }
}
