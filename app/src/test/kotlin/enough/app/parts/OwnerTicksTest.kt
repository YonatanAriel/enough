package enough.app.parts

import android.app.Application
import android.content.Intent
import enough.app.health.Disclosure
import enough.app.health.SetupStep
import enough.app.health.SetupStep.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class OwnerTicksTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val ticks = OwnerTicks(context)

    private fun step(id: String, state: State, disclosure: Disclosure? = null) = SetupStep(
        id = id, title = 0, why = 0, path = emptyList(), alternatives = emptyList(), searchWord = null,
        intents = emptyList<Intent>(), state = state, isRequired = false, disclosure = disclosure,
    )

    @Test
    fun `a tick is remembered for its own step only`() {
        ticks.confirm(step("battery", State.UNKNOWN))
        val later = OwnerTicks(context)
        assertEquals(State.DONE, later.applyTo(step("battery", State.UNKNOWN)).state)
        assertEquals(State.UNKNOWN, later.applyTo(step("lock", State.UNKNOWN)).state)
    }

    @Test
    fun `when the phone says that something is missing, an old tick doesn't count`() {
        ticks.confirm(step("autostart", State.UNKNOWN))
        assertEquals(State.MISSING, ticks.applyTo(step("autostart", State.MISSING)).state)
    }

    @Test
    fun `each permission is explained until it was agreed to, on every step that opens it`() {
        val steps = listOf("first_try", "accessibility").map { step(it, State.MISSING, Disclosure.ACCESSIBILITY) }
        assertEquals(steps, steps.map(ticks::applyTo))
        ticks.agree(Disclosure.ACCESSIBILITY)
        steps.forEach { assertNull(ticks.applyTo(it).disclosure) }
        val usage = step("usage", State.MISSING, Disclosure.USAGE_ACCESS)
        assertEquals(usage, ticks.applyTo(usage))
    }
}
