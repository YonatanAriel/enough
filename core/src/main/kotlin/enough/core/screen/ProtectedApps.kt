package enough.core.screen

/**
 * Apps that are never closed, even if a rule names them: calls, emergencies, alarms, settings, permission dialogs,
 * keyboards, home screens and this app. [found] holds the ones that differ between phones, and [borrowed] the known
 * names that belong to some other app on this one.
 */
class ProtectedApps(private val found: Set<String>, private val borrowed: Set<String> = emptySet()) {

    operator fun contains(packageName: String): Boolean =
        packageName in found || packageName in ALWAYS && packageName !in borrowed

    /** While a call rings or runs, apps that people talk through stay open as well. */
    fun isProtected(packageName: String, duringCall: Boolean): Boolean =
        packageName in this || duringCall && packageName in CALLING

    companion object {
        /** Known names, for phones where asking Android gives no answer. */
        val ALWAYS: Set<String> = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.incallui",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.samsung.android.incallui",
            "com.android.emergency",
            "com.google.android.apps.safetyhub",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.lbe.security.miui",
            "com.miui.securitycenter",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.miui.packageinstaller",
            "com.android.deskclock",
            "com.google.android.deskclock",
            "com.sec.android.app.clockpackage",
        )

        /** The ones among them that people also get from an app store, on phones that came without them. */
        val FROM_STORES: Set<String> = setOf(
            "com.google.android.dialer",
            "com.google.android.deskclock",
            "com.google.android.apps.safetyhub",
        )

        private val CALLING: Set<String> = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.thunderdog.challegram",
            "org.thoughtcrime.securesms",
            "com.facebook.orca",
            "com.viber.voip",
            "com.google.android.apps.tachyon",
            "com.google.android.apps.meetings",
            "com.microsoft.teams",
            "us.zoom.videomeetings",
            "com.discord",
            "com.Slack",
        )
    }
}
