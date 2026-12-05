package ru.omgtu.kolokhmatov.rapcatalog.data

import kotlinx.coroutines.test.runTest
import ru.omgtu.kolokhmatov.rapcatalog.Screen
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.InMemoryKeyValueStore
import ru.omgtu.kolokhmatov.rapcatalog.domain.Alias
import ru.omgtu.kolokhmatov.rapcatalog.domain.Artist
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistPage
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistType
import ru.omgtu.kolokhmatov.rapcatalog.domain.Genre
import ru.omgtu.kolokhmatov.rapcatalog.domain.LoadException
import ru.omgtu.kolokhmatov.rapcatalog.domain.ReleaseGroup
import ru.omgtu.kolokhmatov.rapcatalog.domain.Tag
import ru.omgtu.kolokhmatov.rapcatalog.ui.navigation.Navigator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val NAS = "cfbc0924-0035-4d6c-8197-f024653af823"
private const val MOS_DEF = "a8e5e2a7-8a4e-4b67-8b5f-4b1a7c2d9f10"

class StorageTest {
    private fun artist(id: String, name: String = id) = Artist(
        id = id, name = name, sortName = name, disambiguation = "", type = ArtistType.PERSON,
        country = "US", area = "", beginArea = "", lifeSpanBegin = "1973", lifeSpanEnd = "",
        ended = false, genres = listOf(Genre.EAST_COAST), tags = listOf(Tag("hip hop", 10)),
        aliases = listOf(Alias("Nasty Nas", primary = false, locale = "")),
        releaseGroups = listOf(ReleaseGroup("rg", "Illmatic", "1994-04-19", "Album")),
        related = emptyList(), biography = "en", biographyRu = "ru", photoUrl = "",
    )

    // Сеть, которая отвечает по сценарию.
    private class FakeSource(
        var onArtists: (String, Int) -> ArtistPage = { _, _ -> throw LoadException.Connection() },
        var onArtist: (String) -> Artist? = { throw LoadException.Connection() },
    ) : ArtistSource {
        override suspend fun artists(query: String, offset: Int) = onArtists(query, offset)
        override suspend fun artist(id: String) = onArtist(id)
    }

    @Test
    fun brokenValuesCountAsMissing() = runTest {
        val store = InMemoryKeyValueStore(
            mapOf(
                "theme" to "purple",
                "open-artists" to "[\"$NAS\", \"../../etc/passwd\"",
                "favorites" to "{\"id\": 1}",
                "page.0" to "{\"artists\": [{\"name\": \"без id\"}], \"total\": 1}",
                "artist.$NAS" to "<html>",
            ),
        )
        val settings = AppSettings(store)
        assertNull(settings.darkTheme)
        assertEquals(emptyList(), settings.openArtists)
        assertEquals(emptyList(), StoredFavorites(store).favorites.value)

        val cache = ArtistCache(store)
        assertNull(cache.page(0))
        assertNull(cache.artist(NAS))
    }

    @Test
    fun foreignIdsAreDroppedFromSavedStack() {
        val settings = AppSettings(InMemoryKeyValueStore())
        settings.openArtists = listOf(NAS, "../../etc/passwd", MOS_DEF)

        val navigator = Navigator(settings.openArtists, onChange = { settings.openArtists = it })
        val stack = navigator.navStack.value
        assertEquals(Screen.List, stack.first())
        assertEquals(listOf(NAS, MOS_DEF), stack.filterIsInstance<Screen.Detail>().map { it.id })

        navigator.back()
        assertEquals(listOf(NAS), settings.openArtists)
    }

    @Test
    fun cacheKeepsEverythingTheScreenShows() = runTest {
        val store = InMemoryKeyValueStore()
        val cache = ArtistCache(store)
        val nas = artist(NAS, "Nas").copy(related = listOf(artist(MOS_DEF, "Mos Def")))

        cache.putArtist(nas)
        cache.putPage(0, ArtistPage(listOf(nas), total = 4528))

        assertEquals(nas, ArtistCache(store).artist(NAS))
        assertEquals(ArtistPage(listOf(nas), total = 4528), ArtistCache(store).page(0))
    }

    @Test
    fun offlineFallsBackToSavedAndSaysSo() = runTest {
        val cache = ArtistCache(InMemoryKeyValueStore())
        val source = FakeSource(
            onArtists = { _, _ -> ArtistPage(listOf(artist(NAS)), total = 1) },
            onArtist = { artist(it) },
        )
        val repository = CachingArtistRepository(source, cache)
        repository.artists("", 0)
        repository.artist(NAS)

        source.onArtists = { _, _ -> throw LoadException.Connection() }
        source.onArtist = { throw LoadException.Server(503) }

        val page = repository.artists("", 0)
        assertTrue(page.offline)
        assertEquals(listOf(NAS), page.artists.map { it.id })
        val detail = assertNotNull(repository.artist(NAS))
        assertTrue(detail.offline)
    }

    @Test
    fun withoutSavedDataTheErrorGoesUp() = runTest {
        val repository = CachingArtistRepository(FakeSource(), ArtistCache(InMemoryKeyValueStore()))
        assertFailsWith<LoadException.Connection> { repository.artists("", 0) }
        assertFailsWith<LoadException.Connection> { repository.artist(NAS) }
    }

    @Test
    fun searchIsNotSavedAndNotFoundIsNotReplaced() = runTest {
        val cache = ArtistCache(InMemoryKeyValueStore())
        val source = FakeSource(onArtists = { _, _ -> ArtistPage(listOf(artist(NAS)), total = 1) })
        val repository = CachingArtistRepository(source, cache)
        repository.artists("nas", 0)
        assertNull(cache.page(0))

        cache.putArtist(artist(NAS))
        source.onArtist = { throw LoadException.NotFound() }
        assertIs<LoadException.NotFound>(runCatching { repository.artist(NAS) }.exceptionOrNull())
    }

    @Test
    fun oldCardsAreEvictedButFavoritesStay() = runTest {
        val store = InMemoryKeyValueStore()
        val cache = ArtistCache(store, isPinned = { it == "pinned" })
        cache.putArtist(artist("pinned"))
        repeat(CACHED_ARTISTS + 1) { cache.putArtist(artist("a$it")) }

        assertNotNull(cache.artist("pinned"))
        assertNull(cache.artist("a0"))
        assertNotNull(cache.artist("a1"))
        assertNotNull(cache.artist("a$CACHED_ARTISTS"))
    }

    @Test
    fun favoritesSurviveRestart() {
        val store = InMemoryKeyValueStore()
        val favorites = StoredFavorites(store)
        favorites.toggle(artist(NAS, "Nas"))
        favorites.toggle(artist(MOS_DEF, "Mos Def"))
        favorites.toggle(artist(NAS, "Nas"))

        val restored = StoredFavorites(store).favorites.value
        assertEquals(listOf(MOS_DEF), restored.map { it.id })
        // В избранном — краткая запись: дискография и справка — в кэше каталога.
        assertTrue(restored.single().releaseGroups.isEmpty())
        assertFalse(restored.single().genres.isEmpty())
    }
}
