package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import kotlinx.serialization.json.Json

internal val StorageJson = Json { ignoreUnknownKeys = true }

// Битое значение — то же, что отсутствующее: обрезанный файл, чужой JSON
// или формат прошлой версии приложения не роняют старт, а дают null.
internal inline fun <reified T> KeyValueStore.getJson(key: String): T? {
    val text = get(key) ?: return null
    return try {
        StorageJson.decodeFromString<T>(text)
    } catch (_: IllegalArgumentException) {
        // SerializationException — наследник IllegalArgumentException.
        null
    }
}

internal inline fun <reified T> KeyValueStore.putJson(key: String, value: T) {
    put(key, StorageJson.encodeToString(value))
}
