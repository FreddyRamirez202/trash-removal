package org.trashremoval.app.watchdog

import kotlinx.serialization.Serializable
import org.trashremoval.app.detector.RemovalAction

@Serializable
data class WatchlistEntry(
    val packageName: String,
    val displayName: String,
    val appliedAction: RemovalAction,
    val removedAtEpochMs: Long,
    val lastVerifiedAtEpochMs: Long,
    val carrierHint: String = ""
)

@Serializable
data class WatchlistStoreFile(
    val version: Int = 1,
    val entries: List<WatchlistEntry> = emptyList(),
    val lastCheckEpochMs: Long = 0L
)

data class DriftReport(
    val reactivatedEntries: List<WatchlistEntry>,
    val checkedAtEpochMs: Long,
    val autoCleanedPackages: List<String>,
    val pendingManualEntries: List<WatchlistEntry>
)

enum class PackageInstallState {
    NOT_INSTALLED_FOR_USER_0,
    INSTALLED_DISABLED,
    INSTALLED_ENABLED
}

fun interface PackageStateReader {
    fun getState(packageName: String): PackageInstallState
}
