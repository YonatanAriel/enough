package enough.app.guard

import android.content.pm.ApplicationInfo
import android.util.Log

/**
 * How much the guard may write to the phone's log. Whoever holds the unlocked phone and a cable can read that, so only
 * a developer's build may name apps and sites there.
 */
internal object Faults {
    private const val MOST_CAUSES = 5

    @Volatile var isDeveloperBuild = false
        private set

    fun readBuild(app: ApplicationInfo) {
        isDeveloperBuild = app.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    }

    fun log(what: String, failure: Throwable) {
        Log.e(TAG, "$what failed", if (isDeveloperBuild) failure else failure.withoutMessages())
    }

    /** What an exception says can hold the name of an app or a site. Its kind and its place in the code can't. */
    private fun Throwable.withoutMessages(): Throwable? = generateSequence(this) { it.cause }.take(MOST_CAUSES).toList()
        .foldRight<Throwable, Throwable?>(null) { failure, cause -> Silent(failure, cause) }

    private class Silent(failure: Throwable, cause: Throwable?) : Throwable(failure.javaClass.name, cause) {
        init {
            stackTrace = failure.stackTrace
        }
    }
}
