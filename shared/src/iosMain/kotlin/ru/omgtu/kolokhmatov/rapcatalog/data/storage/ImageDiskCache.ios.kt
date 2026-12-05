package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import okio.Path.Companion.toPath
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

internal actual fun ImageLoader.Builder.imageDiskCache(context: PlatformContext): ImageLoader.Builder =
    diskCache {
        val caches = NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true)
            .first() as String
        DiskCache.Builder()
            .directory("$caches/images".toPath())
            .maxSizeBytes(IMAGE_CACHE_BYTES)
            .build()
    }
