package enough.app.parts

import android.content.Context
import enough.app.data.Language
import enough.app.health.Disclosure
import enough.app.health.SetupStep
import enough.app.health.setup.SetupSteps
import enough.app.health.setup.openFirst
import enough.app.system.speaking
import enough.app.ui.contract.SetupSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/** What this phone allows, together with what the owner ticked. */
class PhoneSetup(private val context: Context, private val language: () -> Language) : SetupSource {
    private val ticks = OwnerTicks(context)
    private val found = MutableStateFlow<List<SetupStep>?>(null)

    override val steps = found.asStateFlow()

    suspend fun refresh() {
        found.value = withContext(Dispatchers.IO) {
            SetupSteps(context.speaking(language())).all().map(ticks::applyTo)
        }
    }

    /** When no page opens, the written path on the screen still leads there. */
    override fun open(step: SetupStep) {
        context.openFirst(step.intents)
    }

    override fun confirm(step: SetupStep) {
        ticks.confirm(step)
        tickAgain()
    }

    override fun agree(disclosure: Disclosure) {
        ticks.agree(disclosure)
        tickAgain()
    }

    private fun tickAgain() = found.update { it?.map(ticks::applyTo) }
}
