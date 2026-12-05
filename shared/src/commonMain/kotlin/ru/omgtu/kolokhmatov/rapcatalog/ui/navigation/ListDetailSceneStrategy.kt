package ru.omgtu.kolokhmatov.rapcatalog.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

private const val ROLE_KEY = "list-detail-role"
private const val ROLE_LIST = "list"
private const val ROLE_DETAIL = "detail"

private val MIN_LIST_WIDTH = 340.dp
private val MAX_LIST_WIDTH = 460.dp
private const val LIST_WIDTH_FRACTION = 0.4f

// Две панели: список слева, верхняя карточка стека справа. Стек тот же, что и
// в одну панель, — меняется только то, сколько его записей видно сразу. Поэтому
// окно можно сузить или повернуть планшет на любом экране: ViewModel, загрузка
// и прокрутка остаются у записей стека, а не у раскладки.
//
// twoPane решает тот, кто знает ширину; узко — стратегия отдаёт null, и
// NavDisplay показывает по одному экрану, как раньше.
class ListDetailSceneStrategy<T : Any>(
    private val twoPane: Boolean,
    private val placeholder: @Composable () -> Unit,
) : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!twoPane) return null
        val list = entries.firstOrNull() ?: return null
        if (list.metadata[ROLE_KEY] != ROLE_LIST) return null
        val top = entries.last()
        val detail = top.takeIf { it !== list && it.metadata[ROLE_KEY] == ROLE_DETAIL }
        if (detail == null && top !== list) return null
        return ListDetailScene(
            // Ключ — список: смена карточки справа не перерисовывает всю сцену
            // с анимацией, а просто меняет правую панель.
            key = ListDetailScene::class to list.contentKey,
            previousEntries = entries.dropLast(1),
            list = list,
            detail = detail,
            placeholder = placeholder,
        )
    }

    companion object {
        fun list(): Map<String, Any> = mapOf(ROLE_KEY to ROLE_LIST)

        fun detail(): Map<String, Any> = mapOf(ROLE_KEY to ROLE_DETAIL)
    }
}

private class ListDetailScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    private val list: NavEntry<T>,
    private val detail: NavEntry<T>?,
    private val placeholder: @Composable () -> Unit,
) : Scene<T> {
    override val entries: List<NavEntry<T>> = listOfNotNull(list, detail)

    override val content: @Composable () -> Unit = {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val listWidth = (maxWidth * LIST_WIDTH_FRACTION).coerceIn(MIN_LIST_WIDTH, MAX_LIST_WIDTH)
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.width(listWidth).fillMaxHeight()) { list.Content() }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (detail != null) detail.Content() else placeholder()
                }
            }
        }
    }
}
