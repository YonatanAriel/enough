package enough.app.parts

import android.net.Uri
import enough.app.data.backup.BackupFiles
import enough.app.data.backup.ImportPlan
import enough.app.data.backup.ReadBackup
import enough.app.ui.contract.BackupActions
import enough.app.ui.contract.FoundBackup

/** Everything in one file and back again. [onApplied] is told when rules, settings and history were replaced. */
class OwnerBackup(private val files: BackupFiles, private val onApplied: suspend () -> Unit) : BackupActions {
    /** What the owner was shown is what is applied, even if the file changes while the text is typed. */
    private var found: Found? = null

    private class Found(val source: String, val plan: ImportPlan)

    override suspend fun export(target: String): Boolean = files.export(Uri.parse(target))

    override suspend fun read(source: String): FoundBackup {
        val backup = (files.read(Uri.parse(source)) as? ReadBackup.Read)?.backup ?: return FoundBackup.Unreadable
        val plan = files.plan(backup) ?: return FoundBackup.TooMuch
        found = Found(source, plan)
        return FoundBackup.Ready(plan.rules, plan.needsText)
    }

    /** After Android restarted the app in between, the file is read once more. */
    override suspend fun apply(source: String): Boolean {
        if (found?.source != source) read(source)
        val plan = found?.takeIf { it.source == source }?.plan ?: return false
        val isApplied = files.apply(plan)
        if (isApplied) found = null
        onApplied()
        return isApplied
    }
}
