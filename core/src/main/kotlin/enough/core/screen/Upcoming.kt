package enough.core.screen

import enough.core.decide.Verdict.Allowed
import enough.core.rules.Rule
import java.time.Duration
import java.time.ZonedDateTime

/** What the rules will do next to the things that are open now. */
class Upcoming(private val allowed: Collection<Allowed>, private val now: ZonedDateTime) {

    /** The rule to warn about at this moment, if any. */
    fun ruleToWarnAbout(): Rule? = allowed.firstOrNull {
        it.blocksAt != null && now.millisTo(it.blocksAt) in WARN_FROM_MILLIS..WARN_BEFORE_MILLIS
    }?.rule

    /**
     * When it's worth looking again, or null when nothing changes by itself. Two apps that share a limit use it up
     * twice as fast, so with several things open the first look comes earlier and then corrects itself.
     */
    fun millisToNextLook(): Long? {
        val moments = allowed.flatMap { listOfNotNull(it.recheckAt, it.blocksAt?.minus(WARN_BEFORE)) }
        // A few milliseconds late is better than early, which would need another look.
        return moments.map { now.millisTo(it) }.filter { it > 0 }.minOrNull()?.let { it / allowed.size + MARGIN_MILLIS }
    }

    private fun ZonedDateTime.millisTo(other: ZonedDateTime) = Duration.between(this, other).toMillis()

    private companion object {
        const val WARN_BEFORE_MILLIS = 60_000L
        const val MARGIN_MILLIS = 5L
        val WARN_BEFORE: Duration = Duration.ofMillis(WARN_BEFORE_MILLIS)

        /** A look can come a little late. An app opened with less time left gets no warning. */
        const val WARN_FROM_MILLIS = 55_000L
    }
}
