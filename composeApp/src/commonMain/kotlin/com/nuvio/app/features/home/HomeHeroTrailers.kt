package com.nuvio.app.features.home

import com.nuvio.app.core.storage.LocalSettingStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Trailers in the Home hero, instead of a still backdrop (idea from Nuvio Mobile Enhanced,
 * github.com/luqmanfadlli/NuvioMobile-Enhanced, GPL-3.0). On by default; kept on this device.
 */
internal object HomeHeroTrailers {
    /** How long the artwork stays before its trailer starts. */
    const val START_DELAY_MS = 2_000L
    private const val STORAGE_KEY = "home_hero_trailers"

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()
    private var loaded = false

    fun ensureLoaded() {
        if (loaded) return
        loaded = true
        _enabled.value = LocalSettingStore.get(STORAGE_KEY) != "false"
    }

    fun setEnabled(value: Boolean) {
        ensureLoaded()
        _enabled.value = value
        LocalSettingStore.put(STORAGE_KEY, value.toString())
    }
}
