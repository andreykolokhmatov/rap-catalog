package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import kotlinx.serialization.Serializable
import ru.omgtu.kolokhmatov.rapcatalog.domain.Alias
import ru.omgtu.kolokhmatov.rapcatalog.domain.Artist
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistPage
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistType
import ru.omgtu.kolokhmatov.rapcatalog.domain.Genre
import ru.omgtu.kolokhmatov.rapcatalog.domain.ReleaseGroup
import ru.omgtu.kolokhmatov.rapcatalog.domain.Tag

// Формат хранения отдельно от модели экрана, как и DTO сети: доменная модель
// меняется свободно, а то, что уже лежит на диске, разбирается по этим классам.
// Не разобралось — запись считается отсутствующей, миграций формата нет.

@Serializable
internal data class StoredArtist(
    val id: String,
    val name: String,
    val sortName: String = "",
    val disambiguation: String = "",
    val type: ArtistType = ArtistType.OTHER,
    val country: String = "",
    val area: String = "",
    val beginArea: String = "",
    val lifeSpanBegin: String = "",
    val lifeSpanEnd: String = "",
    val ended: Boolean = false,
    val genres: List<Genre> = emptyList(),
    val tags: List<StoredTag> = emptyList(),
    val aliases: List<StoredAlias> = emptyList(),
    val releaseGroups: List<StoredReleaseGroup> = emptyList(),
    val related: List<StoredArtist> = emptyList(),
    val biography: String = "",
    val biographyRu: String = "",
    val photoUrl: String = "",
)

@Serializable
internal data class StoredTag(val name: String, val count: Int)

@Serializable
internal data class StoredAlias(val name: String, val primary: Boolean, val locale: String)

@Serializable
internal data class StoredReleaseGroup(
    val id: String,
    val title: String,
    val firstReleaseDate: String,
    val primaryType: String,
)

@Serializable
internal data class StoredPage(val artists: List<StoredArtist>, val total: Int)

internal fun Artist.toStored(): StoredArtist = StoredArtist(
    id = id,
    name = name,
    sortName = sortName,
    disambiguation = disambiguation,
    type = type,
    country = country,
    area = area,
    beginArea = beginArea,
    lifeSpanBegin = lifeSpanBegin,
    lifeSpanEnd = lifeSpanEnd,
    ended = ended,
    genres = genres,
    tags = tags.map { StoredTag(it.name, it.count) },
    aliases = aliases.map { StoredAlias(it.name, it.primary, it.locale) },
    releaseGroups = releaseGroups.map {
        StoredReleaseGroup(it.id, it.title, it.firstReleaseDate, it.primaryType)
    },
    related = related.map { it.toStored() },
    biography = biography,
    biographyRu = biographyRu,
    photoUrl = photoUrl,
)

internal fun StoredArtist.toArtist(): Artist = Artist(
    id = id,
    name = name,
    sortName = sortName.ifEmpty { name },
    disambiguation = disambiguation,
    type = type,
    country = country,
    area = area,
    beginArea = beginArea,
    lifeSpanBegin = lifeSpanBegin,
    lifeSpanEnd = lifeSpanEnd,
    ended = ended,
    genres = genres,
    tags = tags.map { Tag(it.name, it.count) },
    aliases = aliases.map { Alias(it.name, it.primary, it.locale) },
    releaseGroups = releaseGroups.map {
        ReleaseGroup(it.id, it.title, it.firstReleaseDate, it.primaryType)
    },
    related = related.map { it.toArtist() },
    biography = biography,
    biographyRu = biographyRu,
    photoUrl = photoUrl,
)

internal fun ArtistPage.toStored(): StoredPage =
    StoredPage(artists = artists.map { it.toStored() }, total = total)

internal fun StoredPage.toPage(): ArtistPage =
    ArtistPage(artists = artists.map { it.toArtist() }, total = total)
