package enough.app.parts

import android.content.Context
import enough.app.health.GuardHealth
import enough.app.health.HealthCheck
import enough.app.ui.contract.GuardSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** Whether blocking worked when the guard was last asked. */
class GuardState(context: Context) : GuardSource {
    private val check = HealthCheck(context)
    private val found = MutableStateFlow<GuardHealth?>(null)

    override val health = found.asStateFlow()

    suspend fun refresh() {
        found.value = withContext(Dispatchers.IO) { check.check().health }
    }
}
