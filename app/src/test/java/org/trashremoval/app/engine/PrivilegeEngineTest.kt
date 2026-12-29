package org.trashremoval.app.engine

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.trashremoval.app.detector.RemovalAction

class PrivilegeEngineTest {

    private class FakeExecutor(
        var ready: Boolean = true,
        var failUninstall: Boolean = false,
        var failDisable: Boolean = false
    ) : PrivilegedActionExecutor {
        val calls = mutableListOf<String>()

        override suspend fun isReady(): Boolean = ready

        override suspend fun uninstallForUser0(packageName: String): Result<Unit> {
            calls += "uninstall:$packageName"
            return if (failUninstall) Result.failure(IllegalStateException("DELETE_FAILED_USER_RESTRICTED"))
            else Result.success(Unit)
        }

        override suspend fun disableForUser0(packageName: String): Result<Unit> {
            calls += "disable:$packageName"
            return if (failDisable) Result.failure(IllegalStateException("DISABLE_FAILED"))
            else Result.success(Unit)
        }

        override suspend fun restrictBackgroundForUser0(packageName: String, sdkInt: Int): Result<Unit> {
            calls += "restrict:$packageName:$sdkInt"
            return Result.success(Unit)
        }

        override suspend fun restoreForUser0(packageName: String, action: RemovalAction, sdkInt: Int): Result<Unit> {
            calls += "restore:$packageName:${action.name}:$sdkInt"
            return Result.success(Unit)
        }
    }

    @Test
    fun validator_rejectsShellInjectionPayloads() {
        assertTrue(PackageNameValidator.isValid("com.claro.contenedor"))
        assertFalse(PackageNameValidator.isValid("com.claro.app; rm -rf /"))
        assertFalse(PackageNameValidator.isValid("com.claro.app\$(id)"))
        assertFalse(PackageNameValidator.isValid("com.claro.app && reboot"))
        assertFalse(PackageNameValidator.isValid("singleword"))
        assertFalse(PackageNameValidator.isValid(""))
    }

    @Test
    fun engine_blocksCoreOsPackagesEvenIfCalledDirectly() = runTest {
        val fake = FakeExecutor()
        val engine = PrivilegeEngine(fake, statusProvider = { PrivilegeBackendStatus.SHIZUKU_READY }, sdkInt = 34)

        val res = engine.applyWithFallback("com.android.systemui", RemovalAction.UNINSTALL_USER_0)
        assertTrue(res is RemovalResult.BlockedBySafety)
        assertTrue(fake.calls.isEmpty())
    }

    @Test
    fun engine_downgradesUninstallToDisableOnApi24To27ForReversibility() = runTest {
        val fake = FakeExecutor()
        val engine = PrivilegeEngine(fake, statusProvider = { PrivilegeBackendStatus.SHIZUKU_READY }, sdkInt = 26)

        val res = engine.applyAction("com.claro.video", RemovalAction.UNINSTALL_USER_0)
        assertTrue(res is RemovalResult.Success)
        val success = res as RemovalResult.Success
        assertEquals(RemovalAction.DISABLE_USER_0, success.appliedAction)
        assertEquals(RemovalAction.UNINSTALL_USER_0, success.downgradedFrom)
        assertEquals(listOf("disable:com.claro.video"), fake.calls)
    }

    @Test
    fun engine_fallsBackFromUninstallToDisableToRestrict() = runTest {
        val fake = FakeExecutor(failUninstall = true, failDisable = true)
        val engine = PrivilegeEngine(fake, statusProvider = { PrivilegeBackendStatus.SHIZUKU_READY }, sdkInt = 34)

        val res = engine.applyWithFallback("com.dti.samsung", RemovalAction.UNINSTALL_USER_0)
        assertTrue(res is RemovalResult.Success)
        val success = res as RemovalResult.Success
        assertEquals(RemovalAction.RESTRICT_BACKGROUND, success.appliedAction)
        assertEquals(
            listOf("uninstall:com.dti.samsung", "disable:com.dti.samsung", "restrict:com.dti.samsung:34"),
            fake.calls
        )
    }

    @Test
    fun engine_restoresPreviouslyRemovedPackage() = runTest {
        val fake = FakeExecutor()
        val engine = PrivilegeEngine(fake, statusProvider = { PrivilegeBackendStatus.SHIZUKU_READY }, sdkInt = 34)

        val res = engine.restorePackage("com.claro.video", RemovalAction.UNINSTALL_USER_0)
        assertTrue(res is RemovalResult.Success)
        assertEquals(listOf("restore:com.claro.video:UNINSTALL_USER_0:34"), fake.calls)
    }
}
