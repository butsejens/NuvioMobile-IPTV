package com.nuvio.app.features.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * How fast the playing stream downloads, for the loading screen. The engines report on their
 * existing progress tick; the rate is smoothed so the number doesn't jump. Idea from Nuvio Mobile
 * Enhanced (github.com/luqmanfadlli/NuvioMobile-Enhanced), GPL-3.0.
 */
internal object PlayerNetworkSpeed {
    private const val SMOOTHING = 0.6
    private val _bytesPerSecond = MutableStateFlow<Long?>(null)
    val bytesPerSecond: StateFlow<Long?> = _bytesPerSecond.asStateFlow()

    fun report(bytesPerSecond: Long) {
        if (bytesPerSecond <= 0L) return
        val previous = _bytesPerSecond.value
        _bytesPerSecond.value = previous?.let { (it * (1 - SMOOTHING) + bytesPerSecond * SMOOTHING).toLong() } ?: bytesPerSecond
    }

    fun reset() {
        _bytesPerSecond.value = null
    }
}

internal fun formatNetworkSpeed(bytesPerSecond: Long): String {
    val value = bytesPerSecond.coerceAtLeast(0L)
    return when {
        value >= 1_000_000L -> {
            val tenths = (value + 50_000L) / 100_000L
            "${tenths / 10}.${tenths % 10} MB/s"
        }
        value >= 1_000L -> "${(value + 500L) / 1_000L} KB/s"
        else -> "$value B/s"
    }
}
