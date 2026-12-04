package com.nuvio.app.core.storage

/** Small on-device settings (night mode level, private viewing), kept on this device only. */
internal expect object LocalSettingStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
}
