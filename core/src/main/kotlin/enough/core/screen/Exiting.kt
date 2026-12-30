package enough.core.screen

/**
 * Walks through an [ExitPlan] for each thing that has to leave the screen. Everything has a pace of its own, so
 * closing one thing never delays closing another.
 */
class Exiting {
    private class Progress(val plan: ExitPlan, var tried: Int = 0, var lastAt: Long = 0) {
        fun nextAt() = lastAt + plan.pauseMillis

        fun step(): ExitStep? = if (tried == 0) null else plan.steps[minOf(tried, plan.steps.size) - 1]

        /** A covered window stays covered, so nothing is left to do. */
        fun isFinished() = step() == ExitStep.COVER_WINDOW
    }

    private val underway = HashMap<Any, Progress>()

    /** The next step for [target], or null while the last one still needs time to work. */
    fun next(target: Any, plan: ExitPlan, nowMillis: Long): ExitStep? {
        val progress = underway.getOrPut(target) { Progress(plan) }
        if (progress.isFinished() || progress.tried > 0 && nowMillis < progress.nextAt()) return null
        progress.tried++
        progress.lastAt = nowMillis
        return progress.step()
    }

    /** The step now at work on [target]. */
    fun current(target: Any): ExitStep? = underway[target]?.step()

    /** When the last step has had its time, or null when none was taken. */
    fun nextAt(target: Any): Long? = underway[target]?.takeIf { it.tried > 0 }?.nextAt()

    /**
     * Forgets everything that has left, so that the next time starts with the first step. While the last step is at
     * work, something can be gone for a moment and come back, so it is forgotten only after that.
     */
    fun keepOnly(targets: Set<Any>, nowMillis: Long) {
        underway.entries.removeAll { (target, progress) -> target !in targets && nowMillis >= progress.nextAt() }
    }

    fun startOver() = underway.clear()

    /** When to look again whether the last steps worked. Null when no step is at work. */
    fun millisToNext(nowMillis: Long): Long? =
        underway.values.filterNot { it.isFinished() }.map { it.nextAt() - nowMillis }.filter { it > 0 }.minOrNull()
}
