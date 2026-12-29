package org.trashremoval.app.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.trashremoval.app.detector.CoreOsAllowlist
import org.trashremoval.app.detector.RemovalAction
import java.io.File

/**
 * Optional Root (su) executor.
 * Detects su binary presence passively without executing su until user opts in.
 * Independently enforces PackageNameValidator and CoreOsAllowlist before execution.
 */
class RootExecutor(
    private val isRootOptedIn: () -> Boolean
) : PrivilegedActionExecutor {

    companion object {
        private val SU_PATHS = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/data/adb/ksu/bin/su",
            "/data/adb/ap/bin/su",
            "/data/adb/magisk/magisk"
        )
    }

    fun isSuBinaryPresent(): Boolean = SU_PATHS.any { File(it).exists() }

    override suspend fun isReady(): Boolean = withContext(Dispatchers.IO) {
        if (!isRootOptedIn() || !isSuBinaryPresent()) return@withContext false
        val out = CommandRunner.run(listOf("su", "-c", "id"))
        out.exitCode == 0 && out.stdout.contains("uid=0")
    }

    private fun validate(packageName: String, allowProtectedForRestore: Boolean = false): Result<Unit>? {
        if (!PackageNameValidator.isValid(packageName)) {
            return Result.failure(IllegalArgumentException("INVALID_PACKAGE_NAME"))
        }
        if (!allowProtectedForRestore && CoreOsAllowlist.isProtected(packageName)) {
            return Result.failure(SecurityException("CORE_OS_PROTECTED"))
        }
        return null
    }

    override suspend fun uninstallForUser0(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        validate(packageName)?.let { return@withContext it }
        runRootTemplate("pm uninstall --user 0 $packageName")
    }

    override suspend fun disableForUser0(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        validate(packageName)?.let { return@withContext it }
        runRootTemplate("pm disable-user --user 0 $packageName")
    }

    override suspend fun restrictBackgroundForUser0(packageName: String, sdkInt: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            validate(packageName)?.let { return@withContext it }
            val r1 = runRootTemplate("cmd appops set --user 0 $packageName RUN_IN_BACKGROUND ignore")
            if (sdkInt >= 28) {
                val r2 = runRootTemplate("cmd appops set --user 0 $packageName RUN_ANY_IN_BACKGROUND ignore")
                if (r2.isSuccess || r1.isSuccess) Result.success(Unit) else r2
            } else {
                r1
            }
        }

    override suspend fun restoreForUser0(packageName: String, action: RemovalAction, sdkInt: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            validate(packageName, allowProtectedForRestore = true)?.let { return@withContext it }
            when (action) {
                RemovalAction.UNINSTALL_USER_0 -> {
                    val r1 = runRootTemplate("cmd package install-existing --user 0 $packageName")
                    if (r1.isSuccess) r1 else runRootTemplate("pm install-existing $packageName")
                }
                RemovalAction.DISABLE_USER_0 -> {
                    val r1 = runRootTemplate("pm enable --user 0 $packageName")
                    if (r1.isSuccess) r1 else runRootTemplate("pm enable $packageName")
                }
                RemovalAction.RESTRICT_BACKGROUND -> {
                    val r1 = runRootTemplate("cmd appops set --user 0 $packageName RUN_IN_BACKGROUND allow")
                    if (sdkInt >= 28) {
                        val r2 = runRootTemplate("cmd appops set --user 0 $packageName RUN_ANY_IN_BACKGROUND allow")
                        if (r2.isSuccess || r1.isSuccess) Result.success(Unit) else r2
                    } else {
                        r1
                    }
                }
            }
        }

    private fun runRootTemplate(command: String): Result<Unit> {
        val out = CommandRunner.run(listOf("su", "-c", command))
        return if (out.isSuccess) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException(out.combined.ifBlank { "EXIT_${out.exitCode}" }))
        }
    }
}
