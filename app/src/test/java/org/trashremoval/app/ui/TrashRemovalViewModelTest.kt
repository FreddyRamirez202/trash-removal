package org.trashremoval.app.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.trashremoval.app.detector.ActiveCarrierContext
import org.trashremoval.app.detector.BloatDbEntry
import org.trashremoval.app.detector.CarrierDetector
import org.trashremoval.app.detector.InstalledPackageSnapshot
import org.trashremoval.app.detector.MatchType
import org.trashremoval.app.detector.RemovalAction
import org.trashremoval.app.detector.RiskLevel
import org.trashremoval.app.detector.TrashCategory
import org.trashremoval.app.engine.PrivilegeBackendStatus
import org.trashremoval.app.engine.PrivilegeEngine
import org.trashremoval.app.engine.PrivilegedActionExecutor
import org.trashremoval.app.watchdog.DriftDetector
import org.trashremoval.app.watchdog.PackageInstallState
import org.trashremoval.app.watchdog.WatchlistRepository
import java.io.File
import kotlin.io.path.createTempDirectory

@OptIn(ExperimentalCoroutinesApi::class)
class TrashRemovalViewModelTest {

    private class RecordingExecutor : PrivilegedActionExecutor {
        val removed = mutableListOf<String>()
        val restored = mutableListOf<String>()
        override suspend fun isReady() = true
        override suspend fun uninstallForUser0(packageName: String): Result<Unit> {
            removed += packageName
            return Result.success(Unit)
        }
        override suspend fun disableForUser0(packageName: String): Result<Unit> {
            removed += packageName
            return Result.success(Unit)
        }
        override suspend fun restrictBackgroundForUser0(packageName: String, sdkInt: Int) = Result.success(Unit)
        override suspend fun restoreForUser0(packageName: String, action: RemovalAction, sdkInt: Int): Result<Unit> {
            restored += packageName
            return Result.success(Unit)
        }
    }

    private fun buildVm(dispatcher: kotlinx.coroutines.CoroutineDispatcher, exec: RecordingExecutor): TrashRemovalViewModel {
        val db = listOf(
            BloatDbEntry("com.claro.", MatchType.PREFIX, TrashCategory.CARRIER_BLOAT, RiskLevel.RECOMMENDED, RemovalAction.UNINSTALL_USER_0, "Claro", "Claro bloat", "Basura Claro"),
            BloatDbEntry("com.samsung.android.app.omcagent", MatchType.EXACT, TrashCategory.CARRIER_BLOAT, RiskLevel.ADVANCED, RemovalAction.DISABLE_USER_0, "OMC", "OMC", "OMC")
        )
        val detector = CarrierDetector(db)
        val engine = PrivilegeEngine(exec, statusProvider = { PrivilegeBackendStatus.SHIZUKU_READY }, sdkInt = 34)
        val dir = createTempDirectory("vm-test").toFile()
        val repo = WatchlistRepository(File(dir, "watchlist.json"))
        val drift = DriftDetector(repo, { PackageInstallState.NOT_INSTALLED_FOR_USER_0 }, engine)

        val pkgs = listOf(
            InstalledPackageSnapshot("com.claro.video", "Claro Video", "/prism/app/Claro", true, false, true),
            InstalledPackageSnapshot("com.samsung.android.app.omcagent", "OMC Agent", "/system/priv-app/OMC", true, false, true)
        )
        return TrashRemovalViewModel(
            carrierDetector = detector,
            privilegeEngine = engine,
            watchlistRepository = repo,
            driftDetector = drift,
            installedPackagesProvider = { pkgs },
            carrierContextProvider = { ActiveCarrierContext(simOperatorName = "Claro") },
            ioDispatcher = dispatcher
        )
    }

    @Test
    fun allThreeDecisionModesAndRestoreWorkAsSpecified() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val exec = RecordingExecutor()
        val vm = buildVm(dispatcher, exec)

        vm.scanDevice()
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.detectedItems.size)
        // Only RECOMMENDED is pre-selected
        assertEquals(setOf("com.claro.video"), vm.uiState.value.selectedPackages)

        // Mode 3: Do Nothing
        vm.chooseDoNothing()
        assertTrue(vm.uiState.value.overlay is ActiveOverlay.DoNothingSummary)
        assertTrue(exec.removed.isEmpty())
        vm.dismissOverlay(returnHome = false)

        // Mode 2: Customize with Advanced item triggers warning
        vm.togglePackageSelection("com.samsung.android.app.omcagent")
        vm.requestCleanSelected()
        assertTrue(vm.uiState.value.overlay is ActiveOverlay.ConfirmAdvanced)
        vm.dismissOverlay(returnHome = false)

        // Mode 1: Remove All Recommended skips Advanced
        vm.cleanAllRecommended()
        advanceUntilIdle()
        assertEquals(listOf("com.claro.video"), exec.removed)
        assertEquals(1, vm.uiState.value.watchlist.size)

        // 1-tap Restore removes from watchlist
        val entry = vm.uiState.value.watchlist.first()
        vm.restoreEntry(entry)
        advanceUntilIdle()
        assertEquals(listOf("com.claro.video"), exec.restored)
        assertTrue(vm.uiState.value.watchlist.isEmpty())
    }

    @Test
    fun selectiveAndFullBatchRestoreWorkAndClearWatchlist() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val exec = RecordingExecutor()
        val vm = buildVm(dispatcher, exec)

        vm.scanDevice()
        advanceUntilIdle()

        // Clean both items (select advanced + confirm)
        vm.togglePackageSelection("com.samsung.android.app.omcagent")
        vm.requestCleanSelected()
        vm.confirmCleanSelectedAfterWarning()
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.watchlist.size)

        // Selective restore: restore only 1 of 2
        vm.toggleRestoreSelection("com.claro.video")
        vm.restoreSelectedEntries()
        advanceUntilIdle()
        assertEquals(listOf("com.claro.video"), exec.restored)
        assertEquals(1, vm.uiState.value.watchlist.size)
        assertEquals("com.samsung.android.app.omcagent", vm.uiState.value.watchlist.first().packageName)
        val overlay = vm.uiState.value.overlay as ActiveOverlay.LiveCleaning
        assertEquals(OperationMode.RESTORE, overlay.mode)
        assertTrue(overlay.isFinished)

        // Full restore: restore remaining
        vm.restoreAllEntries()
        advanceUntilIdle()
        assertEquals(listOf("com.claro.video", "com.samsung.android.app.omcagent"), exec.restored)
        assertTrue(vm.uiState.value.watchlist.isEmpty())
    }
}
