package enough.app.parts

import android.content.Context
import enough.app.R
import enough.app.ui.contract.AboutInfo
import enough.app.ui.contract.Licence

/** The version from the package, and the licences that come with it. */
class PackagedAbout(private val context: Context) : AboutInfo {
    override val version: String
        get() = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    override val licences: List<Licence> by lazy {
        val apache = textOf(R.raw.licence_apache)
        listOf(
            Licence("Karantina", textOf(R.raw.licence_karantina)),
            Licence("IBM Plex Sans Hebrew", textOf(R.raw.licence_ibm_plex)),
            Licence("Jetpack Compose, AndroidX", apache),
            Licence("Kotlin, coroutines, serialization", apache),
        )
    }

    private fun textOf(file: Int): String =
        context.resources.openRawResource(file).use { it.readBytes().decodeToString() }
}
