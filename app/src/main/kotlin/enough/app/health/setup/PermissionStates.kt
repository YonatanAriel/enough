package enough.app.health.setup

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageInstaller
import android.os.PowerManager
import android.os.Process
import enough.app.health.EnabledServices
import enough.app.health.SetupStep.State
import enough.core.phone.HiddenSwitch
import enough.core.phone.PhoneSystem

/** What the phone has allowed so far. Where it doesn't say, the answer is [State.UNKNOWN] and never a guess. */
class PermissionStates(private val context: Context, private val system: PhoneSystem) {

    fun accessibility(): State = allowed(EnabledServices.hasGuard(context))

    /** Android tells nobody about this one, but once the guard is on it must have been allowed. */
    fun restrictedSettings(): State = if (EnabledServices.hasGuard(context)) State.DONE else State.UNKNOWN

    /** Android refuses accessibility at first to apps that didn't come from a store. */
    fun mayBeRestricted(): Boolean {
        val source = context.packageManager.getInstallSourceInfo(context.packageName).packageSource
        return source != PackageInstaller.PACKAGE_SOURCE_STORE
    }

    fun usageAccess(): State {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        val operation = AppOpsManager.OPSTR_GET_USAGE_STATS
        val mode = appOps.checkOpNoThrow(operation, Process.myUid(), context.packageName)
        return allowed(mode == AppOpsManager.MODE_ALLOWED)
    }

    fun notifications(): State =
        allowed(context.getSystemService(NotificationManager::class.java).areNotificationsEnabled())

    fun autostart(): State = stateOf(HiddenSwitches(context, system).autostart())

    fun newWindows(): State = stateOf(HiddenSwitches(context, system).newWindows())

    /** Xiaomi and Samsung have settings of their own that Android's answer doesn't cover. */
    fun battery(): State {
        val isRestricted = context.getSystemService(ActivityManager::class.java).isBackgroundRestricted
        val isExempt = context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName)
        return when {
            isRestricted -> State.MISSING
            system.isXiaomi -> State.UNKNOWN
            isExempt -> State.DONE
            system == PhoneSystem.ONE_UI -> State.UNKNOWN
            else -> State.MISSING
        }
    }

    fun pauseIfUnused(): State = allowed(context.packageManager.isAutoRevokeWhitelisted)

    private fun stateOf(switch: HiddenSwitch): State = when (switch) {
        HiddenSwitch.ON -> State.DONE
        HiddenSwitch.OFF -> State.MISSING
        HiddenSwitch.UNKNOWN -> State.UNKNOWN
    }

    private fun allowed(isAllowed: Boolean): State = if (isAllowed) State.DONE else State.MISSING
}
