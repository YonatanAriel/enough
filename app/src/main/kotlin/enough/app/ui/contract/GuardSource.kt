package enough.app.ui.contract

import enough.app.health.Disclosure
import enough.app.health.GuardHealth
import enough.app.health.SetupStep
import kotlinx.coroutines.flow.StateFlow

/** Whether blocking works. */
interface GuardSource {
    /** Null until the guard was asked for the first time. */
    val health: StateFlow<GuardHealth?>
}

/** What the phone still has to allow. */
interface SetupSource {
    /** Null until the phone was asked for the first time. */
    val steps: StateFlow<List<SetupStep>?>

    /** Opens the phone's settings as near to [step] as this phone lets an app go. */
    fun open(step: SetupStep)

    /** The owner says that a step is done which the phone doesn't report. */
    fun confirm(step: SetupStep)

    /** The owner read what a permission sees and said yes. It isn't asked again. */
    fun agree(disclosure: Disclosure)
}
