package org.trashremoval.app.engine

import android.os.Build
import org.trashremoval.app.detector.CoreOsAllowlist
import org.trashremoval.app.detector.RemovalAction

/**
 * Coordinates privileged package operations with defense-in-depth safety:
 * 1. Strict package name validation
 * 2. CoreOsAllowlist hard block
 * 3. API 24-27 reversibility guard (downgrades UNINSTALL_USER_0 to DISABLE_USER_0 so 1-tap restore always works)
 * 4. Tiered fallback: UNINSTALL_USER_0 -> DISABLE_USER_0 -> RESTRICT_BACKGROUND
 */
class PrivilegeEngine(
    private val shizukuExecutor: PrivilegedActionExecutor,
    private val rootExecutor: PrivilegedActionExecutor? = null,
    private val statusProvider: suspend () -> PrivilegeBackendStatus,
    private val sdkInt: Int = Build.VERSION.SDK_INT
) {

    suspend fun checkBackendStatus(): PrivilegeBackendStatus = statusProvider()

    private suspend fun activeExecutor(): PrivilegedActionExecutor? {
        if (shizukuExecutor.isReady()) return shizukuExecutor
        if (rootExecutor != null && rootExecutor.isReady()) return rootExecutor
        return null
    }

    suspend fun applyAction(packageName: String, action: RemovalAction): RemovalResult {
        guardTarget(packageName)?.let { return it }
        val executor = activeExecutor()
            ?: return RemovalResult.Failed(packageName, "NO_PRIVILEGE", "Shizuku or Root is not active")

        val effectiveAction = if (sdkInt < 28 && action == RemovalAction.UNINSTALL_USER_0) {
            RemovalAction.DISABLE_USER_0
        } else {
            action
        }

        val downgradedFrom = if (effectiveAction != action) action else null
        val res = executeSingle(executor, packageName, effectiveAction)
        return res.fold(
            onSuccess = { RemovalResult.Success(packageName, effectiveAction, downgradedFrom) },
            onFailure = { RemovalResult.Failed(packageName, "EXEC_FAILED", it.message ?: "Command failed") }
        )
    }

    suspend fun applyWithFallback(packageName: String, preferred: RemovalAction): RemovalResult {
        guardTarget(packageName)?.let { return it }
        val executor = activeExecutor()
            ?: return RemovalResult.Failed(packageName, "NO_PRIVILEGE", "Shizuku or Root is not active")

        val chain = buildFallbackChain(preferred)
        var lastError = "Unknown error"
        for (attempt in chain) {
            val res = executeSingle(executor, packageName, attempt)
            if (res.isSuccess) {
                val downgraded = if (attempt != preferred) preferred else null
                return RemovalResult.Success(packageName, attempt, downgraded)
            }
            lastError = res.exceptionOrNull()?.message ?: lastError
        }
        return RemovalResult.Failed(packageName, "ALL_FALLBACKS_FAILED", lastError)
    }

    suspend fun restorePackage(packageName: String, previousAction: RemovalAction): RemovalResult {
        if (!PackageNameValidator.isValid(packageName)) {
            return RemovalResult.BlockedBySafety(packageName, "Invalid package name")
        }
        val executor = activeExecutor()
            ?: return RemovalResult.Failed(packageName, "NO_PRIVILEGE", "Shizuku or Root is not active")

        return executor.restoreForUser0(packageName, previousAction, sdkInt).fold(
            onSuccess = { RemovalResult.Success(packageName, previousAction) },
            onFailure = { RemovalResult.Failed(packageName, "RESTORE_FAILED", it.message ?: "Restore failed") }
        )
    }

    private fun guardTarget(packageName: String): RemovalResult.BlockedBySafety? {
        if (!PackageNameValidator.isValid(packageName)) {
            return RemovalResult.BlockedBySafety(packageName, "Invalid package name format")
        }
        if (CoreOsAllowlist.isProtected(packageName)) {
            return RemovalResult.BlockedBySafety(packageName, "Protected Core OS package")
        }
        return null
    }

    private fun buildFallbackChain(preferred: RemovalAction): List<RemovalAction> {
        val start = if (sdkInt < 28 && preferred == RemovalAction.UNINSTALL_USER_0) {
            RemovalAction.DISABLE_USER_0
        } else {
            preferred
        }
        return when (start) {
            RemovalAction.UNINSTALL_USER_0 -> listOf(
                RemovalAction.UNINSTALL_USER_0,
                RemovalAction.DISABLE_USER_0,
                RemovalAction.RESTRICT_BACKGROUND
            )
            RemovalAction.DISABLE_USER_0 -> listOf(
                RemovalAction.DISABLE_USER_0,
                RemovalAction.RESTRICT_BACKGROUND
            )
            RemovalAction.RESTRICT_BACKGROUND -> listOf(RemovalAction.RESTRICT_BACKGROUND)
        }
    }

    private suspend fun executeSingle(
        executor: PrivilegedActionExecutor,
        packageName: String,
        action: RemovalAction
    ): Result<Unit> = when (action) {
        RemovalAction.UNINSTALL_USER_0 -> executor.uninstallForUser0(packageName)
        RemovalAction.DISABLE_USER_0 -> executor.disableForUser0(packageName)
        RemovalAction.RESTRICT_BACKGROUND -> executor.restrictBackgroundForUser0(packageName, sdkInt)
    }
}
