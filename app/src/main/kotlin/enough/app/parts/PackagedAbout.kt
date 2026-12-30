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
        listOf(
            Licence("Karantina", textOf(R.raw.licence_karantina)),
            Licence("IBM Plex Sans Hebrew", textOf(R.raw.licence_ibm_plex)),
            Licence("Jetpack Compose, AndroidX", APACHE),
            Licence("Kotlin, coroutines, serialization", APACHE),
        )
    }

    private fun textOf(file: Int): String =
        context.resources.openRawResource(file).use { it.readBytes().decodeToString() }

    private companion object {
        const val APACHE = "Apache License, Version 2.0\nhttps://www.apache.org/licenses/LICENSE-2.0"
    }
}
