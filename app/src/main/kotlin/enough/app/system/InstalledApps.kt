package enough.app.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/** Looks up apps on this phone. */
class InstalledApps(private val context: Context) {
    private val packages = context.packageManager

    fun nameOf(packageName: String): String = try {
        packages.getApplicationInfo(packageName, 0).loadLabel(packages).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }

    fun homeScreens(): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packages.queryIntentActivities(home, 0).map { it.activityInfo.packageName }.toSet() - FALLBACK_HOMES
    }

    private companion object {
        /** These answer "home" for a moment while the phone starts. */
        val FALLBACK_HOMES = setOf("com.android.settings", "android")
    }
}
