package ru.omgtu.kolokhmatov.rapcatalog.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.omgtu.kolokhmatov.rapcatalog.domain.Alias
import ru.omgtu.kolokhmatov.rapcatalog.domain.Artist
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistType
import ru.omgtu.kolokhmatov.rapcatalog.resources.Res
import ru.omgtu.kolokhmatov.rapcatalog.resources.action_add_favorite
import ru.omgtu.kolokhmatov.rapcatalog.resources.action_remove_favorite
import ru.omgtu.kolokhmatov.rapcatalog.resources.alias_primary
import ru.omgtu.kolokhmatov.rapcatalog.resources.detail_not_found
import ru.omgtu.kolokhmatov.rapcatalog.resources.ic_chevron_right
import ru.omgtu.kolokhmatov.rapcatalog.resources.ic_favorite
import ru.omgtu.kolokhmatov.rapcatalog.resources.ic_favorite_border
import ru.omgtu.kolokhmatov.rapcatalog.resources.label_born
import ru.omgtu.kolokhmatov.rapcatalog.resources.label_country
import ru.omgtu.kolokhmatov.rapcatalog.resources.label_group_range
import ru.omgtu.kolokhmatov.rapcatalog.resources.label_group_since
import ru.omgtu.kolokhmatov.rapcatalog.resources.label_lifespan
import ru.omgtu.kolokhmatov.rapcatalog.resources.label_origin
import ru.omgtu.kolokhmatov.rapcatalog.resources.label_origin_short
import ru.omgtu.kolokhmatov.rapcatalog.resources.offline_detail
import ru.omgtu.kolokhmatov.rapcatalog.resources.section_about
import ru.omgtu.kolokhmatov.rapcatalog.resources.section_aliases
import ru.omgtu.kolokhmatov.rapcatalog.resources.section_related
import ru.omgtu.kolokhmatov.rapcatalog.resources.section_releases
import ru.omgtu.kolokhmatov.rapcatalog.resources.section_tags
import ru.omgtu.kolokhmatov.rapcatalog.ui.AppLanguage
import ru.omgtu.kolokhmatov.rapcatalog.ui.LocalAppLanguage
import ru.omgtu.kolokhmatov.rapcatalog.ui.artistTypeLabel
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.ArtistAvatar
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.CardSurface
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.ErrorMessage
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.LoadingIndicator
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.OfflineBanner
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.GenreChip
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.Section
import ru.omgtu.kolokhmatov.rapcatalog.ui.components.TagBar
import ru.omgtu.kolokhmatov.rapcatalog.ui.genreColor
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val MAX_CONTENT_WIDTH = 1040.dp

@Composable
fun ArtistDetailScreen(
    state: ArtistDetailState,
    onIntent: (ArtistDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        ArtistDetailState.Loading -> LoadingIndicator(modifier = modifier.fillMaxSize())
        ArtistDetailState.NotFound -> NotFound(modifier = modifier)
        is ArtistDetailState.Error -> ErrorMessage(
            reason = state.reason,
            onRetry = { onIntent(ArtistDetailIntent.Retry) },
            modifier = modifier.fillMaxSize(),
        )
        is ArtistDetailState.Loaded -> ArtistDetail(
            state = state,
            onIntent = onIntent,
            modifier = modifier,
        )
    }
}

