package ru.omgtu.kolokhmatov.rapcatalog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.omgtu.kolokhmatov.rapcatalog.data.AppSettings
import ru.omgtu.kolokhmatov.rapcatalog.data.StoredFavorites
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.InMemoryKeyValueStore
import ru.omgtu.kolokhmatov.rapcatalog.domain.Artist
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistPage
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistRepository
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistType
import ru.omgtu.kolokhmatov.rapcatalog.domain.LoadException
import ru.omgtu.kolokhmatov.rapcatalog.domain.LoadedArtist
import ru.omgtu.kolokhmatov.rapcatalog.Screen
import ru.omgtu.kolokhmatov.rapcatalog.ui.detail.ArtistDetailIntent
import ru.omgtu.kolokhmatov.rapcatalog.ui.detail.ArtistDetailState
import ru.omgtu.kolokhmatov.rapcatalog.ui.detail.ArtistDetailViewModel
import ru.omgtu.kolokhmatov.rapcatalog.ui.list.ArtistListContent
import ru.omgtu.kolokhmatov.rapcatalog.ui.list.ArtistListIntent
import ru.omgtu.kolokhmatov.rapcatalog.ui.list.ArtistListViewModel
import ru.omgtu.kolokhmatov.rapcatalog.ui.list.ListTab
import ru.omgtu.kolokhmatov.rapcatalog.ui.list.NextPageStatus
import ru.omgtu.kolokhmatov.rapcatalog.ui.navigation.Navigator
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {

    private fun artist(id: String) = Artist(
        id = id, name = id, sortName = id, disambiguation = "", type = ArtistType.PERSON,
        country = "", area = "", beginArea = "", lifeSpanBegin = "", lifeSpanEnd = "",
        ended = false, genres = emptyList(), tags = emptyList(), aliases = emptyList(),
        releaseGroups = emptyList(), related = emptyList(), biography = "", biographyRu = "",
        photoUrl = "",
    )

    // Репозиторий, который отвечает по сценарию и запоминает отменённые запросы.
    private class FakeRepository(
        val onArtists: suspend (query: String, offset: Int) -> ArtistPage,
        val onArtist: suspend (id: String) -> Artist? = { awaitCancellation() },
    ) : ArtistRepository {
        val cancelled = mutableListOf<String>()

        override suspend fun artists(query: String, offset: Int): ArtistPage = try {
            onArtists(query, offset)
        } catch (e: CancellationException) {
            cancelled += query
            throw e
        }

        override suspend fun artist(id: String): LoadedArtist? = try {
            onArtist(id)?.let(::LoadedArtist)
        } catch (e: CancellationException) {
            cancelled += id
            throw e
        }
    }

    private val store = InMemoryKeyValueStore()
    private val favorites = StoredFavorites(store)
    private val settings = AppSettings(store)

    private fun listViewModel(repository: ArtistRepository) =
        ArtistListViewModel(Navigator(), repository, favorites, settings, dispatcher = Dispatchers.Main)

    private fun test(body: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            body()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun newQueryCancelsPreviousRequestWithoutError() = test {
        val repository = FakeRepository(onArtists = { query, _ ->
            if (query.isEmpty()) awaitCancellation() else ArtistPage(listOf(artist("Nas")), total = 1)
        })
        val viewModel = listViewModel(repository)
        runCurrent()

        viewModel.onIntent(ArtistListIntent.QueryChanged("nas"))
        advanceUntilIdle()

        assertEquals(listOf(""), repository.cancelled)
        val content = assertIs<ArtistListContent.Loaded>(viewModel.state.value.content)
        assertEquals(listOf("Nas"), content.artists.map { it.id })
    }

    @Test
    fun loadExceptionBecomesErrorAndRetryReloads() = test {
        var fail = true
        val repository = FakeRepository(onArtists = { _, _ ->
            if (fail) throw LoadException.Server(503) else ArtistPage(listOf(artist("a")), total = 1)
        })
        val viewModel = listViewModel(repository)
        advanceUntilIdle()
        assertEquals(ArtistListContent.Error(ErrorReason.RATE_LIMIT), viewModel.state.value.content)

        fail = false
        viewModel.onIntent(ArtistListIntent.Retry)
        advanceUntilIdle()
        assertIs<ArtistListContent.Loaded>(viewModel.state.value.content)
    }

    @Test
    fun nextPageDropsDuplicatesAndKeepsErrorUnderList() = test {
        val repository = FakeRepository(onArtists = { _, offset ->
            when (offset) {
                0 -> ArtistPage(listOf(artist("a"), artist("b")), total = 6)
                2 -> ArtistPage(listOf(artist("b"), artist("c")), total = 6)
                else -> throw LoadException.Connection()
            }
        })
        val viewModel = listViewModel(repository)
        advanceUntilIdle()

        viewModel.onIntent(ArtistListIntent.EndReached)
        advanceUntilIdle()
        var content = assertIs<ArtistListContent.Loaded>(viewModel.state.value.content)
        assertEquals(listOf("a", "b", "c"), content.artists.map { it.id })
        assertEquals(4, content.nextOffset)

        // Сервер обещал больше, но следующая страница упала: список остаётся.
        viewModel.onIntent(ArtistListIntent.EndReached)
        advanceUntilIdle()
        content = assertIs<ArtistListContent.Loaded>(viewModel.state.value.content)
        assertEquals(listOf("a", "b", "c"), content.artists.map { it.id })
        assertEquals(NextPageStatus.Error(ErrorReason.CONNECTION), content.nextPage)
    }

    @Test
    fun closingDetailCancelsLoadingWithoutError() = test {
        val repository = FakeRepository(onArtists = { _, _ -> awaitCancellation() })
        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
                @Suppress("UNCHECKED_CAST")
                return ArtistDetailViewModel(Navigator(), repository, favorites, id = "eminem") as T
            }
        }
        val viewModel = ViewModelProvider.create(store, factory)[ArtistDetailViewModel::class]
        runCurrent()
        assertEquals(ArtistDetailState.Loading, viewModel.state.value)

        // Так «назад» снимает экран со стека: хранилище записи очищается.
        store.clear()
        advanceUntilIdle()

        assertEquals(listOf("eminem"), repository.cancelled)
        assertEquals(ArtistDetailState.Loading, viewModel.state.value)
    }

    @Test
    fun missingArtistIsNotFound() = test {
        val repository = FakeRepository(onArtists = { _, _ -> awaitCancellation() }, onArtist = { null })
        val viewModel = ArtistDetailViewModel(Navigator(), repository, favorites, id = "missing")
        advanceUntilIdle()
        assertTrue(viewModel.state.value is ArtistDetailState.NotFound)
    }

    @Test
    fun queryAndTabSurviveRestart() = test {
        val repository = FakeRepository(onArtists = { query, _ ->
            ArtistPage(listOf(artist(query.ifEmpty { "all" })), total = 1)
        })
        val first = listViewModel(repository)
        first.onIntent(ArtistListIntent.QueryChanged("nas"))
        first.onIntent(ArtistListIntent.TabSelected(ListTab.FAVORITES))
        advanceUntilIdle()

        // Новый ViewModel на том же хранилище — как после перезапуска.
        val second = listViewModel(repository)
        advanceUntilIdle()
        assertEquals("nas", second.state.value.query)
        assertEquals(ListTab.FAVORITES, second.state.value.tab)
        val content = assertIs<ArtistListContent.Loaded>(second.state.value.content)
        assertEquals(listOf("nas"), content.artists.map { it.id })
    }

    @Test
    fun favoriteFromDetailShowsUpInListAndIsFilteredLocally() = test {
        val repository = FakeRepository(
            onArtists = { _, _ -> ArtistPage(emptyList(), total = 0) },
            onArtist = { id -> artist(id) },
        )
        val list = listViewModel(repository)
        val nas = ArtistDetailViewModel(Navigator(), repository, favorites, id = "Nas")
        val mos = ArtistDetailViewModel(Navigator(), repository, favorites, id = "Mos Def")
        advanceUntilIdle()

        nas.onIntent(ArtistDetailIntent.FavoriteToggled)
        mos.onIntent(ArtistDetailIntent.FavoriteToggled)
        advanceUntilIdle()
        assertTrue(assertIs<ArtistDetailState.Loaded>(nas.state.value).favorite)
        assertEquals(listOf("Mos Def", "Nas"), list.state.value.favorites.map { it.id })

        // Поиск по избранному — у себя, по началу слова.
        list.onIntent(ArtistListIntent.QueryChanged("de"))
        advanceUntilIdle()
        assertEquals(listOf("Mos Def"), list.state.value.favorites.map { it.id })
        assertEquals(setOf("Nas", "Mos Def"), list.state.value.favoriteIds)

        nas.onIntent(ArtistDetailIntent.FavoriteToggled)
        advanceUntilIdle()
        assertFalse(assertIs<ArtistDetailState.Loaded>(nas.state.value).favorite)
    }

    @Test
    fun cardFromListReplacesOpenedCards() {
        val navigator = Navigator()
        navigator.openFromList("a")
        navigator.addToBackStack(Screen.Detail("related"))
        navigator.openFromList("b")
        assertEquals(listOf("b"), navigator.navStack.value.filterIsInstance<Screen.Detail>().map { it.id })
    }
}
