package ru.omgtu.kolokhmatov.rapcatalog.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf

// В браузере ресурсы выбирают язык по navigator.languages, а не по
// Locale.setDefault, как на JVM. Задать его нельзя — только подменить:
// index.html переопределяет геттер так, что он сначала смотрит на
// window.__customLocale. Новое значение LocalAppLanguage перезапускает
// композицию, и ресурсы перечитывают язык.
actual object PlatformLocale {
    private val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.RU }

    @Composable
    actual fun provides(language: AppLanguage): ProvidedValue<*> {
        setCustomLocale(language.code)
        return LocalAppLanguage provides language
    }
}

private fun setCustomLocale(code: String) {
    js("window.__customLocale = code")
}
