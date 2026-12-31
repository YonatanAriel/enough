package enough.app.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import enough.app.ui.connection.ConnectionScreen
import enough.app.ui.contract.OwnerCheck
import enough.app.ui.contract.ScreenParts
import enough.app.ui.home.HomeActions
import enough.app.ui.home.HomeScreen
import enough.app.ui.insights.InsightsScreen
import enough.app.ui.navigation.BackStack
import enough.app.ui.navigation.Place
import enough.app.ui.navigation.Screen
import enough.app.ui.rules.RulesScreen
import enough.app.ui.settings.AboutScreen
import enough.app.ui.settings.SettingsScreen
import enough.app.ui.settings.SettingsScreenActions
import enough.app.ui.setup.HealthScreen
import enough.app.ui.setup.SetupScreen

/** Connects the screen that is open to the parts it needs. */
@Composable
fun CurrentScreen(
    parts: ScreenParts,
    stack: BackStack,
    changes: Changes,
    settings: SettingsScreenActions,
    owner: OwnerCheck,
) {
    val rules by parts.rules.current.collectAsState()
    val turnOn = { changes.make(rules.copy(paused = false)) }

    when (val screen = stack.current) {
        is Screen.Main -> MainPlace(screen.place, parts, stack, changes, settings)
        is Screen.EditRule -> EditRule(screen, parts, stack, changes)
        is Screen.Typing -> Typing(screen.change, parts, stack, changes)
        is Screen.Setup -> {
            val steps by parts.setup.steps.collectAsState()
            steps?.let { SetupScreen(it, screen.stepId, parts.setup, stack::back) }
        }
        Screen.Health -> {
            val health by parts.guard.health.collectAsState()
            val steps by parts.setup.steps.collectAsState()
            HealthScreen(health, steps.orEmpty(), { stack.open(Screen.Setup(it)) }, turnOn, stack::back)
        }
        Screen.Connection -> {
            val status by parts.connection.status.collectAsState()
            val preferences by parts.settings.current.collectAsState()
            val sendSites = { on: Boolean -> changes.preference { it.copy(syncSites = on) } }
            ConnectionScreen(status, preferences.syncSites, sendSites, parts.connection, owner, stack::back)
        }
        Screen.About -> AboutScreen(parts.about, stack::back)
    }
}

@Composable
private fun MainPlace(
    place: Place,
    parts: ScreenParts,
    stack: BackStack,
    changes: Changes,
    settingsActions: SettingsScreenActions,
) {
    val rules by parts.rules.current.collectAsState()
    val days by parts.insights.days.collectAsState()
    val newRule = { stack.open(Screen.EditRule()) }
    val openRule = { id: String -> stack.open(Screen.EditRule(id)) }

    when (place) {
        Place.HOME -> {
            val health by parts.guard.health.collectAsState()
            val turnOn = { changes.make(rules.copy(paused = false)) }
            HomeScreen(
                rules,
                health,
                days?.lastOrNull(),
                HomeActions(turnOn, { stack.open(Screen.Setup()) }, openRule, newRule),
            )
        }
        Place.RULES -> RulesScreen(rules, openRule, newRule) { section, isOn ->
            changes.make(rules.copy(sections = if (isOn) rules.sections + section else rules.sections - section))
        }
        Place.INSIGHTS -> {
            val observations by parts.insights.observations.collectAsState()
            val weeks by parts.insights.weeks.collectAsState()
            InsightsScreen(days, weeks, observations, rules) { stack.open(Screen.EditRule(app = it)) }
        }
        Place.SETTINGS -> {
            val settings by parts.settings.current.collectAsState()
            val server by parts.connection.status.collectAsState()
            SettingsScreen(settings, rules, server?.address, settingsActions)
        }
    }
}
