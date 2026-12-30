package enough.core.usage

/** Time of one target in one quarter of an hour. */
data class UsageEntry(val bucket: Long, val key: String, val millis: Long)

/** One time something was closed. [reason] is the name of a block reason. */
data class BlockEntry(val atMillis: Long, val key: String, val reason: String)

/** What is stored about a stretch of time. [unlocks] is counted per quarter of an hour. */
data class UsageRecord(
    val usage: List<UsageEntry> = emptyList(),
    val unlocks: Map<Long, Int> = emptyMap(),
    val blocks: List<BlockEntry> = emptyList(),
)
