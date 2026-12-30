package enough.app.ui.contract

/** Everything the screens need from the rest of the app. The screens know nothing else about it. */
interface ScreenParts {
    val rules: RulesActions
    val settings: SettingsActions
    val guard: GuardSource
    val setup: SetupSource
    val insights: InsightsSource
    val apps: AppCatalog
    val connection: ConnectionActions
    val backup: BackupActions
    val about: AboutInfo

    /** Called when the screens come to the front and once a minute while they stay there. */
    fun refresh()
}

/** Implemented by the application, which lives as long as the process does. */
interface ScreenPartsOwner {
    val screenParts: ScreenParts
}
