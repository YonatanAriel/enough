package enough.app.parts

import android.content.Context
import enough.app.health.Disclosure
import enough.app.health.SetupStep
import enough.app.health.SetupStep.State

/** What the owner said during setup: steps that are done although the phone doesn't tell, and permissions agreed to. */
internal class OwnerTicks(context: Context) {
    private val saved = context.getSharedPreferences("setup", Context.MODE_PRIVATE)

    fun confirm(step: SetupStep) = add(CONFIRMED, step.id)

    fun agree(disclosure: Disclosure) = add(AGREED, disclosure.name)

    /** Where the phone does tell, its answer counts and not an old tick. */
    fun applyTo(step: SetupStep): SetupStep = step.copy(
        state = if (step.state == State.UNKNOWN && step.id in read(CONFIRMED)) State.DONE else step.state,
        disclosure = step.disclosure?.takeIf { it.name !in read(AGREED) },
    )

    private fun read(name: String): Set<String> = saved.getStringSet(name, null).orEmpty()

    private fun add(name: String, tick: String) = saved.edit().putStringSet(name, read(name) + tick).apply()

    private companion object {
        const val CONFIRMED = "confirmed"
        const val AGREED = "agreed"
    }
}
