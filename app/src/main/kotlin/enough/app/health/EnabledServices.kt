package enough.app.health

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import enough.app.guard.GuardService

/** Android's list of accessibility services that are switched on. */
object EnabledServices {
    fun guard(context: Context) = ComponentName(context, GuardService::class.java)

    fun hasGuard(context: Context): Boolean {
        val list = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        return list.orEmpty().split(SEPARATOR).any { ComponentName.unflattenFromString(it) == guard(context) }
    }

    private const val SEPARATOR = ':'
}
