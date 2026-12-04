package com.nuvio.app.features.episodeorder

import android.content.Context
import android.content.SharedPreferences
import com.nuvio.app.core.storage.ProfileScopedKey

actual object EpisodeOrderStorage {
    private const val PREFERENCES_NAME = "nuvio_episode_orders"
    private const val KEY = "episode_orders"

    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    actual fun load(): String? = preferences?.getString(ProfileScopedKey.of(KEY), null)

    actual fun save(value: String) {
        preferences?.edit()?.putString(ProfileScopedKey.of(KEY), value)?.apply()
    }
}
