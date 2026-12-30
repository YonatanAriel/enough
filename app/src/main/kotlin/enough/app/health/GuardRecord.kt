package enough.app.health

import kotlinx.serialization.Serializable

/** When the guard last connected and whether Android said goodbye to it since. Written only by the guard. */
@Serializable
data class GuardRecord(val connectedAt: Long, val goodbyeAt: Long? = null) {

    fun goodbye(phoneMayInterfere: Boolean): Goodbye = when {
        goodbyeAt == null -> Goodbye.NONE
        phoneMayInterfere && goodbyeAt - connectedAt in 0..AT_ONCE_MILLIS -> Goodbye.AT_ONCE
        else -> Goodbye.SAID
    }
}

private const val AT_ONCE_MILLIS = 5_000L
