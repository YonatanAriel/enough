package enough.app.sync

import android.app.Application
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class SyncStateTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val file = File(context.filesDir, "sync.json")
    private val states = SyncStateStore(context)

    @Test
    fun `a file of the version that knew only one server is read`() {
        file.writeText("""{"lastSentAt":5,"deleteAt":"https://a.example"}""")
        assertEquals(SyncState(lastSentAt = 5, deleteAt = setOf("https://a.example")), states.read())
        file.writeText("""{"lastSentAt":5,"deleteAt":null}""")
        assertEquals(SyncState(lastSentAt = 5), states.read())
    }

    @Test
    fun `several servers are remembered, and the oldest is forgotten first`() {
        val all = (1..50).fold(SyncState()) { state, number -> state.hasToDeleteAt("https://s$number.example") }
        assertEquals("https://s50.example", all.deleteAt.last())
        assertEquals(SyncState.MOST_SERVERS, all.deleteAt.size)
        states.save(all)
        assertEquals(all, states.read())
        assertEquals(all.deleteAt - "https://s50.example", all.hasDeletedAt("https://s50.example").deleteAt)
    }
}
