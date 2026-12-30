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

    fun homeScreens(): Set<String> = answering(Intent.CATEGORY_HOME) - FALLBACK_HOMES

    /** Apps with an icon to tap. */
    fun openable(): Set<String> = answering(Intent.CATEGORY_LAUNCHER)

    private fun answering(category: String): Set<String> =
        packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)
            .mapTo(HashSet()) { it.activityInfo.packageName }

    private companion object {
        /** These answer "home" for a moment while the phone starts. */
        val FALLBACK_HOMES = setOf("com.android.settings", "android")
    }
}
