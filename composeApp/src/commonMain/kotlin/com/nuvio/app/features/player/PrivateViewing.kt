package com.nuvio.app.features.player

import com.nuvio.app.core.storage.LocalSettingStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Private viewing: play without saving watch progress, Continue Watching or watched status, and
 * without telling Trakt or other trackers. On this device only. Idea from Nuvio Mobile Enhanced
 * (github.com/luqmanfadlli/NuvioMobile-Enhanced), GPL-3.0.
 */
internal object PrivateViewing {
    private const val STORAGE_KEY = "private_viewing"
    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()
    private var loaded = false

    fun isEnabled(): Boolean {
        ensureLoaded()
        return _enabled.value
    }

    fun setEnabled(value: Boolean) {
        ensureLoaded()
        _enabled.value = value
        LocalSettingStore.put(STORAGE_KEY, value.toString())
    }

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        _enabled.value = LocalSettingStore.get(STORAGE_KEY) == "true"
    }
}
