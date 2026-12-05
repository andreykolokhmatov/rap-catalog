package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import web.storage.localStorage

@Composable
actual fun rememberKeyValueStore(name: String): KeyValueStore {
    requireStoreKey(name)
    return remember(name) { LocalStorageStore(prefix = "$name.") }
}

// localStorage один на сайт, хранилища различаются префиксом ключа.
// Браузер может отказать: приватный режим, квота в 5 МБ кончилась — тогда
// чтение даёт null, а запись молча не происходит.
private class LocalStorageStore(private val prefix: String) : KeyValueStore {
    override fun get(key: String): String? = try {
        localStorage.getItem(prefix + key)
    } catch (_: Throwable) {
        null
    }

    override fun put(key: String, value: String) {
        try {
            localStorage.setItem(prefix + key, value)
        } catch (_: Throwable) {
        }
    }

    override fun remove(key: String) {
        try {
            localStorage.removeItem(prefix + key)
        } catch (_: Throwable) {
        }
    }
}
