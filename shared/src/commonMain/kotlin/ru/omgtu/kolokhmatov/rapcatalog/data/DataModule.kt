package ru.omgtu.kolokhmatov.rapcatalog.data

import io.ktor.client.HttpClient
import ru.omgtu.kolokhmatov.rapcatalog.data.network.MusicBrainzApi
import ru.omgtu.kolokhmatov.rapcatalog.data.network.WikiApi
import ru.omgtu.kolokhmatov.rapcatalog.data.network.createHttpClient
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.KeyValueStore
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistRepository
import ru.omgtu.kolokhmatov.rapcatalog.domain.FavoritesRepository

// Сборка data-слоя: один HttpClient на приложение, наружу — интерфейсы.
// Хранилища два: настройки с избранным и кэш каталога. Кэш большой,
// и читать его на старте вместе с темой и языком незачем.
class DataModule(
    settingsStore: KeyValueStore,
    cacheStore: KeyValueStore,
) {
    val httpClient: HttpClient = createHttpClient()

    val settings = AppSettings(settingsStore)

    private val storedFavorites = StoredFavorites(settingsStore)
    val favorites: FavoritesRepository = storedFavorites

    val artistRepository: ArtistRepository = CachingArtistRepository(
        network = NetworkArtistRepository(
            musicBrainz = MusicBrainzApi(httpClient),
            wiki = WikiApi(httpClient),
        ),
        cache = ArtistCache(cacheStore, isPinned = storedFavorites::contains),
    )
}
