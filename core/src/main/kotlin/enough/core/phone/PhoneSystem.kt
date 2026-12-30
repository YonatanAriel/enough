package enough.core.phone

/** The kinds of phones whose settings differ. Every phone we know nothing special about is [GENERAL]. */
enum class PhoneSystem {
    HYPEROS_1,
    HYPEROS_2,
    HYPEROS_3,

    /** Newer than anything described so far. */
    HYPEROS_NEWER,
    MIUI,
    ONE_UI,
    GENERAL;

    /** Xiaomi's systems stop apps in the background unless the owner allows them to start by themselves. */
    val isXiaomi: Boolean get() = this in HYPEROS_1..MIUI

    companion object {
        private val XIAOMI = setOf("xiaomi", "redmi", "poco")
        private val HYPEROS_VERSION = Regex("""^OS(\d+)""")

        /**
         * [hyperOsVersions] are the places where the version may be written, such as "OS2.0" or "OS3.0.305.0.WNOMIXM".
         * [miuiVersion] is something like "V140". What couldn't be read is null.
         */
        fun of(manufacturer: String, hyperOsVersions: List<String?>, miuiVersion: String?): PhoneSystem {
            val maker = manufacturer.trim().lowercase()
            return when {
                maker == "samsung" -> ONE_UI
                maker !in XIAOMI -> GENERAL
                else -> hyperOs(hyperOsVersions) ?: if (miuiVersion.isNullOrBlank()) GENERAL else MIUI
            }
        }

        private fun hyperOs(versions: List<String?>): PhoneSystem? {
            val number = versions.firstNotNullOfOrNull { HYPEROS_VERSION.find(it.orEmpty()) }?.groupValues?.get(1)
            return when (number) {
                null -> null
                "1" -> HYPEROS_1
                "2" -> HYPEROS_2
                "3" -> HYPEROS_3
                else -> HYPEROS_NEWER
            }
        }
    }
}
