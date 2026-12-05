package ru.omgtu.kolokhmatov.rapcatalog.ui.list

import androidx.compose.runtime.Immutable
import ru.omgtu.kolokhmatov.rapcatalog.domain.Artist
import ru.omgtu.kolokhmatov.rapcatalog.ui.ErrorReason

// Строка поиска меняется сразу при вводе, содержимое — когда придёт ответ.
// Избранное ищется по той же строке, но у себя, без сети.
@Immutable
data class ArtistListState(
    val query: String = "",
    val tab: ListTab = ListTab.CATALOG,
    val content: ArtistListContent = ArtistListContent.Loading,
    // Избранное, отфильтрованное строкой поиска.
    val favorites: List<Artist> = emptyList(),
    // Всё избранное: для счётчика на вкладке и отметок на карточках каталога.
    val favoriteIds: Set<String> = emptySet(),
)

@Immutable
enum class ListTab { CATALOG, FAVORITES }

@Immutable
sealed interface ArtistListContent {
    data object Loading : ArtistListContent

    data object NotFound : ArtistListContent

    data class Error(val reason: ErrorReason) : ArtistListContent

    data class Loaded(
        // Запрос, к которому относится список: догрузка берёт его отсюда.
        val query: String,
        val artists: List<Artist>,
        // Сколько записей по запросу на сервере.
        val total: Int,
        // С какой позиции просить следующую страницу. Не равен artists.size:
        // повторы между страницами отбрасываются.
        val nextOffset: Int,
        val nextPage: NextPageStatus = NextPageStatus.Idle,
        // Хоть одна страница взята из сохранённого: сети не было.
        val offline: Boolean = false,
    ) : ArtistListContent {
        val hasMore: Boolean get() = nextOffset < total
    }
}

// Догрузка следующей страницы под уже показанным списком.
@Immutable
sealed interface NextPageStatus {
    data object Idle : NextPageStatus

    data object Loading : NextPageStatus

    data class Error(val reason: ErrorReason) : NextPageStatus
}
