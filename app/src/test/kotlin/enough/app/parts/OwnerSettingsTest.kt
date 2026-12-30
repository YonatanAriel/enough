package enough.app.parts

import android.app.Application
import enough.app.data.Language
import enough.app.data.Stores
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class OwnerSettingsTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val settings = OwnerSettings(Stores(context))

    @Test
    fun `quick changes one after the other are all kept`() = runBlocking {
        val changes = listOf(
            async { settings.update { it.copy(language = Language.ENGLISH) } },
            async { settings.update { it.copy(showStatus = false) } },
            async { settings.update { it.copy(nudgeMinutes = 30) } },
        )
        assertTrue(changes.awaitAll().all { it })
        assertEquals(settings.current.value, Stores(context).settings)
        assertEquals(30, Stores(context).settings.nudgeMinutes)
        assertFalse(Stores(context).settings.showStatus)
    }

    @Test
    fun `a change that can't be saved is taken back`() = runBlocking {
        File(context.filesDir, "settings.json.new").mkdirs()
        assertFalse(settings.update { it.copy(showStatus = false) })
        assertTrue(settings.current.value.showStatus)
    }
}
