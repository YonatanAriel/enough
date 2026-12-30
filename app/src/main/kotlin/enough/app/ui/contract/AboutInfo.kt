package enough.app.ui.contract

/** Facts about this build. */
interface AboutInfo {
    val version: String
    val licences: List<Licence>
}

data class Licence(val name: String, val text: String)
