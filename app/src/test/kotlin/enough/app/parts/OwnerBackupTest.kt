package enough.app.parts

import android.app.Application
import android.net.Uri
import enough.app.data.Stores
import enough.app.data.UsageDatabase
import enough.app.data.backup.BackupFiles
import enough.app.ui.contract.FoundBackup
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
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
class OwnerBackupTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val stores = Stores(context)
    private val database = UsageDatabase(context)
    private val rules = OwnerRules(stores)
    private val backup = newBackup()
    private val file = File(context.cacheDir, "backup.json")
    private val address = Uri.fromFile(file).toString()

    private fun newBackup() = OwnerBackup(BackupFiles(context, stores, database)) { rules.reload() }
    private fun ruleSet(minutes: Int) =
        RuleSet(rules = listOf(Rule("r", "R", apps = setOf("test.game"), limit = DailyLimit(minutes))))

    @After
    fun close() = database.close()

    @Test
    fun `a looser backup asks for the text, and is on the screens once it was loaded`() = runBlocking {
        stores.rules = ruleSet(60)
        assertTrue(backup.export(address))
        stores.rules = ruleSet(10)
        rules.reload()

        val found = backup.read(address) as FoundBackup.Ready
        assertTrue(found.needsText)
        assertEquals(10, rules.current.value.rules.single().limit?.minutes)
        assertTrue(backup.apply(address))
        assertEquals(60, rules.current.value.rules.single().limit?.minutes)
    }

    @Test
    fun `what was shown is applied, even when the file changed since`() = runBlocking {
        stores.rules = ruleSet(60)
        backup.export(address)
        backup.read(address)
        file.writeText("{}")
        assertTrue(backup.apply(address))
    }

    @Test
    fun `after a restart in the middle the file is read again`() = runBlocking {
        stores.rules = ruleSet(60)
        backup.export(address)
        assertTrue(newBackup().apply(address))
        file.delete()
        assertFalse(newBackup().apply(address))
    }

    @Test
    fun `something else than a backup changes nothing`() = runBlocking {
        file.writeText("hello")
        assertEquals(FoundBackup.Unreadable, backup.read(address))
        assertFalse(backup.apply(address))
    }
}
