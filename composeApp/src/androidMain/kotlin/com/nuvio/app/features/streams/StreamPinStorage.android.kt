package com.nuvio.app.features.streams

import android.content.Context
import android.content.SharedPreferences
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object StreamPinStorage {
    private const val PREFERENCES_NAME = "nuvio_stream_pins"
    private const val KEY = "pinned_sources"

    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    actual fun load(): String? = preferences?.getString(ProfileScopedKey.of(KEY), null)

    actual fun save(value: String) {
        preferences?.edit()?.putString(ProfileScopedKey.of(KEY), value)?.apply()
    }
}
