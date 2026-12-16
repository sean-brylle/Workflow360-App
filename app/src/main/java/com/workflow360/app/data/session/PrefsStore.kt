package com.workflow360.app.data.session

import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Thin wrapper around SharedPreferences that can also be observed as a Flow.
 * Holds small settings only (session user id, theme, switches, last sync time); business data is in Room.
 */
class PrefsStore(private val prefs: SharedPreferences) {

    fun getString(key: String): String? = prefs.getString(key, null)
    fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)
    fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
    fun putLong(key: String, value: Long) = prefs.edit().putLong(key, value).apply()
    fun remove(key: String) = prefs.edit().remove(key).apply()

    /** Emits the current value immediately and again every time [key] changes. */
    fun <T> observe(key: String, read: (SharedPreferences) -> T): Flow<T> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, changedKey ->
            if (changedKey == key) trySend(read(p))
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(read(prefs))
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()
}
