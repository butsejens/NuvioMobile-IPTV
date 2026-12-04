package com.nuvio.app.features.player

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerNetworkSpeedTest {

    @Test
    fun speedsReadAsMegabytesKilobytesOrBytes() {
        assertEquals("4.2 MB/s", formatNetworkSpeed(4_230_000))
        assertEquals("850 KB/s", formatNetworkSpeed(850_000))
        assertEquals("300 B/s", formatNetworkSpeed(300))
    }

    @Test
    fun theRateIsSmoothedAndResetBetweenPlaybacks() {
        PlayerNetworkSpeed.reset()
        PlayerNetworkSpeed.report(1_000_000)
        PlayerNetworkSpeed.report(2_000_000)
        assertEquals(1_600_000L, PlayerNetworkSpeed.bytesPerSecond.value)
        PlayerNetworkSpeed.reset()
        assertEquals(null, PlayerNetworkSpeed.bytesPerSecond.value)
    }
}

class SyncByEarTest {

    @kotlin.test.Test
    fun aSubtitleSeenAfterItsLineWasHeardComesEarlier() {
        // Heard at 10.0 s, saw at 10.8 s: the subtitle is 800 ms late, so it moves 800 ms earlier.
        kotlin.test.assertEquals(-800, syncByEarDelayMs(currentDelayMs = 0, heardMs = 10_000, sawMs = 10_800))
        kotlin.test.assertEquals(700, syncByEarDelayMs(currentDelayMs = 200, heardMs = 5_500, sawMs = 5_000))
    }

    @kotlin.test.Test
    fun theDelayStaysWithinItsLimits() {
        kotlin.test.assertEquals(SUBTITLE_DELAY_MIN_MS, syncByEarDelayMs(0, heardMs = 0, sawMs = 120_000))
    }
}
