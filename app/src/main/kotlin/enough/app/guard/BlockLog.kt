package enough.app.guard

import android.os.SystemClock
import enough.core.decide.BlockReason
import enough.core.decide.Verdict
import enough.core.screen.BlockStreak

/** Notes each block once, however often a closed app is tapped. */
class BlockLog(private val time: TimeKeeper) {
    private val streak = BlockStreak()

    fun note(open: OpenThing, verdict: Verdict, book: Rulebook) = when (verdict) {
        is Verdict.Allowed -> Unit
        is Verdict.SectionBlocked -> {
            val key = book.sectionBlockKey(open.visit, verdict.section, open.isPrivate)
            if (key != null) note(key, BlockReason.SECTION) else Unit
        }
        is Verdict.Blocked -> {
            val key = book.blockKey(open.visit, open.visit.isSiteOf(verdict), open.isPrivate)
            note(key, verdict.reason, verdict.rule.id)
        }
    }

    private fun note(key: String, reason: BlockReason, ruleId: String? = null) {
        val isNew = streak.isNew(Triple(key, reason, ruleId), SystemClock.elapsedRealtime())
        if (isNew) time.recordBlock(key, reason.name)
    }
}
