package org.trashremoval.app.engine

import org.trashremoval.app.detector.RemovalAction

enum class PrivilegeBackendStatus {
    SHIZUKU_READY,
    SHIZUKU_PERMISSION_REQUIRED,
    SHIZUKU_NOT_RUNNING,
    SHIZUKU_NOT_INSTALLED,
    ROOT_READY,
    NONE
}

sealed interface RemovalResult {
    data class Success(
        val packageName: String,
        val appliedAction: RemovalAction,
        val downgradedFrom: RemovalAction? = null
    ) : RemovalResult

    data class BlockedBySafety(
        val packageName: String,
        val reason: String
    ) : RemovalResult

    data class Failed(
        val packageName: String,
        val errorCode: String,
        val message: String
    ) : RemovalResult
}

data class CommandOutput(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val isSuccess: Boolean
        get() = exitCode == 0 && !combined.contains("Failure", ignoreCase = true)

    val combined: String
        get() = buildString {
            if (stdout.isNotBlank()) append(stdout.trim())
            if (stderr.isNotBlank()) {
                if (isNotEmpty()) append(" | ")
                append(stderr.trim())
            }
        }
}

/**
 * Low-level privileged executor abstraction (implemented by ShizukuExecutor, RootExecutor, or Fake in tests).
 */
interface PrivilegedActionExecutor {
    suspend fun isReady(): Boolean
    suspend fun uninstallForUser0(packageName: String): Result<Unit>
    suspend fun disableForUser0(packageName: String): Result<Unit>
    suspend fun restrictBackgroundForUser0(packageName: String, sdkInt: Int): Result<Unit>
    suspend fun restoreForUser0(packageName: String, action: RemovalAction, sdkInt: Int): Result<Unit>
}
