package enough.app.parts

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import enough.app.data.History
import enough.app.data.UsageDatabase
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageRecord
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class PhoneAppsTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val database = UsageDatabase(context)
    private val apps = PhoneApps(context, History(context, database = database))

    private fun install(name: String, isPartOfPhone: Boolean = false) = shadowOf(context.packageManager).run {
        val activity = ComponentName(name, "$name.Main")
        addActivityIfNotPresent(activity)
        val filter = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        addIntentFilterForActivity(activity, filter)
        if (isPartOfPhone) getInternalMutablePackageInfo(name).applicationInfo!!.flags = ApplicationInfo.FLAG_SYSTEM
    }

    @Test
    fun `offers what can be limited, most used first`() = runBlocking {
        listOf("test.b", "test.a", "test.game").forEach { install(it) }
        listOf("com.android.settings", "com.android.dialer").forEach { install(it, isPartOfPhone = true) }
        val yesterday = Bucket.at(System.currentTimeMillis()) - 96
        database.add(UsageRecord(listOf(UsageEntry(yesterday, "app:test.game", 600_000))))
        val choices = apps.choices()
        assertEquals(listOf("test.game", "test.a", "test.b"), choices.map { it.packageName })
        assertEquals(600, choices.first().secondsPerDay)
        database.close()
    }

    @Test
    fun `an app that is gone keeps its package name and has no picture`() {
        assertEquals("test.gone", apps.nameOf("test.gone"))
        assertNull(runBlocking { apps.iconOf("test.gone") })
    }
}
