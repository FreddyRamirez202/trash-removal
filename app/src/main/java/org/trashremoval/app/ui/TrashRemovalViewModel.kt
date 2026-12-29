package org.trashremoval.app.ui

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.trashremoval.app.detector.ActiveCarrierContext
import org.trashremoval.app.detector.CarrierDetector
import org.trashremoval.app.detector.DetectedTrashItem
import org.trashremoval.app.detector.InstalledPackageSnapshot
import org.trashremoval.app.detector.RiskLevel
import org.trashremoval.app.engine.PrivilegeEngine
import org.trashremoval.app.engine.RemovalResult
import org.trashremoval.app.watchdog.DriftDetector
import org.trashremoval.app.watchdog.WatchlistEntry
import org.trashremoval.app.watchdog.WatchlistRepository

/**
 * Pure Kotlin state holder for Trash Removal UI (easily unit-tested on JVM without Android runtime).
 */
class TrashRemovalViewModel(
    private val carrierDetector: CarrierDetector,
    private val privilegeEngine: PrivilegeEngine,
    private val watchlistRepository: WatchlistRepository,
    private val driftDetector: DriftDetector,
    private val installedPackagesProvider: suspend () -> List<InstalledPackageSnapshot>,
    private val carrierContextProvider: suspend () -> ActiveCarrierContext,
    private val suPresentProvider: () -> Boolean = { false },
    private val rootOptInSetter: (Boolean) -> Unit = {},
    private val rootOptInGetter: () -> Boolean = { false },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val refreshMutex = Mutex()
    private val cleaningMutex = Mutex()

    private val _uiState = MutableStateFlow(
        TrashRemovalUiState(
            isSuAvailable = suPresentProvider(),
            isRootOptedIn = rootOptInGetter()
        )
    )
    val uiState: StateFlow<TrashRemovalUiState> = _uiState.asStateFlow()

    fun clear() {
        scope.cancel()
    }

    fun refreshAll() {
        scope.launch {
            refreshMutex.withLock {
                val status = privilegeEngine.checkBackendStatus()
                val watchlist = watchlistRepository.getAll()
                val drift = driftDetector.evaluateAndEnforce()
                _uiState.update {
                    it.copy(
                        backendStatus = status,
                        isSuAvailable = suPresentProvider(),
                        isRootOptedIn = rootOptInGetter(),
                        watchlist = watchlist,
                        driftedEntries = drift.pendingManualEntries
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleRootOptIn(enabled: Boolean) {
        rootOptInSetter(enabled)
        _uiState.update { it.copy(isRootOptedIn = enabled) }
        refreshAll()
    }

    fun setCategoryFilter(filter: CategoryFilter) {
        _uiState.update { it.copy(categoryFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun scanDevice(switchToScanTab: Boolean = true) {
        scope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val packages = installedPackagesProvider()
            val carrierCtx = carrierContextProvider()
            val detected = carrierDetector.scan(packages, carrierCtx)
            val defaultSelected = detected
                .filter { it.riskLevel == RiskLevel.RECOMMENDED }
                .map { it.packageName }
                .toSet()
            val carrierLabel = carrierCtx.simOperatorName?.takeIf { it.isNotBlank() }
                ?: carrierCtx.networkOperatorName?.takeIf { it.isNotBlank() }

            _uiState.update {
                it.copy(
                    isScanning = false,
                    hasScannedOnce = true,
                    activeTab = if (switchToScanTab) AppTab.SCAN else it.activeTab,
                    activeCarrierLabel = carrierLabel,
                    detectedItems = detected,
                    selectedPackages = defaultSelected
                )
            }
        }
    }

    fun togglePackageSelection(packageName: String) {
        _uiState.update { state ->
            val updated = if (packageName in state.selectedPackages) {
                state.selectedPackages - packageName
            } else {
                state.selectedPackages + packageName
            }
            state.copy(selectedPackages = updated)
        }
    }

    /**
     * Decision Mode 1: Remove All Recommended Trash (strictly excludes ADVANCED / heuristic items).
     */
    fun cleanAllRecommended() {
        val targets = _uiState.value.detectedItems.filter { it.riskLevel == RiskLevel.RECOMMENDED }
        if (targets.isEmpty()) return
        executeCleaning(targets)
    }

    /**
     * Decision Mode 2: Customize (remove user-selected items, keep unchecked ones).
     * Requires explicit confirmation if any ADVANCED item is selected.
     */
    fun requestCleanSelected() {
        val state = _uiState.value
        val targets = state.detectedItems.filter { it.packageName in state.selectedPackages }
        if (targets.isEmpty()) return
        val advancedCount = targets.count { it.riskLevel == RiskLevel.ADVANCED }
        if (advancedCount > 0) {
            _uiState.update { it.copy(overlay = ActiveOverlay.ConfirmAdvanced(advancedCount)) }
        } else {
            executeCleaning(targets)
        }
    }

    fun confirmCleanSelectedAfterWarning() {
        val state = _uiState.value
        val targets = state.detectedItems.filter { it.packageName in state.selectedPackages }
        _uiState.update { it.copy(overlay = ActiveOverlay.None) }
        if (targets.isNotEmpty()) {
            executeCleaning(targets)
        }
    }

    /**
     * Decision Mode 3: Do Nothing — leave the device completely untouched.
     */
    fun chooseDoNothing() {
        val count = _uiState.value.detectedItems.size
        _uiState.update {
            it.copy(overlay = ActiveOverlay.DoNothingSummary(activeTrashCount = count))
        }
    }

    fun dismissOverlay(returnHome: Boolean = false) {
        _uiState.update {
            it.copy(
                overlay = ActiveOverlay.None,
                activeTab = if (returnHome) AppTab.HOME else it.activeTab
            )
        }
    }

    fun recleanDriftedEntries() {
        val drifted = _uiState.value.driftedEntries
        if (drifted.isEmpty()) return
        scope.launch {
            val progress = drifted.map {
                CleaningItemProgress(it.packageName, it.displayName, it.appliedAction, CleaningStepStatus.PENDING)
            }.toMutableList()
            _uiState.update { it.copy(overlay = ActiveOverlay.LiveCleaning(progress.toList(), isFinished = false)) }

            for (idx in drifted.indices) {
                val entry = drifted[idx]
                progress[idx] = progress[idx].copy(status = CleaningStepStatus.WORKING)
                _uiState.update { it.copy(overlay = ActiveOverlay.LiveCleaning(progress.toList(), isFinished = false)) }

                val result = privilegeEngine.applyWithFallback(entry.packageName, entry.appliedAction)
                progress[idx] = when (result) {
                    is RemovalResult.Success -> progress[idx].copy(
                        status = CleaningStepStatus.CLEANED,
                        action = result.appliedAction
                    )
                    is RemovalResult.BlockedBySafety -> progress[idx].copy(
                        status = CleaningStepStatus.FAILED,
                        detail = result.reason
                    )
                    is RemovalResult.Failed -> progress[idx].copy(
                        status = CleaningStepStatus.FAILED,
                        detail = result.message
                    )
                }
                _uiState.update { it.copy(overlay = ActiveOverlay.LiveCleaning(progress.toList(), isFinished = false)) }
            }

            _uiState.update { it.copy(overlay = ActiveOverlay.LiveCleaning(progress.toList(), isFinished = true)) }
            refreshAll()
        }
    }

    fun toggleRestoreSelection(packageName: String) {
        _uiState.update { state ->
            val updated = if (packageName in state.selectedRestorePackages) {
                state.selectedRestorePackages - packageName
            } else {
                state.selectedRestorePackages + packageName
            }
            state.copy(selectedRestorePackages = updated)
        }
    }

    fun selectAllForRestore() {
        _uiState.update { state ->
            state.copy(selectedRestorePackages = state.watchlist.map { it.packageName }.toSet())
        }
    }

    fun clearRestoreSelection() {
        _uiState.update { it.copy(selectedRestorePackages = emptySet()) }
    }

    fun restoreAllEntries() {
        val entries = _uiState.value.watchlist
        if (entries.isEmpty()) return
        executeBatchRestore(entries)
    }

    fun restoreSelectedEntries() {
        val state = _uiState.value
        val targets = state.watchlist.filter { it.packageName in state.selectedRestorePackages }
        if (targets.isEmpty()) return
        executeBatchRestore(targets)
    }

    fun restoreEntry(entry: WatchlistEntry) {
        scope.launch {
            if (!cleaningMutex.tryLock()) return@launch
            try {
                val result = privilegeEngine.restorePackage(entry.packageName, entry.appliedAction)
                if (result is RemovalResult.Success) {
                    watchlistRepository.remove(entry.packageName)
                    val updatedList = watchlistRepository.getAll()
                    _uiState.update {
                        it.copy(
                            watchlist = updatedList,
                            selectedRestorePackages = it.selectedRestorePackages - entry.packageName,
                            statusMessage = entry.displayName
                        )
                    }
                } else if (result is RemovalResult.Failed) {
                    _uiState.update { it.copy(statusMessage = "Error: ${result.message}") }
                }
            } finally {
                cleaningMutex.unlock()
            }
        }
    }

    private fun executeBatchRestore(targets: List<WatchlistEntry>) {
        scope.launch {
            if (!cleaningMutex.tryLock()) return@launch
            try {
                val progress = targets.map {
                    CleaningItemProgress(
                        packageName = it.packageName,
                        displayName = it.displayName,
                        action = it.appliedAction,
                        status = CleaningStepStatus.PENDING
                    )
                }.toMutableList()

                _uiState.update {
                    it.copy(
                        overlay = ActiveOverlay.LiveCleaning(
                            items = progress.toList(),
                            isFinished = false,
                            mode = OperationMode.RESTORE
                        )
                    )
                }

                val restoredPackages = mutableSetOf<String>()
                for (idx in targets.indices) {
                    val entry = targets[idx]
                    progress[idx] = progress[idx].copy(status = CleaningStepStatus.WORKING)
                    _uiState.update {
                        it.copy(
                            overlay = ActiveOverlay.LiveCleaning(
                                items = progress.toList(),
                                isFinished = false,
                                mode = OperationMode.RESTORE
                            )
                        )
                    }

                    val result = privilegeEngine.restorePackage(entry.packageName, entry.appliedAction)
                    when (result) {
                        is RemovalResult.Success -> {
                            restoredPackages += entry.packageName
                            watchlistRepository.remove(entry.packageName)
                            progress[idx] = progress[idx].copy(status = CleaningStepStatus.CLEANED)
                        }
                        is RemovalResult.BlockedBySafety -> {
                            progress[idx] = progress[idx].copy(
                                status = CleaningStepStatus.FAILED,
                                detail = result.reason
                            )
                        }
                        is RemovalResult.Failed -> {
                            progress[idx] = progress[idx].copy(
                                status = CleaningStepStatus.FAILED,
                                detail = result.message
                            )
                        }
                    }
                    _uiState.update {
                        it.copy(
                            overlay = ActiveOverlay.LiveCleaning(
                                items = progress.toList(),
                                isFinished = false,
                                mode = OperationMode.RESTORE
                            )
                        )
                    }
                }

                val updatedList = watchlistRepository.getAll()
                _uiState.update { state ->
                    state.copy(
                        watchlist = updatedList,
                        selectedRestorePackages = state.selectedRestorePackages - restoredPackages,
                        overlay = ActiveOverlay.LiveCleaning(
                            items = progress.toList(),
                            isFinished = true,
                            mode = OperationMode.RESTORE
                        )
                    )
                }
            } finally {
                cleaningMutex.unlock()
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun executeCleaning(targets: List<DetectedTrashItem>) {
        scope.launch {
            if (!cleaningMutex.tryLock()) return@launch
            try {
            val progress = targets.map {
                CleaningItemProgress(
                    packageName = it.packageName,
                    displayName = it.displayName,
                    action = it.recommendedAction,
                    status = CleaningStepStatus.PENDING
                )
            }.toMutableList()

            _uiState.update { it.copy(overlay = ActiveOverlay.LiveCleaning(progress.toList(), isFinished = false)) }

            val cleanedPackages = mutableSetOf<String>()
            val now = clock()

            for (idx in targets.indices) {
                val target = targets[idx]
                progress[idx] = progress[idx].copy(status = CleaningStepStatus.WORKING)
                _uiState.update { it.copy(overlay = ActiveOverlay.LiveCleaning(progress.toList(), isFinished = false)) }

                val result = privilegeEngine.applyWithFallback(target.packageName, target.recommendedAction)
                when (result) {
                    is RemovalResult.Success -> {
                        cleanedPackages += target.packageName
                        watchlistRepository.addOrUpdate(
                            WatchlistEntry(
                                packageName = target.packageName,
                                displayName = target.displayName,
                                appliedAction = result.appliedAction,
                                removedAtEpochMs = now,
                                lastVerifiedAtEpochMs = now,
                                carrierHint = target.carrierHint
                            )
                        )
                        progress[idx] = progress[idx].copy(
                            status = CleaningStepStatus.CLEANED,
                            action = result.appliedAction
                        )
                    }
                    is RemovalResult.BlockedBySafety -> {
                        progress[idx] = progress[idx].copy(
                            status = CleaningStepStatus.FAILED,
                            detail = result.reason
                        )
                    }
                    is RemovalResult.Failed -> {
                        progress[idx] = progress[idx].copy(
                            status = CleaningStepStatus.FAILED,
                            detail = result.message
                        )
                    }
                }
                _uiState.update { it.copy(overlay = ActiveOverlay.LiveCleaning(progress.toList(), isFinished = false)) }
            }

            val updatedWatchlist = watchlistRepository.getAll()
            _uiState.update { state ->
                state.copy(
                    detectedItems = state.detectedItems.filterNot { it.packageName in cleanedPackages },
                    selectedPackages = state.selectedPackages - cleanedPackages,
                    watchlist = updatedWatchlist,
                    overlay = ActiveOverlay.LiveCleaning(progress.toList(), isFinished = true)
                )
            }
            } finally {
                cleaningMutex.unlock()
            }
        }
    }
}
