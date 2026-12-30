package enough.app.ui.contract

import enough.app.health.GuardHealth
import enough.app.health.SetupStep
import kotlinx.coroutines.flow.StateFlow

/** Whether blocking works. */
interface GuardSource {
    val health: StateFlow<GuardHealth>
}

/** What the phone still has to allow. */
interface SetupSource {
    val steps: StateFlow<List<SetupStep>>

    /** Opens the phone's settings as near to [step] as this phone lets an app go. */
    fun open(step: SetupStep)

    /** The owner says that a step is done which the phone doesn't report. */
    fun confirm(step: SetupStep)
}
