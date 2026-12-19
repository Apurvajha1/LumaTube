package com.lumatube.app.core.media

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl

/**
 * Builds a Media3 DefaultLoadControl tuned for the active network class
 * (Wi-Fi / unmetered vs. cellular / metered) to minimize startup latency and rebuffering.
 */
object NetworkLoadControlFactory {

    @OptIn(UnstableApi::class)
    fun create(context: Context): DefaultLoadControl {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isUnmetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true

        val (minBufferMs, maxBufferMs, playbackBufferMs, rebufferMs) = if (isUnmetered) {
            // Wi-Fi / unmetered: larger buffer window for instant seeking and zero stalls
            intArrayOf(15_000, 60_000, 1_500, 3_000)
        } else {
            // Cellular / metered: conserve data while still starting quickly
            intArrayOf(10_000, 35_000, 2_000, 4_000)
        }

        return DefaultLoadControl.Builder()
            .setBufferDurationsMs(minBufferMs, maxBufferMs, playbackBufferMs, rebufferMs)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
    }
}
