package ru.omgtu.kolokhmatov.rapcatalog.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.omgtu.kolokhmatov.rapcatalog.Screen
import ru.omgtu.kolokhmatov.rapcatalog.domain.ArtistRepository
import ru.omgtu.kolokhmatov.rapcatalog.domain.FavoritesRepository
import ru.omgtu.kolokhmatov.rapcatalog.domain.LoadException
import ru.omgtu.kolokhmatov.rapcatalog.ui.navigation.Navigator
import ru.omgtu.kolokhmatov.rapcatalog.ui.toReason

class ArtistDetailViewModel(
    private val navigator: Navigator,
    private val repository: ArtistRepository,
    private val favorites: FavoritesRepository,
    private val id: String,
) : ViewModel() {
    private val loaded = MutableStateFlow<ArtistDetailState>(ArtistDetailState.Loading)

    // Отметка «в избранном» живёт отдельно от загрузки: её меняет и этот экран,
    // и другие записи стека с тем же артистом.
    val state: StateFlow<ArtistDetailState> =
        combine(loaded, favorites.favorites) { state, favorites ->
            if (state is ArtistDetailState.Loaded) {
                state.copy(favorite = favorites.any { it.id == id })
            } else {
                state
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, ArtistDetailState.Loading)

    private var loadJob: Job? = null

    init {
        load()
    }

    fun onIntent(intent: ArtistDetailIntent) {
        when (intent) {
            is ArtistDetailIntent.RelatedArtistClicked ->
                navigator.addToBackStack(Screen.Detail(intent.id))
            ArtistDetailIntent.FavoriteToggled -> {
                val current = loaded.value as? ArtistDetailState.Loaded ?: return
                favorites.toggle(current.artist)
            }
            ArtistDetailIntent.Retry -> load()
        }
    }

    // Экран сняли со стека — ViewModel очищается, viewModelScope отменяет
    // загрузку. Ловится только LoadException, отмена уходит мимо catch.
    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            loaded.value = ArtistDetailState.Loading
            loaded.value = try {
                repository.artist(id)
                    ?.let { ArtistDetailState.Loaded(it.artist, offline = it.offline) }
                    ?: ArtistDetailState.NotFound
            } catch (e: LoadException) {
                ArtistDetailState.Error(e.toReason())
            }
        }
    }
}
