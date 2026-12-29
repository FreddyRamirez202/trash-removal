package org.trashremoval.app.watchdog

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.trashremoval.app.detector.CoreOsAllowlist
import org.trashremoval.app.engine.PackageNameValidator
import java.io.File

/**
 * Atomic, Mutex-synchronized JSON store for the user's persistent Trash Watchlist.
 * Enforces max 500 entries / 256 KB cap and re-validates every entry against
 * PackageNameValidator and CoreOsAllowlist on every load.
 */
class WatchlistRepository(
    private val storageFile: File
) {
    companion object {
        const val MAX_ENTRIES = 500
        const val MAX_FILE_BYTES = 256 * 1024L
    }

    val operationMutex = Mutex()

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        encodeDefaults = true
    }

    suspend fun getAll(): List<WatchlistEntry> = operationMutex.withLock {
        readValidatedFileUnsafe().entries
    }

    suspend fun getLastCheckEpochMs(): Long = operationMutex.withLock {
        readValidatedFileUnsafe().lastCheckEpochMs
    }

    suspend fun addOrUpdate(entry: WatchlistEntry): Boolean = operationMutex.withLock {
        if (!isValidEntry(entry)) return@withLock false
        val current = readValidatedFileUnsafe()
        val updated = current.entries.filterNot { it.packageName == entry.packageName } + entry
        if (updated.size > MAX_ENTRIES) return@withLock false
        writeAtomicUnsafe(current.copy(entries = updated))
        true
    }

    suspend fun remove(packageName: String) = operationMutex.withLock {
        val current = readValidatedFileUnsafe()
        val updated = current.entries.filterNot { it.packageName == packageName }
        writeAtomicUnsafe(current.copy(entries = updated))
    }

    suspend fun containsUnsafe(packageName: String): Boolean {
        return readValidatedFileUnsafe().entries.any { it.packageName == packageName }
    }

    suspend fun markChecked(timestampMs: Long) = operationMutex.withLock {
        val current = readValidatedFileUnsafe()
        val updatedEntries = current.entries.map { it.copy(lastVerifiedAtEpochMs = timestampMs) }
        writeAtomicUnsafe(current.copy(entries = updatedEntries, lastCheckEpochMs = timestampMs))
    }

    internal fun readValidatedFileUnsafe(): WatchlistStoreFile {
        if (!storageFile.exists() || storageFile.length() > MAX_FILE_BYTES) {
            return WatchlistStoreFile()
        }
        return runCatching {
            val parsed = json.decodeFromString<WatchlistStoreFile>(storageFile.readText(Charsets.UTF_8))
            val validEntries = parsed.entries
                .filter { isValidEntry(it) }
                .take(MAX_ENTRIES)
            parsed.copy(entries = validEntries)
        }.getOrDefault(WatchlistStoreFile())
    }

    internal fun writeAtomicUnsafe(store: WatchlistStoreFile) {
        storageFile.parentFile?.mkdirs()
        val tempFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
        val encoded = json.encodeToString(store)
        tempFile.writeText(encoded, Charsets.UTF_8)
        if (!tempFile.renameTo(storageFile)) {
            storageFile.writeText(encoded, Charsets.UTF_8)
            tempFile.delete()
        }
    }

    private fun isValidEntry(entry: WatchlistEntry): Boolean {
        return PackageNameValidator.isValid(entry.packageName) &&
            !CoreOsAllowlist.isProtected(entry.packageName)
    }
}
