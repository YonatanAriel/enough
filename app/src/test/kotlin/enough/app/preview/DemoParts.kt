package enough.app.preview

import enough.app.data.AppSettings
import enough.app.health.Disclosure
import enough.app.health.GuardHealth
import enough.app.health.SetupStep
import enough.app.sync.ConnectResult
import enough.app.sync.DeleteResult
import enough.app.sync.ServerStatus
import enough.app.ui.contract.AboutInfo
import enough.app.ui.contract.BackupActions
import enough.app.ui.contract.ConnectionActions
import enough.app.ui.contract.FilePicker
import enough.app.ui.contract.FoundBackup
import enough.app.ui.contract.GuardSource
import enough.app.ui.contract.InsightsSource
import enough.app.ui.contract.Licence
import enough.app.ui.contract.RulesActions
import enough.app.ui.contract.SaveResult
import enough.app.ui.contract.ScreenParts
import enough.app.ui.contract.SettingsActions
import enough.app.ui.contract.SetupSource
import enough.app.ui.contract.WeekTotals
import enough.core.insights.DayReport
import enough.core.insights.Observation
import enough.core.rules.RuleSet
import enough.core.rules.Strictness
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The rest of the app, played by values in memory. */
class DemoParts(
    rules: RuleSet,
    settings: AppSettings = AppSettings(),
    health: GuardHealth = GuardHealth.RUNNING,
    steps: List<SetupStep> = emptyList(),
    days: List<DayReport>? = demoDays(),
    observations: List<Observation> = emptyList(),
    server: ServerStatus? = null,
) : ScreenParts {
    override val rules = DemoRulesActions(rules)
    override val settings = DemoSettings(settings)
    override val guard = object : GuardSource {
        override val health = MutableStateFlow<GuardHealth?>(health)
    }
    override val setup = object : SetupSource {
        override val steps = MutableStateFlow<List<SetupStep>?>(steps)
        override fun open(step: SetupStep) = Unit
        override fun confirm(step: SetupStep) = Unit
        override fun agree(disclosure: Disclosure) = Unit
    }
    override val insights = object : InsightsSource {
        override val days = MutableStateFlow(days)
        override val weeks = MutableStateFlow(WeekTotals(14 * 3600, 17 * 3600).takeIf { days.orEmpty().size > 14 })
        override val observations = MutableStateFlow(observations)
    }
    override val apps = DemoApps
    override val connection = DemoConnection(server)
    override val backup = DemoBackup
    override val about = object : AboutInfo {
        override val version = "1.0.7"
        override val licences = listOf(
            "Karantina (OFL 1.1)",
            "IBM Plex Sans Hebrew (OFL 1.1)",
            "Jetpack Compose (Apache 2.0)",
        ).map { Licence(it, "…") }
    }

    override fun refresh() = Unit
}

class DemoRulesActions(rules: RuleSet) : RulesActions {
    override val current = MutableStateFlow(rules)

    override suspend fun save(after: RuleSet): SaveResult {
        if (Strictness.isLooser(current.value, after)) return SaveResult.NEEDS_TEXT
        current.value = after
        return SaveResult.SAVED
    }

    override suspend fun saveTyped(after: RuleSet): SaveResult {
        current.value = after
        return SaveResult.SAVED
    }
}

class DemoSettings(settings: AppSettings) : SettingsActions {
    override val current = MutableStateFlow(settings)

    override suspend fun update(change: (AppSettings) -> AppSettings): Boolean {
        current.value = change(current.value)
        return true
    }
}

class DemoConnection(server: ServerStatus?) : ConnectionActions {
    override val status: StateFlow<ServerStatus?> = MutableStateFlow(server)

    override suspend fun connect(code: String) = ConnectResult.WRONG_CODE

    override suspend fun disconnect() = Unit

    override suspend fun deleteMyData() = DeleteResult.DONE
}

object DemoBackup : BackupActions {
    override suspend fun export(target: String) = true

    override suspend fun read(source: String): FoundBackup = FoundBackup.Unreadable

    override suspend fun apply(source: String) = false
}

object NoFiles : FilePicker {
    override fun pickNew(name: String, onPicked: (target: String) -> Unit) = Unit

    override fun pickExisting(onPicked: (source: String) -> Unit) = Unit
}
