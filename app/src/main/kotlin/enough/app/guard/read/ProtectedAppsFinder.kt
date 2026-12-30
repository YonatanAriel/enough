package enough.app.guard.read

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import enough.app.guard.safely
import enough.app.system.InstalledApps
import enough.core.screen.ProtectedApps

/** Asks this phone which apps are its phone, clock, keyboards, settings and home screens. Those are never closed. */
class ProtectedAppsFinder(private val context: Context) {
    private val packages: PackageManager = context.packageManager

    fun find(): ProtectedApps = ProtectedApps(
        InstalledApps(context).homeScreens() +
            keyboards() +
            SYSTEM_SCREENS.flatMap(::appsFor) +
            setOfNotNull(phone(), context.packageName),
    )

    private fun phone(): String? = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage

    private fun keyboards(): Set<String> =
        safely("list keyboards") {
            val keyboards = context.getSystemService(InputMethodManager::class.java).enabledInputMethodList
            keyboards.map { it.packageName }.toSet()
        }.orEmpty()

    /** Only apps that came with the phone, so that no other app can protect itself by answering. */
    private fun appsFor(action: String): List<String> =
        packages.queryIntentActivities(Intent(action), PackageManager.MATCH_SYSTEM_ONLY)
            .map { it.activityInfo.packageName }

    private companion object {
        val SYSTEM_SCREENS = listOf(
            Intent.ACTION_DIAL,
            AlarmClock.ACTION_SHOW_ALARMS,
            android.provider.Settings.ACTION_SETTINGS,
            "com.android.phone.EmergencyDialer.DIAL",
        )
    }
}
