package enough.app.health

/** What to do about a guard that stopped. Never called when the owner switched it off. */
fun interface GuardRepair {
    fun attempt(cause: StopCause)
}
