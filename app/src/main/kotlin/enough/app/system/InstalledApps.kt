package enough.app.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import enough.core.rules.asReadableName

/** Looks up apps on this phone. */
class InstalledApps(private val context: Context) {
    private val packages = context.packageManager

    /** Apps choose their names themselves, so nothing hidden in them gets any further. */
    fun nameOf(packageName: String): String = try {
        val label = packages.getApplicationInfo(packageName, 0).loadLabel(packages).toString()
        label.asReadableName(LONGEST_NAME).ifEmpty { packageName }
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }

    /**
     * The home screens that came with the phone, and the one in use. Any app can say that it is a home screen, and
     * these are never closed or counted.
     */
    fun homeScreens(): Set<String> {
        val inUse = packages.resolveActivity(main(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
        return answering(Intent.CATEGORY_HOME, PackageManager.MATCH_SYSTEM_ONLY) +
            setOfNotNull(inUse?.activityInfo?.packageName) - FALLBACK_HOMES
    }

    /** Apps with an icon to tap. */
    fun openable(): Set<String> = answering(Intent.CATEGORY_LAUNCHER)

    private fun answering(category: String, flags: Int = 0): Set<String> =
        packages.queryIntentActivities(main(category), flags).mapTo(HashSet()) { it.activityInfo.packageName }

    private fun main(category: String) = Intent(Intent.ACTION_MAIN).addCategory(category)

    private companion object {
        const val LONGEST_NAME = 100

        /** These answer "home" while the phone starts, and while no home screen is chosen. */
        val FALLBACK_HOMES = setOf("com.android.settings", "android")
    }
}
