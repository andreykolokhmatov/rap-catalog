package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberKeyValueStore(name: String): KeyValueStore {
    requireStoreKey(name)
    return remember(name) { LocalStorageStore(prefix = "$name.") }
}

// То же localStorage, что и в js, но через js(): обёрток kotlin-browser под
// Wasm нет. Отказ браузера ловится в самом JavaScript, до границы с Wasm.
private class LocalStorageStore(private val prefix: String) : KeyValueStore {
    override fun get(key: String): String? = storageGet(prefix + key)

    override fun put(key: String, value: String) = storageSet(prefix + key, value)

    override fun remove(key: String) = storageRemove(prefix + key)
}

private fun storageGet(key: String): String? =
    js("(() => { try { return localStorage.getItem(key); } catch (e) { return null; } })()")

private fun storageSet(key: String, value: String): Unit =
    js("(() => { try { localStorage.setItem(key, value); } catch (e) {} })()")

private fun storageRemove(key: String): Unit =
    js("(() => { try { localStorage.removeItem(key); } catch (e) {} })()")
