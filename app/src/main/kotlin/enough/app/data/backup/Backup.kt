package enough.app.data.backup

import enough.app.data.AppSettings
import enough.core.decide.BlockReason
import enough.core.rules.RuleSet
import enough.core.usage.BlockEntry
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageKey
import enough.core.usage.UsageLimits
import enough.core.usage.UsageRecord
import java.time.ZonedDateTime
import kotlinx.serialization.Serializable

/**
 * Everything the owner may want to take to another phone, in one file. The connection to the owner's server isn't
 * part of it, because it holds a key.
 */
@Serializable
data class Backup(
    val version: Int = FORMAT_VERSION,
    val createdAt: String,
    val rules: RuleSet,
    val settings: AppSettings,
    /** Target, then quarter of an hour, then milliseconds. Naming each target once keeps the file small. */
    val usage: Map<String, Map<Long, Long>> = emptyMap(),
    val unlocks: Map<Long, Int> = emptyMap(),
    val blocks: List<Block> = emptyList(),
) {
    @Serializable
    data class Block(val at: Long, val target: String, val reason: String)

    /**
     * The history in this file up to [now], without anything that can't be true. Time that is still to come would use
     * up the limits of days ahead.
     */
    fun history(now: ZonedDateTime): UsageRecord {
        val nowMillis = now.toInstant().toEpochMilli()
        val buckets = 0..Bucket.at(nowMillis)
        val entries = usage.filterKeys(UsageKey::isValid).flatMap { (key, times) ->
            times.filterKeys(buckets::contains).map { (bucket, millis) ->
                UsageEntry(bucket, key, millis.coerceIn(0, Bucket.MILLIS))
            }
        }
        return UsageRecord(
            usage = UsageLimits.cut(entries),
            unlocks = unlocks.filter { (bucket, count) -> bucket in buckets && count in 1..Bucket.SECONDS },
            blocks = blocks.filter { UsageKey.isValid(it.target) && it.at in 0..nowMillis && it.reason in REASONS }
                .map { BlockEntry(it.at, it.target, it.reason) },
        )
    }

    companion object {
        const val FORMAT_VERSION = 1
        private val REASONS = BlockReason.entries.map(BlockReason::name)

        fun of(createdAt: String, rules: RuleSet, settings: AppSettings, history: UsageRecord) = Backup(
            createdAt = createdAt,
            rules = rules,
            settings = settings,
            usage = history.usage.groupBy(UsageEntry::key).mapValues { (_, entries) ->
                entries.associate { it.bucket to it.millis }
            },
            unlocks = history.unlocks,
            blocks = history.blocks.map { Block(it.atMillis, it.key, it.reason) },
        )
    }
}
