package com.nuvio.app.core.storage

import platform.Foundation.NSUserDefaults

internal actual object LocalSettingStore {
    private const val PREFIX = "nuvio_local_"

    actual fun get(key: String): String? = NSUserDefaults.standardUserDefaults.stringForKey(PREFIX + key)

    actual fun put(key: String, value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, forKey = PREFIX + key)
    }
}
