package enough.core.phone

/**
 * Names as the phones spell them. The Hebrew ones come from HyperOS 1 and from Google's help pages; newer versions may
 * word them a little differently, which is why the English name is always shown too.
 */
internal object SettingNames {
    val SETTINGS = SettingName("Settings", "הגדרות")
    val APPS = SettingName("Apps", "אפליקציות")
    val APP_INFO = SettingName("App info", "פרטי האפליקציה")
    val MORE = SettingName("⋮")
    val GEAR = SettingName("⚙")

    val ACCESSIBILITY = SettingName("Accessibility", "נגישות")
    val DOWNLOADED_APPS = SettingName("Downloaded apps", "אפליקציות שהורדת")
    val ALLOW_RESTRICTED = SettingName("Allow restricted settings", "הרשאה להגדרות מוגבלות")
    val USAGE_ACCESS = SettingName("Usage access", "גישה לנתוני שימוש")
    val SPECIAL_ACCESS = SettingName("Special app access", "גישה מיוחדת לאפליקציות")
    val NOTIFICATIONS = SettingName("Notifications", "התראות")
}
