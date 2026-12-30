package enough.app.health.setup

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import enough.core.phone.HiddenSwitch
import enough.core.phone.PhoneSystem

/** Asks for the switches that only Xiaomi has. Phones that don't answer give [HiddenSwitch.UNKNOWN]. */
class HiddenSwitches(private val context: Context, private val system: PhoneSystem) {
    private val appOps = context.getSystemService(AppOpsManager::class.java)

    /**
     * Whether the app may start by itself. HyperOS 3 moved the switch and kept the old one. Before it, the new number
     * may mean something else.
     */
    fun autostart(): HiddenSwitch {
        val hasBoth = system == PhoneSystem.HYPEROS_3 || system == PhoneSystem.HYPEROS_NEWER
        val operations = if (hasBoth) listOf(AUTO_START, AUTO_START_ON_HYPEROS_3) else listOf(AUTO_START)
        return HiddenSwitch.from(operations.map(::modeOf))
    }

    /** Whether the app may open a page while another app is in front. When it may not, the phone says nothing. */
    fun newWindows(): HiddenSwitch = HiddenSwitch.from(listOf(modeOf(NEW_WINDOWS)))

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
        const val NEW_WINDOWS = 10021
    }
}
