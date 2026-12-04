package com.nuvio.app.core.storage

import android.content.Context
import android.content.SharedPreferences

internal actual object LocalSettingStore {
    private const val PREFERENCES_NAME = "nuvio_local_settings"

    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    actual fun get(key: String): String? = preferences?.getString(key, null)

    actual fun put(key: String, value: String) {
        preferences?.edit()?.putString(key, value)?.apply()
    }
}
