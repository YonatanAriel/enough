package enough.app.sync

import android.content.Context
import enough.app.data.JsonFile
import enough.app.health.GuardHealth
import enough.core.rules.RuleSet
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Why nothing gets through to the server. */
@Serializable
enum class SyncProblem {
    /** No answer, or not from our server. Tried again by itself. */
    UNREACHABLE,

    /** The key isn't valid any more. Nothing is sent until the owner connects again. */
    REFUSED,

    /** The server's free limit is used up. Tried again by itself. */
    FULL_FOR_TODAY,
}

/** What has to be remembered between two times of sending. */
@Serializable
data class SyncState(
    val lastSentAt: Long? = null,
    val problem: SyncProblem? = null,
    /** The rules the server has. */
    val sentRules: RuleSet? = null,
    val guardHealth: GuardHealth = GuardHealth.NOT_SET_UP,
    /** When the guard was last seen running. */
    val guardSeenAt: Long = 0,
    /** The addresses of servers that still hold what the owner deleted. Remembered beyond disconnecting. */
    @Serializable(with = Addresses::class) val deleteAt: Set<String> = emptySet(),
) {
    /** The newest comes last. */
    fun hasToDeleteAt(url: String) = copy(deleteAt = (deleteAt - url + url).toList().takeLast(MOST_SERVERS).toSet())

    fun hasDeletedAt(url: String) = copy(deleteAt = deleteAt - url)

    companion object {
        /** More than anybody has, and still a small file. */
        const val MOST_SERVERS = 20
    }
}

/** Keeps the [SyncState] in a file of its own, away from the settings and the backup. */
class SyncStateStore(context: Context) {
    private val file = JsonFile(
        File(context.filesDir, "sync.json"),
        encode = { json.encodeToString(SyncState.serializer(), it) },
        decode = { runCatching { json.decodeFromString(SyncState.serializer(), it) }.getOrNull() },
    )

    fun read(): SyncState = file.read() ?: SyncState()

    fun save(state: SyncState): Boolean = file.write(state)

    fun delete() = file.delete()

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
