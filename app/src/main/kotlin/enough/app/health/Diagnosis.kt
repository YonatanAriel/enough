package enough.app.health

/** What can be seen of the guard from outside. */
data class GuardSigns(
    /** Android's settings say that it is on. That alone proves nothing: a crashed guard still looks on. */
    val isSwitchedOn: Boolean,
    val answers: Boolean,
    val wasEverConnected: Boolean,
    val isPaused: Boolean,
    val goodbye: Goodbye,
)

/**
 * Android says goodbye to a service that is switched off, and nothing to one that is killed. It may also say goodbye
 * for reasons of its own, so this counts only together with [GuardSigns.isSwitchedOn].
 */
enum class Goodbye {
    NONE,

    /** Seconds after it was switched on, on a phone whose own security app is known to do that. */
    AT_ONCE,
    SAID,
}

/** Why the guard isn't running although the owner wants it to. */
enum class StopCause {
    /** Switched on but not running. Android calls it crashed and doesn't start it again. */
    ON_BUT_SILENT,

    /** Gone from the list with no goodbye, as after a force stop. */
    REMOVED,
    SWITCHED_OFF_AT_ONCE,
}

/** [cause] is set only when the guard has [GuardHealth.STOPPED]. */
data class Diagnosis(val health: GuardHealth, val cause: StopCause? = null)

fun GuardSigns.diagnose(): Diagnosis = when {
    answers -> Diagnosis(if (isPaused) GuardHealth.PAUSED else GuardHealth.RUNNING)
    !isSwitchedOn && !wasEverConnected -> Diagnosis(GuardHealth.NOT_SET_UP)
    !isSwitchedOn && goodbye == Goodbye.SAID -> Diagnosis(GuardHealth.OFF_BY_OWNER)
    isPaused -> Diagnosis(GuardHealth.PAUSED)
    isSwitchedOn -> stopped(StopCause.ON_BUT_SILENT)
    goodbye == Goodbye.AT_ONCE -> stopped(StopCause.SWITCHED_OFF_AT_ONCE)
    else -> stopped(StopCause.REMOVED)
}

private fun stopped(cause: StopCause) = Diagnosis(GuardHealth.STOPPED, cause)
