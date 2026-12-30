package enough.app.guard

import android.os.SystemClock
import enough.core.decide.Verdict
import enough.core.screen.BlockStreak

/** Notes each block once, however often a closed app is tapped. */
class BlockLog(private val time: TimeKeeper) {
    private val streak = BlockStreak()

    fun note(open: OpenThing, verdict: Verdict.Blocked, book: Rulebook) {
        val key = book.blockKey(open.visit, open.visit.isSiteOf(verdict), open.isPrivate)
        val isNew = streak.isNew(Triple(key, verdict.rule.id, verdict.reason), SystemClock.elapsedRealtime())
        if (isNew) time.recordBlock(key, verdict.reason.name)
    }
}
