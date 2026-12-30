package enough.core.sync

import enough.core.decide.BlockReason
import enough.core.rules.RuleSet
import enough.core.rules.asReadableName
import enough.core.usage.Bucket
import enough.core.usage.UsageKey
import enough.core.usage.UsageRecord
import java.time.ZoneId

/** One request, and the stored rows it takes care of. */
data class SyncPiece(val body: SyncBody, val rows: UsageRecord)

/** Puts stored rows into the shape the server expects. One wrong row would make it refuse all of them. */
object SyncBodies {
    private val ZONE = Regex("[A-Za-z0-9_+/-]{1,64}")
    private val REASONS = BlockReason.entries.map(BlockReason::name)
    private val NOTHING = UsageRecord()

    /** As much of [rows] as one request can hold, oldest first. The rest is for the next one. */
    fun piece(
        rows: UsageRecord,
        rules: RuleSet?,
        health: SyncHealth,
        timeZone: ZoneId,
        appName: (packageName: String) -> String,
    ): SyncPiece = generateSequence(rows.first(SyncLimits.USAGE, SyncLimits.UNLOCKS, SyncLimits.BLOCKS), ::firstHalf)
        .map { SyncPiece(bodyOf(it, rules, health, timeZone, appName), it) }
        .first { it.body.isSmallEnough() || it.rows == NOTHING }

    /** A phone set to a bare offset has no name for its zone that others would understand. */
    fun nameOf(zone: ZoneId): String = zone.id.takeIf(ZONE::matches) ?: "UTC"

    private fun bodyOf(
        rows: UsageRecord,
        rules: RuleSet?,
        health: SyncHealth,
        timeZone: ZoneId,
        appName: (packageName: String) -> String,
    ): SyncBody {
        val usage = rows.usage.filter { UsageKey.isValid(it.key) }
        val blocks = rows.blocks.filter { UsageKey.isValid(it.key) && it.reason in REASONS }
        return SyncBody(
            timeZone = nameOf(timeZone),
            health = health,
            rules = rules,
            usage = usage.map { SyncUsage(it.bucket, it.key, (it.millis / 1000).coerceIn(0, Bucket.SECONDS)) },
            unlocks = rows.unlocks.map { (bucket, count) -> SyncUnlocks(bucket, count) },
            blocks = blocks.map { SyncBlock(it.atMillis / 1000, it.key, it.reason) },
            appNames = packagesIn(usage.map { it.key } + blocks.map { it.key })
                .associateWith { appName(it).asReadableName(SyncLimits.NAME_LENGTH) },
        )
    }

    private fun packagesIn(keys: List<String>): Set<String> =
        keys.filter { it.startsWith(UsageKey.APP) }.mapTo(LinkedHashSet()) { it.removePrefix(UsageKey.APP) }

    private fun SyncBody.isSmallEnough() =
        appNames.size <= SyncLimits.APP_NAMES && SyncJson.encode(this).encodeToByteArray().size <= SyncLimits.BYTES

    private fun firstHalf(rows: UsageRecord) =
        rows.first(rows.usage.size / 2, rows.unlocks.size / 2, rows.blocks.size / 2)

    private fun UsageRecord.first(usage: Int, unlocks: Int, blocks: Int) = UsageRecord(
        this.usage.take(usage),
        this.unlocks.entries.take(unlocks).associate { it.toPair() },
        this.blocks.take(blocks),
    )
}
