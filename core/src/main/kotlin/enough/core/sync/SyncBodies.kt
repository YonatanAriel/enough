package enough.core.sync

import enough.core.rules.RuleSet
import enough.core.rules.asReadableName
import enough.core.usage.Bucket
import enough.core.usage.UsageKey
import enough.core.usage.UsageRecord

/** Puts stored rows into the shape the server expects. */
object SyncBodies {
    private const val LONGEST_NAME = 100
    private val ZONE = Regex("[A-Za-z0-9_+/-]{1,64}")

    fun of(
        record: UsageRecord,
        rules: RuleSet?,
        health: SyncHealth,
        timeZone: String,
        nameOf: (packageName: String) -> String,
    ) = SyncBody(
        timeZone = timeZone.takeIf(ZONE::matches) ?: "UTC",
        health = health,
        rules = rules,
        usage = record.usage.map { SyncUsage(it.bucket, it.key, (it.millis / 1000).coerceIn(0, Bucket.SECONDS)) },
        unlocks = record.unlocks.map { (bucket, count) -> SyncUnlocks(bucket, count) },
        blocks = record.blocks.map { SyncBlock(it.atMillis, it.key, it.reason) },
        appNames = record.packages().associateWith { nameOf(it).asReadableName(LONGEST_NAME) },
    )

    private fun UsageRecord.packages(): Set<String> =
        (usage.map { it.key } + blocks.map { it.key })
            .filter { it.startsWith(UsageKey.APP) }
            .map { it.removePrefix(UsageKey.APP) }
            .toSet()
}
