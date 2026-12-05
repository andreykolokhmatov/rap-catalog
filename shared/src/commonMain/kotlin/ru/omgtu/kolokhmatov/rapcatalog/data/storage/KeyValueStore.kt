package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import androidx.compose.runtime.Composable

// Всё, что приложение помнит между запусками, — строки по ключу. Значения
// сложнее строки кодирует в JSON тот, кто их кладёт. Хранилищ несколько,
// по имени: настройки маленькие и читаются на старте, кэш каталога большой
// и читается только из репозитория, и смешивать их в одном файле незачем.
//
// Запись — по возможности: диск полон или браузер не дал места — значение
// не сохранится, но приложение не упадёт.
interface KeyValueStore {
    fun get(key: String): String?

    fun put(key: String, value: String)

    fun remove(key: String)
}

// Хранилище платформы: SharedPreferences на Android, файлы в каталоге данных
// пользователя на desktop, localStorage в браузере, NSUserDefaults на iOS.
// Composable — потому что Android без Context хранилище не откроет.
@Composable
expect fun rememberKeyValueStore(name: String): KeyValueStore

// Ключи и имена хранилищ — из латиницы, цифр, точки, дефиса и подчёркивания:
// на desktop это имена файлов.
internal val STORE_KEY = Regex("[A-Za-z0-9._-]+")

internal fun requireStoreKey(key: String) {
    require(key.matches(STORE_KEY)) { "Ключ хранилища не годится в имя файла: $key" }
}

// Хранилище в памяти: для тестов и превью.
class InMemoryKeyValueStore(initial: Map<String, String> = emptyMap()) : KeyValueStore {
    private val values = initial.toMutableMap()

    override fun get(key: String): String? = values[key]

    override fun put(key: String, value: String) {
        values[key] = value
    }

    override fun remove(key: String) {
        values.remove(key)
    }
}
