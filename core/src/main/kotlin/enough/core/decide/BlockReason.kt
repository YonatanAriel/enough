package enough.core.decide

/** Why something was closed. Stored and synced under these names, so they never change. */
enum class BlockReason { DAILY_LIMIT, BLOCKED_HOURS, SECTION }
