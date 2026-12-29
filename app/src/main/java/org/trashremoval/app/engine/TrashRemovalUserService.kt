package org.trashremoval.app.engine

import androidx.annotation.Keep
import org.trashremoval.app.detector.CoreOsAllowlist
import org.trashremoval.app.detector.RemovalAction
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's privileged process (UID 2000).
 * Independently enforces PackageNameValidator and CoreOsAllowlist before any ProcessBuilder call.
 * Intentionally exposes NO generic shell exec() method.
 */
@Keep
class TrashRemovalUserService : ITrashRemovalUserService.Stub() {

    private fun validateTarget(packageName: String?): String? {
        if (packageName.isNullOrBlank() || !PackageNameValidator.isValid(packageName)) {
            return "ERR:INVALID_PACKAGE_NAME"
        }
        if (CoreOsAllowlist.isProtected(packageName)) {
            return "ERR:CORE_OS_PROTECTED"
        }
        return null
    }

    override fun uninstallForUser0(packageName: String?): String {
        validateTarget(packageName)?.let { return it }
        val pkg = packageName!!
        val res = CommandRunner.run(listOf("pm", "uninstall", "--user", "0", pkg))
        return if (res.isSuccess) "OK" else "ERR:${res.combined.ifBlank { "EXIT_${res.exitCode}" }}"
    }

    override fun disableForUser0(packageName: String?): String {
        validateTarget(packageName)?.let { return it }
        val pkg = packageName!!
        val res = CommandRunner.run(listOf("pm", "disable-user", "--user", "0", pkg))
        return if (res.isSuccess) "OK" else "ERR:${res.combined.ifBlank { "EXIT_${res.exitCode}" }}"
    }

    override fun restrictBackgroundForUser0(packageName: String?, sdkInt: Int): String {
        validateTarget(packageName)?.let { return it }
        val pkg = packageName!!
        val r1 = CommandRunner.run(listOf("cmd", "appops", "set", "--user", "0", pkg, "RUN_IN_BACKGROUND", "ignore"))
        if (sdkInt >= 28) {
            val r2 = CommandRunner.run(listOf("cmd", "appops", "set", "--user", "0", pkg, "RUN_ANY_IN_BACKGROUND", "ignore"))
            if (r2.isSuccess || r1.isSuccess) return "OK"
            return "ERR:${r2.combined.ifBlank { r1.combined }}"
        }
        return if (r1.isSuccess) "OK" else "ERR:${r1.combined.ifBlank { "EXIT_${r1.exitCode}" }}"
    }

    override fun restoreForUser0(packageName: String?, actionName: String?, sdkInt: Int): String {
        if (packageName.isNullOrBlank() || !PackageNameValidator.isValid(packageName)) {
            return "ERR:INVALID_PACKAGE_NAME"
        }
        val action = runCatching { RemovalAction.valueOf(actionName ?: "") }.getOrNull()
            ?: return "ERR:INVALID_ACTION"

        return when (action) {
            RemovalAction.UNINSTALL_USER_0 -> {
                val r1 = CommandRunner.run(listOf("cmd", "package", "install-existing", "--user", "0", packageName))
                if (r1.isSuccess) "OK" else {
                    val r2 = CommandRunner.run(listOf("pm", "install-existing", packageName))
                    if (r2.isSuccess) "OK" else "ERR:${r2.combined.ifBlank { r1.combined }}"
                }
            }
            RemovalAction.DISABLE_USER_0 -> {
                val r1 = CommandRunner.run(listOf("pm", "enable", "--user", "0", packageName))
                if (r1.isSuccess) "OK" else {
                    val r2 = CommandRunner.run(listOf("pm", "enable", packageName))
                    if (r2.isSuccess) "OK" else "ERR:${r2.combined.ifBlank { r1.combined }}"
                }
            }
            RemovalAction.RESTRICT_BACKGROUND -> {
                val r1 = CommandRunner.run(listOf("cmd", "appops", "set", "--user", "0", packageName, "RUN_IN_BACKGROUND", "allow"))
                if (sdkInt >= 28) {
                    val r2 = CommandRunner.run(listOf("cmd", "appops", "set", "--user", "0", packageName, "RUN_ANY_IN_BACKGROUND", "allow"))
                    if (r2.isSuccess || r1.isSuccess) "OK" else "ERR:${r2.combined}"
                } else {
                    if (r1.isSuccess) "OK" else "ERR:${r1.combined}"
                }
            }
        }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
