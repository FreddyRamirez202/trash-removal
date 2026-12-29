package org.trashremoval.app.ui

import org.trashremoval.app.detector.DetectedTrashItem
import org.trashremoval.app.detector.RemovalAction
import org.trashremoval.app.engine.PrivilegeBackendStatus
import org.trashremoval.app.watchdog.WatchlistEntry

enum class AppTab {
    HOME,
    SCAN,
    HISTORY
}

enum class CategoryFilter {
    ALL,
    CARRIER,
    INSTALLERS,
    TELEMETRY
}

enum class CleaningStepStatus {
    PENDING,
    WORKING,
    CLEANED,
    FAILED
}

data class CleaningItemProgress(
    val packageName: String,
    val displayName: String,
    val action: RemovalAction,
    val status: CleaningStepStatus,
    val detail: String = ""
)

enum class OperationMode {
    CLEAN,
    RESTORE
}

sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data class ConfirmAdvanced(val advancedCount: Int) : ActiveOverlay
    data class LiveCleaning(
        val items: List<CleaningItemProgress>,
        val isFinished: Boolean,
        val mode: OperationMode = OperationMode.CLEAN
    ) : ActiveOverlay
    data class DoNothingSummary(val activeTrashCount: Int) : ActiveOverlay
}

data class TrashRemovalUiState(
    val activeTab: AppTab = AppTab.HOME,
    val backendStatus: PrivilegeBackendStatus = PrivilegeBackendStatus.NONE,
    val isSuAvailable: Boolean = false,
    val isRootOptedIn: Boolean = false,
    val isScanning: Boolean = false,
    val hasScannedOnce: Boolean = false,
    val activeCarrierLabel: String? = null,
    val detectedItems: List<DetectedTrashItem> = emptyList(),
    val selectedPackages: Set<String> = emptySet(),
    val selectedRestorePackages: Set<String> = emptySet(),
    val categoryFilter: CategoryFilter = CategoryFilter.ALL,
    val searchQuery: String = "",
    val watchlist: List<WatchlistEntry> = emptyList(),
    val driftedEntries: List<WatchlistEntry> = emptyList(),
    val overlay: ActiveOverlay = ActiveOverlay.None,
    val statusMessage: String? = null
)
