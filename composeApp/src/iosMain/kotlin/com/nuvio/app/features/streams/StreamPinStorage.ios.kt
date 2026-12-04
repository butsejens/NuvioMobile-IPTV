package com.nuvio.app.features.streams

import com.nuvio.app.core.storage.ProfileScopedKey
import platform.Foundation.NSUserDefaults

internal actual object StreamPinStorage {
    private const val KEY = "nuvio_stream_pins"

    actual fun load(): String? = NSUserDefaults.standardUserDefaults.stringForKey(ProfileScopedKey.of(KEY))

    actual fun save(value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, forKey = ProfileScopedKey.of(KEY))
    }
}
