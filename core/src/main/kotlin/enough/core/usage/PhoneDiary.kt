package enough.core.usage

/** Turns Android's diary into the numbers this app stores. Reading the same days again gives the same numbers. */
class PhoneDiary(private val notCounted: Set<String>) {
    private val spans = AppSpans()
    private val unlocks = HashMap<Long, Int>()
    private var isLocked = true

    fun add(event: PhoneEvent) {
        spans.add(event)
        when (event.kind) {
            PhoneEvent.Kind.LOCKED, PhoneEvent.Kind.STARTED_UP -> isLocked = true
            PhoneEvent.Kind.UNLOCKED -> countUnlock(event.atMillis)
            else -> Unit
        }
    }

    fun until(nowMillis: Long): UsageRecord {
        val tally = UsageTally()
        for (span in spans.until(nowMillis)) {
            if (span.app in notCounted) continue
            for (piece in Bucket.split(span.fromMillis, span.untilMillis)) {
                tally.add(piece.bucket, UsageKey.app(span.app), piece.millis)
            }
        }
        val usage = tally.takeChanges().map { (slot, millis) -> UsageEntry(slot.bucket, slot.key, millis) }
        return UsageRecord(usage, unlocks.toMap())
    }

    /** Some phones report one unlock twice. */
    private fun countUnlock(atMillis: Long) {
        if (isLocked) unlocks.merge(Bucket.at(atMillis), 1, Int::plus)
        isLocked = false
    }
}
