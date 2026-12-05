package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import okio.Path.Companion.toOkioPath

internal actual fun ImageLoader.Builder.imageDiskCache(context: PlatformContext): ImageLoader.Builder =
    diskCache {
        DiskCache.Builder()
            .directory(context.cacheDir.resolve("images").toOkioPath())
            .maxSizeBytes(IMAGE_CACHE_BYTES)
            .build()
    }
