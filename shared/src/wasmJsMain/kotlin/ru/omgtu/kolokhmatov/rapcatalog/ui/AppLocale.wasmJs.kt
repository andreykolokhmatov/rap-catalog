package ru.omgtu.kolokhmatov.rapcatalog.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf

// Как в js: язык ресурсов в браузере берётся из navigator.languages,
// и index.html подменяет его значением window.__customLocale.
actual object PlatformLocale {
    private val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.RU }

    @Composable
    actual fun provides(language: AppLanguage): ProvidedValue<*> {
        setCustomLocale(language.code)
        return LocalAppLanguage provides language
    }
}

private fun setCustomLocale(code: String): Unit = js("{ window.__customLocale = code; }")
