package enough.app.ui.contract

import androidx.compose.ui.graphics.ImageBitmap

/** The apps on this phone. */
interface AppCatalog {
    /** Apps that may be limited, most used first. Apps that are never blocked are left out. */
    suspend fun choices(): List<AppChoice>

    fun nameOf(packageName: String): String

    /** Null when the app is no longer installed. */
    suspend fun iconOf(packageName: String): ImageBitmap?
}

/** [secondsPerDay] is the average of the last week. */
data class AppChoice(val packageName: String, val name: String, val secondsPerDay: Long)
