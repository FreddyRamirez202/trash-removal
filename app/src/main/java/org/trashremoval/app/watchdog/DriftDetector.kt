package org.trashremoval.app.watchdog

import kotlinx.coroutines.sync.withLock
import org.trashremoval.app.detector.RemovalAction
import org.trashremoval.app.engine.PrivilegeBackendStatus
import org.trashremoval.app.engine.PrivilegeEngine
import org.trashremoval.app.engine.RemovalResult

/**
 * Evaluates whether any watchlisted package was reactivated by an OTA update,
 * security patch, or carrier provisioning agent, and re-enforces removal safely.
 */
class DriftDetector(
    private val watchlistRepository: WatchlistRepository,
    private val packageStateReader: PackageStateReader,
    private val privilegeEngine: PrivilegeEngine,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {

    suspend fun evaluateAndEnforce(): DriftReport {
        val now = clock()
        val entries = watchlistRepository.getAll()
        if (entries.isEmpty()) {
            watchlistRepository.markChecked(now)
            return DriftReport(emptyList(), now, emptyList(), emptyList())
        }

        val drifted = entries.filter { entry -> isDrifted(entry, packageStateReader.getState(entry.packageName)) }
        if (drifted.isEmpty()) {
            watchlistRepository.markChecked(now)
            return DriftReport(emptyList(), now, emptyList(), emptyList())
        }

        val status = privilegeEngine.checkBackendStatus()
        val canAutoClean = status == PrivilegeBackendStatus.SHIZUKU_READY ||
            status == PrivilegeBackendStatus.ROOT_READY

        if (!canAutoClean) {
            watchlistRepository.markChecked(now)
            return DriftReport(
                reactivatedEntries = drifted,
                checkedAtEpochMs = now,
                autoCleanedPackages = emptyList(),
                pendingManualEntries = drifted
            )
        }

        val autoCleaned = mutableListOf<String>()
        val pendingManual = mutableListOf<WatchlistEntry>()

        for (entry in drifted) {
            // Re-check membership under Mutex right before privileged call to avoid Restore TOCTOU race
            val stillWatchlisted = watchlistRepository.operationMutex.withLock {
                watchlistRepository.containsUnsafe(entry.packageName)
            }
            if (!stillWatchlisted) continue

            val result = privilegeEngine.applyWithFallback(entry.packageName, entry.appliedAction)
            if (result is RemovalResult.Success) {
                autoCleaned += entry.packageName
            } else {
                pendingManual += entry
            }
        }

        watchlistRepository.markChecked(now)
        return DriftReport(
            reactivatedEntries = drifted,
            checkedAtEpochMs = now,
            autoCleanedPackages = autoCleaned,
            pendingManualEntries = pendingManual
        )
    }

    internal fun isDrifted(entry: WatchlistEntry, state: PackageInstallState): Boolean {
        return when (entry.appliedAction) {
            RemovalAction.UNINSTALL_USER_0 -> state == PackageInstallState.INSTALLED_ENABLED
            RemovalAction.DISABLE_USER_0 -> state == PackageInstallState.INSTALLED_ENABLED
            RemovalAction.RESTRICT_BACKGROUND -> false
        }
    }
}
