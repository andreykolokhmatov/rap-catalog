package ru.omgtu.kolokhmatov.rapcatalog.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.KeyValueStore
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.StoredArtist
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.getJson
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.putJson
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.toArtist
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.toStored
import ru.omgtu.kolokhmatov.rapcatalog.domain.Artist
import ru.omgtu.kolokhmatov.rapcatalog.domain.FavoritesRepository

private const val FAVORITES_KEY = "favorites"

// Избранное — один ключ, список кратких записей в JSON. Читается один раз
// при создании, дальше живёт в StateFlow и пишется целиком при каждом изменении:
// записей десятки, а не тысячи. Полные карточки избранных лежат в кэше каталога
// и оттуда не вытесняются.
internal class StoredFavorites(private val store: KeyValueStore) : FavoritesRepository {
    private val _favorites = MutableStateFlow(
        store.getJson<List<StoredArtist>>(FAVORITES_KEY).orEmpty().map { it.toArtist() },
    )
    override val favorites: StateFlow<List<Artist>> = _favorites.asStateFlow()

    fun contains(id: String): Boolean = _favorites.value.any { it.id == id }

    override fun toggle(artist: Artist) {
        val updated = _favorites.updateAndGet { current ->
            if (current.any { it.id == artist.id }) {
                current.filterNot { it.id == artist.id }
            } else {
                listOf(artist.brief()) + current
            }
        }
        store.putJson(FAVORITES_KEY, updated.map { it.toStored() })
    }
}

// Для карточки в списке хватает имени, типа, жанров и фото.
private fun Artist.brief(): Artist = copy(
    tags = emptyList(),
    aliases = emptyList(),
    releaseGroups = emptyList(),
    related = emptyList(),
    biography = "",
    biographyRu = "",
)
