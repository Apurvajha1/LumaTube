package com.lumatube.app.core.media

import java.io.Closeable
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Safe JNI wrapper for the native C++17 `luma-dsp` engine.
 * Falls back gracefully to a pure-Kotlin no-op / RMS analyzer if the native
 * library cannot be loaded on an unsupported ABI.
 */
object NativeDspBridge {
    val isAvailable: Boolean = runCatching {
        System.loadLibrary("luma-dsp")
        true
    }.getOrDefault(false)

    private external fun nativeCreate(): Long
    private external fun nativeDestroy(handle: Long)
    private external fun nativeProcessPcm16(
        handle: Long,
        samples: ShortArray,
        count: Int,
        gainDb: Float,
        ceiling: Float
    ): Float

    private external fun nativeComputeRmsDb(samples: ShortArray, count: Int): Float

    fun createSession(): Session = Session(
        handle = if (isAvailable) runCatching { nativeCreate() }.getOrDefault(0L) else 0L
    )

    fun computeRmsDb(samples: ShortArray, count: Int = samples.size): Float {
        if (count <= 0 || samples.isEmpty()) return -96f
        val safeCount = count.coerceAtMost(samples.size)
        if (isAvailable) {
            return nativeComputeRmsDb(samples, safeCount)
        }
        var sumSq = 0.0
        for (i in 0 until safeCount) {
            val s = samples[i] / 32768.0
            sumSq += s * s
        }
        val rms = sqrt(sumSq / safeCount)
        return (20.0 * log10(rms + 1e-6)).toFloat().coerceIn(-96f, 0f)
    }

    class Session internal constructor(private var handle: Long) : Closeable {
        fun processPcm16(
            samples: ShortArray,
            count: Int = samples.size,
            gainDb: Float = 6f,
            ceiling: Float = 0.95f
        ): Float {
            if (count <= 0 || samples.isEmpty()) return -96f
            val safeCount = count.coerceAtMost(samples.size)
            val h = handle
            if (isAvailable && h != 0L) {
                return nativeProcessPcm16(h, samples, safeCount, gainDb, ceiling)
            }
            return computeRmsDb(samples, safeCount)
        }

        override fun close() {
            val h = handle
            if (isAvailable && h != 0L) {
                handle = 0L
                nativeDestroy(h)
            }
        }
    }
}
