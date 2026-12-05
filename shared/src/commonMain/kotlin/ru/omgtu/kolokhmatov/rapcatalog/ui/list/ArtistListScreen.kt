package ru.omgtu.kolokhmatov.rapcatalog.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.omgtu.kolokhmatov.rapcatalog.domain.Artist
import ru.omgtu.kolokhmatov.rapcatalog.resources.Res
import ru.omgtu.kolokhmatov.rapcatalog.resources.action_clear_search
import ru.omgtu.kolokhmatov.rapcatalog.resources.favorites_empty
import ru.omgtu.kolokhmatov.rapcatalog.resources.favorites_not_found
import ru.omgtu.kolokhmatov.rapcatalog.resources.ic_close
import ru.omgtu.kolokhmatov.rapcatalog.resources.ic_favorite
import ru.omgtu.kolokhmatov.rapcatalog.resources.ic_search
import ru.omgtu.kolokhmatov.rapcatalog.resources.in_favorites
import ru.omgtu.kolokhmatov.rapcatalog.resources.list_count
import ru.omgtu.kolokhmatov.rapcatalog.resources.list_empty
import ru.omgtu.kolokhmatov.rapcatalog.resources.list_found
import ru.omgtu.kolokhmatov.rapcatalog.resources.offline_list
import ru.omgtu.kolokhmatov.rapcatalog.resources.search_hint
import ru.omgtu.kolokhmatov.rapcatalog.resources.tab_catalog
import ru.omgtu.kolokhmatov.rapcatalog.resources.tab_favorites
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.ArtistTile
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.CardSurface
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.ErrorMessage
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.GenreChip
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.LoadingIndicator
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.OfflineBanner
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// Уже 600dp — телефон: три колонки, как в В1. Шире — сколько влезет по 170dp.
private val COMPACT_WIDTH = 600.dp
private val MIN_CARD_WIDTH = 170.dp
private const val COMPACT_COLUMNS = 3

// Следующая страница просится, когда до конца списка осталось столько карточек.
private const val PREFETCH_DISTANCE = 6

private const val TYPE_HEADER = "header"
private const val TYPE_ARTIST = "artist"
private const val TYPE_FOOTER = "footer"

private val MAX_CONTENT_WIDTH = 1040.dp

// selectedId — карточка, открытая во второй панели; в одну панель null.
@Composable
fun ArtistListScreen(
    state: ArtistListState,
    onIntent: (ArtistListIntent) -> Unit,
    modifier: Modifier = Modifier,
    selectedId: String? = null,
) {
    // Прокрутка у каждой вкладки своя и переживает переключение между ними.
    val catalogGrid = rememberLazyGridState()
    val favoritesGrid = rememberLazyGridState()
    val onCardClick = { id: String -> onIntent(ArtistListIntent.CardClicked(id)) }

    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH)) {
            SearchField(
                query = state.query,
                onQueryChange = { onIntent(ArtistListIntent.QueryChanged(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp),
            )
            Tabs(
                selected = state.tab,
                favoritesCount = state.favoriteIds.size,
                onSelect = { onIntent(ArtistListIntent.TabSelected(it)) },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
            )
            when (state.tab) {
                ListTab.CATALOG -> Catalog(
                    state = state,
                    gridState = catalogGrid,
                    selectedId = selectedId,
                    onIntent = onIntent,
                    onCardClick = onCardClick,
                )
                ListTab.FAVORITES -> Favorites(
                    state = state,
                    gridState = favoritesGrid,
                    selectedId = selectedId,
                    onCardClick = onCardClick,
                )
            }
        }
    }
}

@Composable
private fun Tabs(
    selected: ListTab,
    favoritesCount: Int,
    onSelect: (ListTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selected == ListTab.CATALOG,
            onClick = { onSelect(ListTab.CATALOG) },
            label = { Text(stringResource(Res.string.tab_catalog)) },
        )
        FilterChip(
            selected = selected == ListTab.FAVORITES,
            onClick = { onSelect(ListTab.FAVORITES) },
            label = { Text(stringResource(Res.string.tab_favorites, favoritesCount)) },
            leadingIcon = {
                Icon(
                    painterResource(Res.drawable.ic_favorite),
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            },
        )
    }
}

@Composable
private fun Catalog(
    state: ArtistListState,
    gridState: LazyGridState,
    selectedId: String?,
    onIntent: (ArtistListIntent) -> Unit,
    onCardClick: (String) -> Unit,
) {
    when (val content = state.content) {
        ArtistListContent.Loading -> LoadingIndicator(modifier = Modifier.fillMaxSize())
        ArtistListContent.NotFound -> Message(Res.string.list_empty, modifier = Modifier.fillMaxSize())
        is ArtistListContent.Error -> ErrorMessage(
            reason = content.reason,
            onRetry = { onIntent(ArtistListIntent.Retry) },
            modifier = Modifier.fillMaxSize(),
        )
        is ArtistListContent.Loaded -> {
            EndReachedEffect(gridState, onEndReached = { onIntent(ArtistListIntent.EndReached) })
            val counter = if (state.query.isNotBlank()) Res.string.list_found else Res.string.list_count
            ArtistGrid(
                artists = content.artists,
                header = stringResource(counter, content.total),
                gridState = gridState,
                favoriteIds = state.favoriteIds,
                selectedId = selectedId,
                onCardClick = onCardClick,
                banner = if (content.offline) {
                    {
                        OfflineBanner(
                            message = Res.string.offline_list,
                            onRetry = { onIntent(ArtistListIntent.Retry) },
                        )
                    }
                } else {
                    null
                },
                footer = if (content.nextPage != NextPageStatus.Idle) {
                    {
                        NextPageFooter(
                            status = content.nextPage,
                            onRetry = { onIntent(ArtistListIntent.RetryNextPage) },
                        )
                    }
                } else {
                    null
                },
            )
        }
    }
}

