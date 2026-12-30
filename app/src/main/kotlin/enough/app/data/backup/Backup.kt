package enough.app.data.backup

import enough.app.data.AppSettings
import enough.core.rules.RuleSet
import enough.core.usage.BlockEntry
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageKey
import enough.core.usage.UsageRecord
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

    /** The history in this file, without anything that can't be true. */
    fun history(): UsageRecord = UsageRecord(
        usage = usage.filterKeys(::isTarget).flatMap { (key, times) ->
            times.filterKeys(::isBucket).map { (bucket, millis) ->
                UsageEntry(bucket, key, millis.coerceIn(0, Bucket.MILLIS))
            }
        },
        unlocks = unlocks.filter { (bucket, count) -> isBucket(bucket) && count in 1..Bucket.SECONDS },
        blocks = blocks.filter { isTarget(it.target) && isBucket(Bucket.at(it.at)) && it.reason.length <= LONGEST_KEY }
            .map { BlockEntry(it.at, it.target, it.reason) },
    )

    private fun isTarget(key: String) =
        key.length <= LONGEST_KEY && listOf(UsageKey.APP, UsageKey.SITE, UsageKey.SECTION).any(key::startsWith)

    private fun isBucket(bucket: Long) = bucket in 0..LAST_BUCKET

    companion object {
        const val FORMAT_VERSION = 1
        private const val LONGEST_KEY = 300

        /** The year 2100. */
        private const val LAST_BUCKET = 4_102_444_800 / Bucket.SECONDS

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
