package ru.omgtu.kolokhmatov.rapcatalog.ui.navigation

import ru.omgtu.kolokhmatov.rapcatalog.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

// openArtists — карточки, открытые поверх списка в прошлый раз: стек
// восстанавливается с ними. onChange получает каждый новый стек, чтобы его
// сохранить; список внизу стека всегда один и в сохранение не попадает.
class Navigator(
    openArtists: List<String> = emptyList(),
    private val onChange: (openArtists: List<String>) -> Unit = {},
) {
    private var nextInstance = 0

    private val _navStack: MutableStateFlow<List<Screen>> =
        MutableStateFlow(listOf(Screen.List) + openArtists.map(::detail))
    val navStack = _navStack.asStateFlow()

    fun addToBackStack(screen: Screen) {
        val entry = if (screen is Screen.Detail) detail(screen.id) else screen
        update { it + entry }
    }

    // Карточка, выбранная в списке, заменяет всё, что было открыто поверх него.
    // В одну панель разницы нет — список виден, только когда над ним пусто.
    // В две панели выбор в списке не копит стек из соседей по сетке.
    fun openFromList(id: String) {
        update { stack -> stack.takeWhile { it !is Screen.Detail } + detail(id) }
    }

    fun back() {
        update { stack -> if (stack.size > 1) stack.dropLast(1) else stack }
    }

    private fun detail(id: String) = Screen.Detail(id, instance = ++nextInstance)

    private fun update(transform: (List<Screen>) -> List<Screen>) {
        val stack = _navStack.updateAndGet(transform)
        onChange(stack.filterIsInstance<Screen.Detail>().map { it.id })
    }
}
