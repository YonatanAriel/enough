package enough.app.health

/** Whether blocking works right now, in the words the owner needs. */
enum class GuardHealth {
    RUNNING,

    /** Turned off inside the app, by typing the text. */
    PAUSED,

    /** Turned off in Android's settings by the owner. That is their right, so nothing nags about it. */
    OFF_BY_OWNER,

    /** Not switched on yet. */
    NOT_SET_UP,

    /** Should be running and isn't. The owner has to know. */
    STOPPED,
}
