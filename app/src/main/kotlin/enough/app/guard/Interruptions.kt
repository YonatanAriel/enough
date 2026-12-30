package enough.app.guard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.Looper

/**
 * Knows when the phone rings, a call runs or an alarm sounds. These often show only a small banner, which our cover
 * would hide, and no window event tells about them. Sound does. No permission is needed for that.
 */
class Interruptions(private val context: Context, private val onChange: () -> Unit) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private var sounding = emptySet<Int>()

    /** A phone or internet call runs or rings. Apps that ring by themselves only play a sound, without a call mode. */
    val isCall: Boolean get() = audio.mode != AudioManager.MODE_NORMAL || sounding.any { it in CALLS }

    /** Something that must stay visible is going on. */
    val isActive: Boolean get() = sounding.isNotEmpty() || isCall

    private val sounds = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(playing: List<AudioPlaybackConfiguration>) {
            val sounds = playing.urgent()
            if (sounds == sounding) return
            sounding = sounds
            safely("sound changed", onChange)
        }
    }

    private val modes = AudioManager.OnModeChangedListener { safely("call changed", onChange) }

    fun start() {
        sounding = audio.activePlaybackConfigurations.urgent()
        audio.registerAudioPlaybackCallback(sounds, Handler(Looper.getMainLooper()))
        audio.addOnModeChangedListener(context.mainExecutor, modes)
    }

    fun stop() {
        audio.unregisterAudioPlaybackCallback(sounds)
        audio.removeOnModeChangedListener(modes)
    }

    private fun List<AudioPlaybackConfiguration>.urgent(): Set<Int> =
        map { it.audioAttributes.usage }.filterTo(HashSet()) { it in URGENT }

    private companion object {
        val CALLS = setOf(AudioAttributes.USAGE_NOTIFICATION_RINGTONE, AudioAttributes.USAGE_VOICE_COMMUNICATION)
        val URGENT = CALLS + AudioAttributes.USAGE_ALARM
    }
}
