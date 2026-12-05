package ru.omgtu.kolokhmatov.rapcatalog.data

import ru.omgtu.kolokhmatov.rapcatalog.data.storage.KeyValueStore
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.getJson
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.putJson

private const val THEME_KEY = "theme"
private const val LANGUAGE_KEY = "language"
private const val OPEN_ARTISTS_KEY = "open-artists"
private const val LIST_TAB_KEY = "list.tab"
private const val LIST_QUERY_KEY = "list.query"

private const val THEME_DARK = "dark"
private const val THEME_LIGHT = "light"

// MBID — UUID. Всё, что на него не похоже, в стек экранов не попадёт.
private val MBID = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")

// Что приложение помнит о сеансе: тема, язык, открытые карточки, вкладка
// и строка поиска списка. Значения маленькие и читаются на старте.
// Непонятное значение — то же, что отсутствующее: вернётся null.
class AppSettings(private val store: KeyValueStore) {
    var darkTheme: Boolean?
        get() = when (store.get(THEME_KEY)) {
            THEME_DARK -> true
            THEME_LIGHT -> false
            else -> null
        }
        set(value) = putOrRemove(THEME_KEY, value?.let { if (it) THEME_DARK else THEME_LIGHT })

    // Код языка: ru, en. Какие коды допустимы, решает интерфейс.
    var language: String?
        get() = store.get(LANGUAGE_KEY)
        set(value) = putOrRemove(LANGUAGE_KEY, value)

    // MBID карточек, открытых поверх списка, снизу вверх.
    var openArtists: List<String>
        get() = store.getJson<List<String>>(OPEN_ARTISTS_KEY).orEmpty().filter { it.matches(MBID) }
        set(value) = store.putJson(OPEN_ARTISTS_KEY, value)

    var listTab: String?
        get() = store.get(LIST_TAB_KEY)
        set(value) = putOrRemove(LIST_TAB_KEY, value)

    var listQuery: String
        get() = store.get(LIST_QUERY_KEY).orEmpty()
        set(value) = putOrRemove(LIST_QUERY_KEY, value.ifEmpty { null })

    private fun putOrRemove(key: String, value: String?) {
        if (value == null) store.remove(key) else store.put(key, value)
    }
}
