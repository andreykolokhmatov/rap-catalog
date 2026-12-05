package ru.omgtu.kolokhmatov.rapcatalog.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.omgtu.kolokhmatov.rapcatalog.domain.Artist
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistPage
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistRepository
import ru.omgtu.kolokhmatov.rapcatalog.domain.LoadException
import ru.omgtu.kolokhmatov.rapcatalog.domain.LoadedArtist

// Источник данных из сети: то, что раньше было репозиторием целиком.
internal interface ArtistSource {
    suspend fun artists(query: String, offset: Int): ArtistPage

    suspend fun artist(id: String): Artist?
}

// Сначала сеть. Ответ сохраняется, и в следующий раз без сети показывается
// он — с пометкой offline. Сохранённого нет — наверх уходит та же ошибка,
// что и в В2. «Нет такой записи» сохранённым не подменяется: это ответ, а не сбой.
internal class CachingArtistRepository(
    private val network: ArtistSource,
    private val cache: ArtistCache,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ArtistRepository {

    override suspend fun artists(query: String, offset: Int): ArtistPage = withContext(dispatcher) {
        // Сохраняется только общий каталог: поиск — по живому серверу.
        val catalog = query.isBlank()
        try {
            network.artists(query, offset).also { if (catalog) cache.putPage(offset, it) }
        } catch (e: LoadException) {
            if (!catalog || e is LoadException.NotFound) throw e
            cache.page(offset)?.copy(offline = true) ?: throw e
        }
    }

    override suspend fun artist(id: String): LoadedArtist? = withContext(dispatcher) {
        try {
            network.artist(id)?.let { artist ->
                cache.putArtist(artist)
                LoadedArtist(artist)
            }
        } catch (e: LoadException) {
            if (e is LoadException.NotFound) throw e
            cache.artist(id)?.let { LoadedArtist(it, offline = true) } ?: throw e
        }
    }
}
