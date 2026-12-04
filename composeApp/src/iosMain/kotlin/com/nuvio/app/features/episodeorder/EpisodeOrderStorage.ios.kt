package com.nuvio.app.features.episodeorder

import com.nuvio.app.core.storage.ProfileScopedKey
import platform.Foundation.NSUserDefaults

actual object EpisodeOrderStorage {
    private const val KEY = "nuvio_episode_orders"

    actual fun load(): String? = NSUserDefaults.standardUserDefaults.stringForKey(ProfileScopedKey.of(KEY))

    actual fun save(value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, forKey = ProfileScopedKey.of(KEY))
    }
}
