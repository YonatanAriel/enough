package enough.core.phone

/** Names that only Xiaomi's settings use. */
internal object XiaomiNames {
    val APPS = SettingName("Apps", "אפליקציות או יישומים")
    val MANAGE_APPS = SettingName("Manage apps", "ניהול יישומים")
    val PERMISSIONS = SettingName("Permissions")
    val AUTOSTART = SettingName("Background autostart", "הפעלה אוטומטית ברקע")
    val OTHER_PERMISSIONS = SettingName("Other permissions", "הרשאות אחרות")

    val NEW_WINDOWS = SettingName(
        "Open new windows while running in the background",
        "לאפשר פתיחת חלונות חדשים בזמן שהיישום רץ ברקע",
    )

    /** What MIUI calls [NEW_WINDOWS]. */
    val POP_UP_WINDOWS = SettingName("Display pop-up windows while running in the background")
    val ADDITIONAL_SETTINGS = SettingName("Additional settings", "הגדרות נוספות")
    val ALLOW_RESTRICTED = SettingName("Allow restricted settings", "אפשר הגדרות מוגבלות")

    val BATTERY_SAVER = SettingName("Battery saver", "חסכון בסוללה")
    val BATTERY_OR_SAVER = SettingName("Battery or Battery saver", "חסכון בסוללה")
    val POWER = SettingName("Power")
    val NO_RESTRICTIONS = SettingName("No restrictions", "אין הגבלות")

    val PRIVACY_PROTECTION = SettingName("Privacy protection")
    val SECURITY_AND_PRIVACY = SettingName("Security & privacy")
    val MORE_SECURITY = SettingName("More security & privacy")
    val SPECIAL_PERMISSIONS = SettingName("Special permissions", "הרשאות מיוחדות")

    val SECURITY = SettingName("Security", "אבטחה")
    val BOOST_SPEED = SettingName("Boost speed", "האצת מהירות")
    val LOCK_APPS = SettingName("Lock apps", "נעילת יישומים")
    val PAUSE = SettingName("Pause app activity if unused", "השהה את פעילות היישום אם הוא אינו בשימוש")
}
