package enough.app.health.setup

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import enough.app.health.EnabledServices

/** The phone's own settings pages, best match first. Each list ends with the app info page, which every phone has. */
class SettingsPages(private val context: Context) {
    private val thisApp = Uri.fromParts("package", context.packageName, null)

    fun appInfo(): List<Intent> = existing()

    /** Asks the settings to point at our own row. Phones that don't know this simply show the list. */
    fun accessibility(): List<Intent> {
        val row = EnabledServices.guard(context).flattenToString()
        val page = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .putExtra(HIGHLIGHTED_ROW, row)
            .putExtra(HIGHLIGHT_ARGUMENTS, Bundle().apply { putString(HIGHLIGHTED_ROW, row) })
        return existing(page)
    }

    fun usageAccess(): List<Intent> = existing(
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, thisApp),
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
    )

    fun notifications(): List<Intent> = existing(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
    )

    fun autostart(): List<Intent> = existing(
        Intent().setComponent(
            ComponentName(XIAOMI_SECURITY, "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        ),
        Intent("miui.intent.action.OP_AUTO_START"),
    )

    /** Xiaomi's own list of permissions for this app. */
    fun newWindows(): List<Intent> = existing(
        Intent()
            .setComponent(ComponentName(XIAOMI_SECURITY, "com.miui.permcenter.permissions.PermissionsEditorActivity"))
            .putExtra(XIAOMI_APP, context.packageName),
        Intent("miui.intent.action.APP_PERM_EDITOR").putExtra(XIAOMI_APP, context.packageName),
    )

    fun xiaomiBattery(): List<Intent> = existing(
        Intent()
            .setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"))
            .putExtra("package_name", context.packageName)
            .putExtra("package_label", context.applicationInfo.loadLabel(context.packageManager).toString()),
    )

    fun battery(): List<Intent> = appInfo() + existing(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))

    /** Keeps only pages that are really there and names their component, so no other app can step in. */
    private fun existing(vararg pages: Intent): List<Intent> {
        val appInfo = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, thisApp)
        return pages.mapNotNull(::explicit) + (explicit(appInfo) ?: appInfo)
    }

    private fun explicit(page: Intent): Intent? {
        val found = context.packageManager.queryIntentActivities(page, PackageManager.MATCH_SYSTEM_ONLY)
        val activity = found.firstOrNull { it.activityInfo.exported }?.activityInfo ?: return null
        return Intent(page).setClassName(activity.packageName, activity.name)
    }

    private companion object {
        const val XIAOMI_SECURITY = "com.miui.securitycenter"
        const val XIAOMI_APP = "extra_pkgname"
        const val HIGHLIGHTED_ROW = ":settings:fragment_args_key"
        const val HIGHLIGHT_ARGUMENTS = ":settings:show_fragment_args"
    }
}

/** Opens the first page that works. False when none did, so the owner has to follow the written path. */
fun Context.openFirst(pages: List<Intent>): Boolean = pages.any { page ->
    val intent = Intent(page)
    if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
