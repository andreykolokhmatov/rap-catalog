package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import coil3.ImageLoader
import coil3.PlatformContext

// Миниатюры с Викисклада сохраняются на диск, чтобы без сети у карточек были
// фото, а не буквы. В браузере у Coil диска нет: там миниатюры кэширует сам
// браузер по заголовкам ответа.
internal expect fun ImageLoader.Builder.imageDiskCache(context: PlatformContext): ImageLoader.Builder

internal const val IMAGE_CACHE_BYTES = 64L * 1024 * 1024