@Composable
private fun NotFound(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.detail_not_found),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ArtistDetail(
    state: ArtistDetailState.Loaded,
    onIntent: (ArtistDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val artist = state.artist
    val language = LocalAppLanguage.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Header(
            artist = artist,
            favorite = state.favorite,
            onFavoriteClick = { onIntent(ArtistDetailIntent.FavoriteToggled) },
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = MAX_CONTENT_WIDTH)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            if (state.offline) {
                OfflineBanner(
                    message = Res.string.offline_detail,
                    onRetry = { onIntent(ArtistDetailIntent.Retry) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Facts(artist)

            val biography = when {
                language == AppLanguage.RU &&
                    artist.biographyRu.isNotEmpty() -> artist.biographyRu
                else -> artist.biography
            }
            if (biography.isNotEmpty()) {
                Section(Res.string.section_about) {
                    Text(
                        text = biography,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,

                        modifier = Modifier.widthIn(max = 680.dp),
                    )
                }
            }

            if (artist.aliases.isNotEmpty()) {
                Section(Res.string.section_aliases) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        artist.aliases.forEach { alias ->
                            AliasPill(
                                text = if (alias.isPrimaryFor(language)) {
                                    "${alias.name} · ${stringResource(Res.string.alias_primary)}"
                                } else {
                                    alias.name
                                },
                            )
                        }
                    }
                }
            }

            if (artist.releaseGroups.isNotEmpty()) {
                Section(Res.string.section_releases) {
                    Column {
                        artist.releaseGroups
                            .sortedBy { it.firstReleaseDate }
                            .forEachIndexed { index, release ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Text(
                                        text = release.releaseYear,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(40.dp),
                                    )
                                    Text(
                                        text = release.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                    }
                }
            }

            if (artist.tags.isNotEmpty()) {
                val maxCount = artist.tags.maxOf { it.count }
                Section(Res.string.section_tags) {
                    Column { artist.tags.forEach { TagBar(tag = it, maxCount = maxCount) } }
                }
            }

            if (artist.related.isNotEmpty()) {
                Section(Res.string.section_related) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        artist.related.forEach { related ->
                            RelatedRow(
                                artist = related,
                                onClick = {
                                    onIntent(ArtistDetailIntent.RelatedArtistClicked(related.id))
                                },
                            )
                        }
                    }
                }
            }
        }

        Box(Modifier.height(8.dp))
    }
}

@Composable
private fun Header(artist: Artist, favorite: Boolean, onFavoriteClick: () -> Unit) {
    val accent = artist.genres.firstOrNull()
        ?.let(::genreColor)
        ?: MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.35f), Color.Transparent),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ArtistAvatar(artist = artist, size = 120.dp)
            Text(
                text = artist.name,
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = artist.disambiguation.ifEmpty {
                    stringResource(artistTypeLabel(artist.type))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                artist.genres.forEach { GenreChip(it) }
            }
            FavoriteButton(favorite = favorite, onClick = onFavoriteClick)
        }
    }
}

@Composable
private fun FavoriteButton(favorite: Boolean, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick) {
        Icon(
            painterResource(if (favorite) Res.drawable.ic_favorite else Res.drawable.ic_favorite_border),
            contentDescription = null,
            tint = if (favorite) MaterialTheme.colorScheme.error else LocalContentColor.current,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(
                if (favorite) Res.string.action_remove_favorite else Res.string.action_add_favorite,
            ),
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun Facts(artist: Artist) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (artist.country.isNotEmpty()) {
            Fact(stringResource(Res.string.label_country, artist.country))
        }
        when {
            artist.beginArea.isEmpty() -> Unit
            artist.area.isEmpty() || artist.area == artist.beginArea ->
                Fact(stringResource(Res.string.label_origin_short, artist.beginArea))
            else -> Fact(stringResource(Res.string.label_origin, artist.beginArea, artist.area))
        }

        if (artist.lifeSpanBegin.isNotEmpty()) {
            val isGroup = artist.type == ArtistType.GROUP
            Fact(
                when {
                    isGroup && artist.ended -> stringResource(
                        Res.string.label_group_range,
                        artist.lifeSpanBegin,
                        artist.lifeSpanEnd,
                    )
                    isGroup -> stringResource(Res.string.label_group_since, artist.lifeSpanBegin)
                    artist.ended -> stringResource(
                        Res.string.label_lifespan,
                        artist.lifeSpanBegin,
                        artist.lifeSpanEnd,
                    )
                    else -> stringResource(Res.string.label_born, artist.lifeSpanBegin)
                },
            )
        }
    }
}

@Composable
private fun AliasPill(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun Fact(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun RelatedRow(artist: Artist, onClick: () -> Unit) {
    CardSurface(onClick = onClick) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtistAvatar(artist = artist, size = 40.dp)
            Text(
                text = artist.name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painterResource(Res.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Отметка «основной» — только у основного псевдонима для языка интерфейса.
// en_US и en — один язык: сравниваются коды до подчёркивания.
private fun Alias.isPrimaryFor(language: AppLanguage): Boolean =
    primary && locale.substringBefore('_').substringBefore('-').lowercase() == language.code
