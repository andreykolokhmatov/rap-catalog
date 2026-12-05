package ru.omgtu.kolokhmatov.rapcatalog.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import ru.omgtu.kolokhmatov.rapcatalog.Screen
import ru.omgtu.kolokhmatov.rapcatalog.resources.Res
import ru.omgtu.kolokhmatov.rapcatalog.resources.detail_placeholder
import ru.omgtu.kolokhmatov.rapcatalog.ui.detail.ArtistDetailViewModel
import ru.omgtu.kolokhmatov.rapcatalog.ui.detail.ArtistDetailViewModelFactory
import ru.omgtu.kolokhmatov.rapcatalog.ui.list.ArtistListViewModel
import ru.omgtu.kolokhmatov.rapcatalog.ui.list.ArtistListViewModelFactory
import ru.omgtu.kolokhmatov.rapcatalog.ui.detail.ArtistDetailScreen
import ru.omgtu.kolokhmatov.rapcatalog.ui.list.ArtistListScreen
import org.jetbrains.compose.resources.stringResource

private const val TRANSITION_MS = 300

// С какой ширины список и карточка встают рядом: класс ширины Expanded у Material.
// Решает ширина области приложения, а не платформа: окно desktop уже 840dp —
// одна панель, планшет в альбомной ориентации — две.
private val TWO_PANE_WIDTH = 840.dp

@Composable
fun AppNavDisplay(
    modifier: Modifier,
    navigator: Navigator,
    listViewModelFactory: ArtistListViewModelFactory,
    detailViewModelFactory: ArtistDetailViewModelFactory,
) {
    val backStack by navigator.navStack.collectAsStateWithLifecycle()
    BoxWithConstraints(modifier = modifier) {
        val twoPane = maxWidth >= TWO_PANE_WIDTH
        // В две панели карточка, выбранная в списке, подсвечена в нём.
        val selectedId = if (twoPane) (backStack.getOrNull(1) as? Screen.Detail)?.id else null
        val sceneStrategy = remember(twoPane) {
            ListDetailSceneStrategy<Screen>(twoPane, placeholder = { DetailPlaceholder() })
        }
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.fillMaxSize(),
            onBack = { navigator.back() },
            sceneStrategies = listOf(sceneStrategy),
            // У каждой записи стека своё хранилище ViewModel: экран сняли со стека —
            // его ViewModel очищена, а незаконченная загрузка отменена.
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            transitionSpec = { slide(SlideDirection.Start) },
            popTransitionSpec = { slide(SlideDirection.End) },
            predictivePopTransitionSpec = { slide(SlideDirection.End) },
            entryProvider = entryProvider {
                entry<Screen.List>(metadata = ListDetailSceneStrategy.list()) {
                    val viewModel: ArtistListViewModel = viewModel(factory = listViewModelFactory)
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    ArtistListScreen(
                        state = state,
                        onIntent = viewModel::onIntent,
                        selectedId = selectedId,
                    )
                }
                entry<Screen.Detail>(metadata = ListDetailSceneStrategy.detail()) { key ->
                    val viewModel: ArtistDetailViewModel = viewModel(
                        key = "detail-${key.id}-${key.instance}",
                        factory = detailViewModelFactory,
                        extras = ArtistDetailViewModelFactory.extrasFor(key.id),
                    )
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    ArtistDetailScreen(state = state, onIntent = viewModel::onIntent)
                }
            },
        )
    }
}

@Composable
private fun DetailPlaceholder() {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.detail_placeholder),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun AnimatedContentTransitionScope<*>.slide(
    direction: SlideDirection,
): ContentTransform =
    (slideIntoContainer(direction, tween(TRANSITION_MS)) + fadeIn(tween(TRANSITION_MS)))
        .togetherWith(
            slideOutOfContainer(direction, tween(TRANSITION_MS)) + fadeOut(tween(TRANSITION_MS)),
        )
