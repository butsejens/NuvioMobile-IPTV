// Adapted from Nuvio Mobile Enhanced (github.com/luqmanfadlli/NuvioMobile-Enhanced), GPL-3.0.
package com.nuvio.app.features.player

import com.nuvio.app.core.storage.LocalSettingStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How much night mode lifts dialogue and quiet sounds: Light +6 dB, Medium +10 dB, Strong +15 dB. */
enum class NightMode(val settingValue: String) {
    OFF("off"),
    LIGHT("light"),
    MEDIUM("medium"),
    STRONG("strong");

    /** The player button's next level: off, light, medium, strong, off. */
    fun next(): NightMode = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromSettingValue(value: String?): NightMode = entries.firstOrNull { it.settingValue == value } ?: OFF
    }
}

/** The night mode level every player engine follows. */
internal object PlayerNightMode {
    const val MPV_FILTER_LABEL = "@nuvio_night"
    private const val STORAGE_KEY = "night_mode"

    private val _mode = MutableStateFlow(NightMode.OFF)
    val mode: StateFlow<NightMode> = _mode.asStateFlow()
    private var loaded = false

    /** Read by the audio thread on every buffer: a plain field read. */
    fun current(): NightMode {
        ensureLoaded()
        return _mode.value
    }

    fun cycle() {
        ensureLoaded()
        val next = _mode.value.next()
        _mode.value = next
        LocalSettingStore.put(STORAGE_KEY, next.settingValue)
    }

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        _mode.value = NightMode.fromSettingValue(LocalSettingStore.get(STORAGE_KEY))
    }

    /** The same lift for libmpv, as an FFmpeg filter chain. */
    fun mpvFilter(level: NightMode): String {
        val makeup = when (level) {
            NightMode.OFF -> "1"
            NightMode.LIGHT -> "2.0"
            NightMode.MEDIUM -> "3.16"
            NightMode.STRONG -> "5.62"
        }
        return "$MPV_FILTER_LABEL:lavfi=[" +
            "aresample=ochl=stereo:clev=1.0:slev=0.707," +
            "acompressor=threshold=0.063:ratio=6:attack=5:release=300:makeup=$makeup:detection=rms," +
            "alimiter=limit=0.94:attack=1:release=150:level=0" +
            "]"
    }
}
