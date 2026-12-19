package com.lumatube.app.core.media

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer

/**
 * Built-in 5-band audio equalizer & loudness normalization wrapper.
 * Safely degrades on devices or ROMs that do not expose hardware audio effects.
 */
class EqualizerManager {
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = false }
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply { enabled = false }
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
    }

    fun setBandLevel(band: Short, levelMb: Short) {
        runCatching { equalizer?.setBandLevel(band, levelMb) }
    }

    fun getBandCount(): Short = runCatching { equalizer?.numberOfBands ?: 0 }.getOrDefault(0)

    fun setLoudnessBoostEnabled(enabled: Boolean, gainMb: Int = 400) {
        runCatching {
            loudnessEnhancer?.setTargetGain(if (enabled) gainMb else 0)
            loudnessEnhancer?.enabled = enabled
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        loudnessEnhancer = null
        attachedSessionId = 0
    }
}
