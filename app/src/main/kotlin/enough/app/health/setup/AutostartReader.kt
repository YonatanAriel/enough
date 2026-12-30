package enough.app.health.setup

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import enough.core.phone.AutostartSwitch
import enough.core.phone.PhoneSystem

/** Asks Xiaomi's hidden "may start by itself" switches. Phones that don't answer give [AutostartSwitch.UNKNOWN]. */
class AutostartReader(private val context: Context, private val system: PhoneSystem) {
    private val appOps = context.getSystemService(AppOpsManager::class.java)

    /** HyperOS 3 moved the switch and kept the old one. Before it, the new number may mean something else. */
    fun read(): AutostartSwitch {
        val hasBoth = system == PhoneSystem.HYPEROS_3 || system == PhoneSystem.HYPEROS_NEWER
        val operations = if (hasBoth) listOf(AUTO_START, AUTO_START_ON_HYPEROS_3) else listOf(AUTO_START)
        return AutostartSwitch.from(operations.map(::modeOf))
    }

    private fun modeOf(operation: Int): Int? = try {
        AppOpsManager::class.java
            .getMethod("checkOpNoThrow", Int::class.java, Int::class.java, String::class.java)
            .invoke(appOps, operation, Process.myUid(), context.packageName) as? Int
    } catch (_: ReflectiveOperationException) {
        null
    }

    private companion object {
        const val AUTO_START = 10008
        const val AUTO_START_ON_HYPEROS_3 = 10053
    }
}
