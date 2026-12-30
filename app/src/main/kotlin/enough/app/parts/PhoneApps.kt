package enough.app.parts

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import enough.app.data.History
import enough.app.guard.read.ProtectedAppsFinder
import enough.app.system.InstalledApps
import enough.app.ui.contract.AppCatalog
import enough.app.ui.contract.AppChoice
import enough.core.insights.DayReport
import enough.core.insights.TargetTime
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The apps on this phone, with their names and pictures. */
class PhoneApps(private val context: Context, private val history: History) : AppCatalog {
    private val installed = InstalledApps(context)
    private val icons = AppIcons(context)
    private val names = ConcurrentHashMap<String, String>()

    override suspend fun choices(): List<AppChoice> {
        val usual = secondsPerDay()
        return withContext(Dispatchers.IO) {
            val isProtected = ProtectedAppsFinder(context).find()
            installed.openable().filterNot { it in isProtected }
                .map { AppChoice(it, nameOf(it), usual[it] ?: 0) }
                .sortedWith(compareByDescending(AppChoice::secondsPerDay).thenBy { it.name.lowercase() })
        }
    }

    /** Asked while drawing, so each name is looked up only once. */
    override fun nameOf(packageName: String): String = names.getOrPut(packageName) { installed.nameOf(packageName) }

    override suspend fun iconOf(packageName: String): ImageBitmap? =
        withContext(Dispatchers.IO) { icons.of(packageName) }

    /** Averages over the last week that count only days on which the phone was used. */
    private suspend fun secondsPerDay(): Map<String, Long> {
        val days = history.days(DAYS).filter { it.totalSeconds > 0 }
        return days.flatMap(DayReport::apps).groupBy(TargetTime::name, TargetTime::seconds)
            .mapValues { (_, seconds) -> seconds.sum() / days.size }
    }

    private companion object {
        const val DAYS = 7
    }
}
