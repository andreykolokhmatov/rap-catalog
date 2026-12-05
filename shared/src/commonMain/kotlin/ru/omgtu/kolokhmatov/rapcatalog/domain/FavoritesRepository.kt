package ru.omgtu.kolokhmatov.rapcatalog.domain

import kotlinx.coroutines.flow.StateFlow

// Избранное переживает перезапуск и не зависит от сети: в нём лежат краткие
// записи артистов, которых хватает на карточку в списке.
interface FavoritesRepository {
    // Последний добавленный — первым.
    val favorites: StateFlow<List<Artist>>

    fun toggle(artist: Artist)
}
