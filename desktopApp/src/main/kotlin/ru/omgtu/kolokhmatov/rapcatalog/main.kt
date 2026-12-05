package ru.omgtu.kolokhmatov.rapcatalog

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.KeyValueStore
import ru.omgtu.kolokhmatov.rapcatalog.data.storage.rememberKeyValueStore
import ru.omgtu.kolokhmatov.rapcatalog.resources.Res
import ru.omgtu.kolokhmatov.rapcatalog.resources.app_title
import org.jetbrains.compose.resources.stringResource

private const val SIZE_KEY = "size"
private val DEFAULT_SIZE = DpSize(1000.dp, 720.dp)

// Окно открывается того размера, каким его оставили.
fun main() = application {
    val store = rememberKeyValueStore("window")
    val state = rememberWindowState(size = store.savedSize() ?: DEFAULT_SIZE)
    LaunchedEffect(state) {
        // Пока окно тянут, размер меняется каждый кадр: пишем, когда перестали.
        snapshotFlow { state.size }.collectLatest { size ->
            delay(500)
            store.put(SIZE_KEY, "${size.width.value.toInt()}x${size.height.value.toInt()}")
        }
    }
    Window(
        onCloseRequest = ::exitApplication,
        state = state,
        // Заголовок окна — тоже подпись интерфейса, значит живёт в ресурсах.
        title = stringResource(Res.string.app_title),
    ) {
        App()
    }
}

// «1000x720»; не разобралось — размер по умолчанию.
private fun KeyValueStore.savedSize(): DpSize? {
    val (width, height) = get(SIZE_KEY)?.split('x')?.mapNotNull { it.toIntOrNull() }
        ?.takeIf { it.size == 2 && it.all { side -> side in 320..10_000 } }
        ?: return null
    return DpSize(width.dp, height.dp)
}
