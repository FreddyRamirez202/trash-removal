package org.trashremoval.app.watchdog

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.trashremoval.app.detector.RemovalAction
import org.trashremoval.app.engine.PrivilegeBackendStatus
import org.trashremoval.app.engine.PrivilegeEngine
import org.trashremoval.app.engine.PrivilegedActionExecutor
import java.io.File
import kotlin.io.path.createTempDirectory

class DriftDetectorTest {

    private class StubExecutor(var ready: Boolean) : PrivilegedActionExecutor {
        val reapplied = mutableListOf<String>()
        override suspend fun isReady() = ready
        override suspend fun uninstallForUser0(packageName: String): Result<Unit> {
            reapplied += packageName
            return Result.success(Unit)
        }
        override suspend fun disableForUser0(packageName: String): Result<Unit> {
            reapplied += packageName
            return Result.success(Unit)
        }
        override suspend fun restrictBackgroundForUser0(packageName: String, sdkInt: Int) = Result.success(Unit)
        override suspend fun restoreForUser0(packageName: String, action: RemovalAction, sdkInt: Int) = Result.success(Unit)
    }

    @Test
    fun repository_rejectsCoreOsAndPersistsValidEntriesAtomically() = runTest {
        val dir = createTempDirectory("watchlist-test").toFile()
        val repo = WatchlistRepository(File(dir, "watchlist.json"))

        assertFalse(repo.addOrUpdate(WatchlistEntry("com.android.systemui", "SystemUI", RemovalAction.DISABLE_USER_0, 1L, 1L)))
        assertTrue(repo.addOrUpdate(WatchlistEntry("com.dti.samsung", "DTI", RemovalAction.UNINSTALL_USER_0, 1L, 1L)))

        val loaded = repo.getAll()
        assertEquals(1, loaded.size)
        assertEquals("com.dti.samsung", loaded.first().packageName)
    }

    @Test
    fun driftDetector_autoCleansWhenShizukuReadyAndNotifiesWhenStopped() = runTest {
        val dir = createTempDirectory("drift-test").toFile()
        val repo = WatchlistRepository(File(dir, "watchlist.json"))
        repo.addOrUpdate(WatchlistEntry("com.dti.samsung", "DTI", RemovalAction.UNINSTALL_USER_0, 1L, 1L))

        val stoppedExec = StubExecutor(ready = false)
        val stoppedEngine = PrivilegeEngine(stoppedExec, statusProvider = { PrivilegeBackendStatus.SHIZUKU_NOT_RUNNING }, sdkInt = 34)
        val detectorStopped = DriftDetector(repo, { PackageInstallState.INSTALLED_ENABLED }, stoppedEngine)

        val reportStopped = detectorStopped.evaluateAndEnforce()
        assertEquals(1, reportStopped.pendingManualEntries.size)
        assertTrue(reportStopped.autoCleanedPackages.isEmpty())

        val readyExec = StubExecutor(ready = true)
        val readyEngine = PrivilegeEngine(readyExec, statusProvider = { PrivilegeBackendStatus.SHIZUKU_READY }, sdkInt = 34)
        val detectorReady = DriftDetector(repo, { PackageInstallState.INSTALLED_ENABLED }, readyEngine)

        val reportReady = detectorReady.evaluateAndEnforce()
        assertEquals(listOf("com.dti.samsung"), reportReady.autoCleanedPackages)
        assertTrue(reportReady.pendingManualEntries.isEmpty())
    }
}
