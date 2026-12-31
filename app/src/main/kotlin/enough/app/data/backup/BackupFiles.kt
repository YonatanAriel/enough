package enough.app.data.backup

import android.content.Context
import android.net.Uri
import enough.app.data.Stores
import enough.app.data.UsageDatabase
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Saves a backup to a place the owner picks, and reads it back. */
class BackupFiles(
    private val context: Context,
    private val stores: Stores = Stores(context),
    private val database: UsageDatabase = UsageDatabase.shared(context),
) {
    private val json = BackupJson()

    /** Returns false when the file couldn't be written completely. */
    suspend fun export(target: Uri, now: ZonedDateTime = ZonedDateTime.now()): Boolean = withContext(Dispatchers.IO) {
        val history = database.record(0..Long.MAX_VALUE)
        val backup = Backup.of(now.toInstant().toString(), stores.rules, stores.settings, history)
        tryReaching(false) {
            // "t" empties the file first. Otherwise the end of a longer, older file would stay behind.
            val stream = context.contentResolver.openOutputStream(target, "wt") ?: return@tryReaching false
            stream.buffered().use { json.write(backup, it) }
            true
        }
    }

    suspend fun read(source: Uri): ReadBackup = withContext(Dispatchers.IO) {
        tryReaching(ReadBackup.Unreachable) { json.read { open(source) } }
    }

    /** Null when the file holds more rules than there is room for. */
    suspend fun plan(backup: Backup, now: ZonedDateTime = ZonedDateTime.now()): ImportPlan? =
        withContext(Dispatchers.IO) { ImportPlan.of(backup, stores.rules, stores.settings, now) }

    /** Call after the owner agreed, and typed the text when the plan asks for it. Returns false when space ran out. */
    suspend fun apply(plan: ImportPlan): Boolean = withContext(Dispatchers.IO) {
        stores.save(plan.settings) && stores.save(plan.rules) && database.restore(plan.history)
    }

    private fun open(source: Uri): InputStream =
        context.contentResolver.openInputStream(source) ?: throw FileNotFoundException()

    /** Files may live in another app, which can fail in its own ways. */
    private fun <T> tryReaching(whenLost: T, work: () -> T): T = try {
        work()
    } catch (_: IOException) {
        whenLost
    } catch (_: SecurityException) {
        whenLost
    }
}