// Избранное хранится у себя: ни загрузки, ни ошибок сети здесь не бывает.
@Composable
private fun Favorites(
    state: ArtistListState,
    gridState: LazyGridState,
    selectedId: String?,
    onCardClick: (String) -> Unit,
) {
    when {
        state.favoriteIds.isEmpty() ->
            Message(Res.string.favorites_empty, modifier = Modifier.fillMaxSize())
        state.favorites.isEmpty() ->
            Message(Res.string.favorites_not_found, modifier = Modifier.fillMaxSize())
        else -> ArtistGrid(
            artists = state.favorites,
            header = stringResource(Res.string.list_found, state.favorites.size),
            gridState = gridState,
            favoriteIds = state.favoriteIds,
            selectedId = selectedId,
            onCardClick = onCardClick,
        )
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        placeholder = { Text(stringResource(Res.string.search_hint)) },
        leadingIcon = { Icon(painterResource(Res.drawable.ic_search), contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painterResource(Res.drawable.ic_close),
                        contentDescription = stringResource(Res.string.action_clear_search),
                    )
                }
            }
        },
    )
}

@Composable
private fun Message(text: StringResource, modifier: Modifier = Modifier) {
    Box(modifier = modifier.padding(32.dp), contentAlignment = Alignment.TopCenter) {
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
    }
}

// Сетка раскладывается по своей ширине, а не по платформе: узкое окно desktop
// получает три колонки, как телефон, а планшет в альбомной ориентации — шесть.
@Composable
private fun ArtistGrid(
    artists: List<Artist>,
    header: String,
    gridState: LazyGridState,
    favoriteIds: Set<String>,
    selectedId: String?,
    onCardClick: (String) -> Unit,
    banner: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    BoxWithConstraints {
        val columns = if (maxWidth < COMPACT_WIDTH) {
            GridCells.Fixed(COMPACT_COLUMNS)
        } else {
            GridCells.Adaptive(MIN_CARD_WIDTH)
        }
        LazyVerticalGrid(
            state = gridState,
            columns = columns,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (banner != null) {
                item(span = { GridItemSpan(maxLineSpan) }, contentType = TYPE_HEADER) { banner() }
            }
            item(span = { GridItemSpan(maxLineSpan) }, contentType = TYPE_HEADER) {
                Text(
                    text = header.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            items(items = artists, key = { it.id }, contentType = { TYPE_ARTIST }) { artist ->
                ArtistCard(
                    artist = artist,
                    favorite = artist.id in favoriteIds,
                    selected = artist.id == selectedId,
                    onClick = { onCardClick(artist.id) },
                )
            }

            if (footer != null) {
                item(span = { GridItemSpan(maxLineSpan) }, contentType = TYPE_FOOTER) { footer() }
            }
        }
    }
}

// Конец списка близко — просим следующую страницу. Число элементов в ключе:
// если после догрузки конец всё ещё виден, запрос уйдёт снова. Повтор во
// время загрузки и после ошибки отсекает ViewModel.
@Composable
private fun EndReachedEffect(gridState: LazyGridState, onEndReached: () -> Unit) {
    val currentOnEndReached by rememberUpdatedState(onEndReached)
    LaunchedEffect(gridState) {
        snapshotFlow {
            val layout = gridState.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            val nearEnd = last >= layout.totalItemsCount - 1 - PREFETCH_DISTANCE
            layout.totalItemsCount to nearEnd
        }
            .distinctUntilChanged()
            .filter { (count, nearEnd) -> count > 0 && nearEnd }
            .collect { currentOnEndReached() }
    }
}

@Composable
private fun NextPageFooter(status: NextPageStatus, onRetry: () -> Unit) {
    when (status) {
        NextPageStatus.Loading -> LoadingIndicator(modifier = Modifier.fillMaxWidth(), size = 28.dp)
        is NextPageStatus.Error -> ErrorMessage(
            reason = status.reason,
            onRetry = onRetry,
            modifier = Modifier.fillMaxWidth(),
            compact = true,
        )
        NextPageStatus.Idle -> Unit
    }
}

@Composable
private fun ArtistCard(
    artist: Artist,
    favorite: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    CardSurface(onClick = onClick, selected = selected) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box {
                ArtistTile(artist)
                if (favorite) FavoriteBadge(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                artist.genres.firstOrNull()?.let { GenreChip(it) }
            }
        }
    }
}

@Composable
private fun FavoriteBadge(modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.in_favorites)
    Surface(
        modifier = modifier.semantics { contentDescription = label },
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.55f),
        contentColor = Color.White,
    ) {
        Icon(
            painterResource(Res.drawable.ic_favorite),
            contentDescription = null,
            modifier = Modifier.padding(5.dp).size(14.dp),
        )
    }
}
