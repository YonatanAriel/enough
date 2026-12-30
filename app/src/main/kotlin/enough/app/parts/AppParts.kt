package enough.app.parts

import android.content.Context
import enough.app.data.History
import enough.app.data.Stores
import enough.app.data.backup.BackupFiles
import enough.app.sync.ServerLink
import enough.app.ui.contract.ScreenParts
import enough.app.widget.HomeWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Builds everything behind the screens and keeps it up to date. Lives as long as the screens' process. The rules and
 * the preferences are read right away, because nothing can be drawn without them.
 */
class AppParts(context: Context) : ScreenParts {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val stores = Stores(context)
    private val history = History(context, stores)

    override val rules = OwnerRules(stores)
    override val settings = OwnerSettings(stores)
    override val guard = GuardState(context)
    override val setup = PhoneSetup(context) { settings.current.value.language }
    override val insights = PhoneHistory(history)
    override val apps = PhoneApps(context, history)
    override val connection = ServerConnection(ServerLink(context), scope) { numbers.ask() }
    override val backup = OwnerBackup(BackupFiles(context, stores), onApplied = ::reload)
    override val about = PackagedAbout(context)

    /** Each on its own, so that a slow or failing one can't keep the others from the screen. */
    private val permissions = Refresher(scope, setup::refresh)
    private val server = Refresher(scope, connection::refresh)
    private val blocking = Refresher(scope, guard::refresh)
    private val numbers = Refresher(scope, insights::refresh)

    init {
        scope.launch { rules.current.drop(1).collect { refresh() } }
        scope.launch {
            settings.current.distinctUntilChangedBy { it.language }.drop(1).collect {
                permissions.ask()
                HomeWidget.redraw(context)
            }
        }
    }

    override fun refresh() {
        listOf(permissions, server, blocking, numbers).forEach(Refresher::ask)
    }

    private suspend fun reload() {
        rules.reload()
        settings.reload()
        numbers.ask()
    }
}
