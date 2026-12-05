package ru.omgtu.kolokhmatov.rapcatalog.data.storage

import java.nio.file.Files
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class FileKeyValueStoreTest {
    private val dir = Files.createTempDirectory("rap-catalog-test").resolve("settings")

    @Test
    fun valuesSurviveNewInstance() {
        FileKeyValueStore(dir).put("theme", "light")
        assertEquals("light", FileKeyValueStore(dir).get("theme"))

        FileKeyValueStore(dir).remove("theme")
        assertNull(FileKeyValueStore(dir).get("theme"))
    }

    @Test
    fun missingDirectoryIsEmptyAndTempFilesDoNotStay() {
        val store = FileKeyValueStore(dir)
        assertNull(store.get("language"))

        store.put("language", "en")
        store.put("language", "ru")
        assertEquals(listOf("language"), dir.listDirectoryEntries().map { it.fileName.toString() })
    }

    @Test
    fun keysCannotLeaveTheDirectory() {
        dir.parent.resolve("secret").writeText("x")
        assertFailsWith<IllegalArgumentException> { FileKeyValueStore(dir).get("../secret") }
    }
}
