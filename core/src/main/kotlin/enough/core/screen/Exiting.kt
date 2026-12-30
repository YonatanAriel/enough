package enough.core.screen

/**
 * Walks through an [ExitPlan] for each thing that has to leave the screen. Everything has a pace of its own, so
 * closing one thing never delays closing another.
 */
class Exiting {
    private class Progress(var plan: ExitPlan, var tried: Int = 0, var lastAt: Long = 0)

    private val underway = HashMap<Any, Progress>()

    /** The next step for [target], or null while the last one still needs time to work. */
    fun next(target: Any, plan: ExitPlan, nowMillis: Long): ExitStep? {
        val progress = underway.getOrPut(target) { Progress(plan) }
        if (progress.tried > 0 && nowMillis - progress.lastAt < progress.plan.pauseMillis) return null
        progress.plan = plan
        val step = plan.steps[progress.tried.coerceAtMost(plan.steps.lastIndex)]
        progress.tried++
        progress.lastAt = nowMillis
        return step
    }

    /** Forgets everything that has left, so that the next time starts with the first step. */
    fun keepOnly(targets: Set<Any>) {
        underway.keys.retainAll(targets)
    }

    /** When to look again whether the last steps worked. Null when nothing is being closed. */
    fun millisToNext(nowMillis: Long): Long? =
        underway.values.minOfOrNull { (it.lastAt + it.plan.pauseMillis - nowMillis).coerceAtLeast(0) }
}
