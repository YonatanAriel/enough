package enough.core.sync

import enough.core.rules.RuleSet
import kotlinx.serialization.Serializable

/** What the phone sends to `POST /v1/sync`. Everything but the time zone and the health is left out when unchanged. */
@Serializable
data class SyncBody(
    val version: Int = FORMAT_VERSION,
    val timeZone: String,
    val health: SyncHealth,
    val rules: RuleSet? = null,
    val usage: List<SyncUsage> = emptyList(),
    val unlocks: List<SyncUnlocks> = emptyList(),
    val blocks: List<SyncBlock> = emptyList(),
    /** Package to name, for the apps in this body. */
    val appNames: Map<String, String> = emptyMap(),
) {
    companion object {
        const val FORMAT_VERSION = 1
    }
}

/** [state] is a name from GuardHealth, [lastSeen] is in milliseconds since 1970. */
@Serializable
data class SyncHealth(val state: String, val lastSeen: Long)

/** Sending the same bucket and target again replaces the earlier value. */
@Serializable
data class SyncUsage(val bucket: Long, val target: String, val seconds: Long)

@Serializable
data class SyncUnlocks(val bucket: Long, val count: Int)

/** [at] is in milliseconds since 1970. */
@Serializable
data class SyncBlock(val at: Long, val target: String, val reason: String)

@Serializable
data class SyncAnswer(val ok: Boolean = false)
