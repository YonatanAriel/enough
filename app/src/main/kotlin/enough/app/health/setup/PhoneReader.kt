package enough.app.health.setup

import android.annotation.SuppressLint
import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import enough.core.phone.PhoneGuide
import enough.core.phone.PhoneSystem
import enough.core.phone.SettingName
import java.util.Locale

/** Reads what kind of phone this is and which language its settings are in. */
object PhoneReader {

    fun system(): PhoneSystem = PhoneSystem.of(
        manufacturer = Build.MANUFACTURER,
        hyperOsVersions = listOf(property("ro.mi.os.version.name"), Build.VERSION.INCREMENTAL),
        miuiVersion = property("ro.miui.ui.version.name"),
    )

    /** The phone's language, which may differ from the app's. */
    fun language(context: Context): Locale =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).systemLocales[0]
        } else {
            Resources.getSystem().configuration.locales[0]
        }

    fun guide(context: Context): PhoneGuide = PhoneGuide(system(), nameInSettings(context))

    /** The phone loads our name itself, so it is in the phone's language. */
    private fun nameInSettings(context: Context) =
        SettingName(context.applicationInfo.loadLabel(context.packageManager).toString())

    /** Null when the phone hides it, which only means that a general path is shown. */
    @SuppressLint("PrivateApi")
    private fun property(name: String): String? = try {
        Class.forName("android.os.SystemProperties").getMethod("get", String::class.java).invoke(null, name) as? String
    } catch (_: ReflectiveOperationException) {
        null
    }
}
