package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.readText
import kotlin.io.path.writeText

@Composable
actual fun rememberKeyValueStore(name: String): KeyValueStore {
    requireStoreKey(name)
    return remember(name) { FileKeyValueStore(appDataDir().resolve(name)) }
}

// Каталог данных приложения по правилам ОС. Свойство rapcatalog.dataDir
// его подменяет: так запускаются тесты и снимаются скриншоты с чистого листа.
internal fun appDataDir(): Path {
    System.getProperty("rapcatalog.dataDir")?.takeIf { it.isNotBlank() }?.let { return Path(it) }
    val home = Path(System.getProperty("user.home"))
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val base = when {
        "win" in os -> System.getenv("APPDATA")?.let(::Path) ?: home.resolve("AppData/Roaming")
        "mac" in os -> home.resolve("Library/Application Support")
        else -> System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }?.let(::Path)
            ?: home.resolve(".local/share")
    }
    return base.resolve("rap-catalog")
}

// Ключ — файл в каталоге хранилища. Запись — во временный файл и переименование:
// если приложение закрыть посреди записи, останется старое значение, а не половина нового.
internal class FileKeyValueStore(private val dir: Path) : KeyValueStore {
    override fun get(key: String): String? {
        requireStoreKey(key)
        return try {
            dir.resolve(key).readText()
        } catch (_: IOException) {
            null
        }
    }

    override fun put(key: String, value: String) {
        requireStoreKey(key)
        try {
            dir.createDirectories()
            val temp = Files.createTempFile(dir, key, ".tmp")
            temp.writeText(value)
            Files.move(
                temp,
                dir.resolve(key),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
        } catch (_: IOException) {
            // Нет места или прав — значение просто не сохранится.
        }
    }

    override fun remove(key: String) {
        requireStoreKey(key)
        try {
            dir.resolve(key).deleteIfExists()
        } catch (_: IOException) {
        }
    }
}
