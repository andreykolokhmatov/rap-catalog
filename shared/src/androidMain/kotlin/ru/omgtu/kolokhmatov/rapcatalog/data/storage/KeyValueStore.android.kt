package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberKeyValueStore(name: String): KeyValueStore {
    requireStoreKey(name)
    val context = LocalContext.current.applicationContext
    return remember(name) {
        PreferencesStore(context.getSharedPreferences(name, Context.MODE_PRIVATE))
    }
}

// apply() пишет на диск в фоне, а в памяти значение меняет сразу:
// следующий get его уже видит.
private class PreferencesStore(private val preferences: SharedPreferences) : KeyValueStore {
    override fun get(key: String): String? = preferences.getString(key, null)

    override fun put(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        preferences.edit().remove(key).apply()
    }
}
