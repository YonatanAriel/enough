package enough.core.screen.section

import enough.core.rules.Section

/** What a look at the screen found. [lookAgainMillis] is set when a second look is needed to be sure. */
data class SectionSight(val section: Section?, val lookAgainMillis: Long? = null) {
    companion object {
        val NOTHING = SectionSight(null)
    }
}
