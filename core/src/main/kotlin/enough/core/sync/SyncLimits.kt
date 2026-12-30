package enough.core.sync

/** The most the server takes in one request. The same numbers stand in `server/src/sync/limits.ts`. */
object SyncLimits {
    const val BYTES = 128 * 1024
    const val USAGE = 1000
    const val UNLOCKS = 200
    const val BLOCKS = 500
    const val APP_NAMES = 500
    const val NAME_LENGTH = 100
}
