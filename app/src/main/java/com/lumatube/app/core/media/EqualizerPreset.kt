package com.lumatube.app.core.media

/**
 * 5-band equalizer presets (millibels) compatible with EqualizerManager.
 */
enum class EqualizerPreset(val label: String, val bandLevelsMb: ShortArray) {
    FLAT("Flat", shortArrayOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Boost", shortArrayOf(450, 280, 0, -60, 80)),
    VOCAL_LECTURE("Vocal / Lecture", shortArrayOf(-120, 80, 320, 360, 120)),
    CINEMA("Cinema", shortArrayOf(300, 120, 0, 140, 260)),
    NIGHT("Night", shortArrayOf(-160, 60, 180, 80, -120));

    fun applyTo(manager: EqualizerManager) {
        val count = manager.getBandCount().toInt().coerceAtMost(bandLevelsMb.size)
        for (i in 0 until count) {
            manager.setBandLevel(i.toShort(), bandLevelsMb[i])
        }
        manager.setEqualizerEnabled(this != FLAT)
    }
}
