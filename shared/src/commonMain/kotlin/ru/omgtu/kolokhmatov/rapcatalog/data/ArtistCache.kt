package ru.omgtu.kolokhmatov.rapcatalog.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.KeyValueStore
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.STORE_KEY
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.StoredArtist
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.StoredPage
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.getJson
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.putJson
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.toArtist
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.toPage
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.toStored
import ru.omgtu.kolokhmatov.rapcatalog.domain.Artist
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistPage
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistRepository

// Сколько страниц общего каталога помнить: 10 × 30 = 300 исполнителей.
// Поиск не сохраняется — без сети ищется только по избранному.
internal const val CACHED_PAGES = 10

// Сколько карточек помнить. Избранные не вытесняются и в счёт не идут.
internal const val CACHED_ARTISTS = 60

private const val PAGE_KEY = "page."
private const val ARTIST_KEY = "artist."
private const val ARTIST_INDEX_KEY = "artists.index"

// То, что каталог показывал в прошлые запуски: первые страницы списка
// и открытые карточки. Каждая запись — JSON под своим ключом.
// Вызывается из репозитория, то есть уже не на главном потоке.
internal class ArtistCache(
    private val store: KeyValueStore,
    private val isPinned: (id: String) -> Boolean = { false },
) {
    // Индекс карточек читается и переписывается целиком: две карточки,
    // загруженные одновременно, не должны затереть друг друга в нём.
    private val indexLock = Mutex()

    fun page(offset: Int): ArtistPage? =
        store.getJson<StoredPage>(PAGE_KEY + offset)?.toPage()

    fun putPage(offset: Int, page: ArtistPage) {
        if (offset >= CACHED_PAGES * ArtistRepository.PAGE_SIZE) return
        store.putJson(PAGE_KEY + offset, page.toStored())
    }

    fun artist(id: String): Artist? {
        if (!id.matches(STORE_KEY)) return null
        return store.getJson<StoredArtist>(ARTIST_KEY + id)?.toArtist()
    }

    // Самая давно открытая карточка уходит первой (LRU по индексу ключей).
    suspend fun putArtist(artist: Artist) {
        if (!artist.id.matches(STORE_KEY)) return
        store.putJson(ARTIST_KEY + artist.id, artist.toStored())
        indexLock.withLock {
            val index = store.getJson<List<String>>(ARTIST_INDEX_KEY).orEmpty()
                .filter { it != artist.id } + artist.id
            val evictable = index.filterNot(isPinned)
            val evicted = evictable.take((evictable.size - CACHED_ARTISTS).coerceAtLeast(0)).toSet()
            evicted.forEach { store.remove(ARTIST_KEY + it) }
            store.putJson(ARTIST_INDEX_KEY, index.filterNot { it in evicted })
        }
    }
}
