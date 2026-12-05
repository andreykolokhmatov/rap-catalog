package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import coil3.ImageLoader
import coil3.PlatformContext

internal actual fun ImageLoader.Builder.imageDiskCache(context: PlatformContext): ImageLoader.Builder = this
