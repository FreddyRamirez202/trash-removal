package org.trashremoval.app.engine

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.trashremoval.app.BuildConfig
import org.trashremoval.app.detector.RemovalAction
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

class ShizukuExecutor(private val context: Context) : PrivilegedActionExecutor {

    private val bindMutex = Mutex()
    @Volatile
    private var boundService: ITrashRemovalUserService? = null
    @Volatile
    private var activeConnection: ServiceConnection? = null

    fun checkStatus(): PrivilegeBackendStatus {
        val shizukuInstalled = isShizukuManagerInstalled()
        if (!Shizuku.pingBinder()) {
            return if (shizukuInstalled) {
                PrivilegeBackendStatus.SHIZUKU_NOT_RUNNING
            } else {
                PrivilegeBackendStatus.SHIZUKU_NOT_INSTALLED
            }
        }
        return try {
            if (Shizuku.isPreV11()) {
                PrivilegeBackendStatus.SHIZUKU_NOT_RUNNING
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                PrivilegeBackendStatus.SHIZUKU_READY
            } else {
                PrivilegeBackendStatus.SHIZUKU_PERMISSION_REQUIRED
            }
        } catch (_: Throwable) {
            PrivilegeBackendStatus.SHIZUKU_NOT_RUNNING
        }
    }

    fun requestPermission(requestCode: Int = 1001) {
        if (Shizuku.pingBinder() && !Shizuku.isPreV11()) {
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(requestCode)
            }
        }
    }

    override suspend fun isReady(): Boolean = checkStatus() == PrivilegeBackendStatus.SHIZUKU_READY

    private suspend fun getOrBindService(): ITrashRemovalUserService? = bindMutex.withLock {
        val existing = boundService
        if (existing != null && existing.asBinder().isBinderAlive) {
            return@withLock existing
        }
        if (!isReady()) return@withLock null

        val userServiceArgs = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, TrashRemovalUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("trash_service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

        withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine { cont ->
                val conn = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                        val iface = ITrashRemovalUserService.Stub.asInterface(service)
                        boundService = iface
                        if (cont.isActive) {
                            cont.resume(iface)
                        }
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        boundService = null
                    }
                }
                activeConnection = conn
                cont.invokeOnCancellation {
                    runCatching { Shizuku.unbindUserService(userServiceArgs, conn, true) }
                    if (activeConnection === conn) {
                        activeConnection = null
                        boundService = null
                    }
                }
                try {
                    Shizuku.bindUserService(userServiceArgs, conn)
                } catch (_: Throwable) {
                    if (cont.isActive) {
                        cont.resume(null)
                    }
                }
            }
        }
    }

    fun unbindIfNeeded() {
        val conn = activeConnection ?: return
        val userServiceArgs = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, TrashRemovalUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("trash_service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

        runCatching { Shizuku.unbindUserService(userServiceArgs, conn, true) }
        boundService = null
        activeConnection = null
    }

    override suspend fun uninstallForUser0(packageName: String): Result<Unit> =
        executeServiceCall { it.uninstallForUser0(packageName) }

    override suspend fun disableForUser0(packageName: String): Result<Unit> =
        executeServiceCall { it.disableForUser0(packageName) }

    override suspend fun restrictBackgroundForUser0(packageName: String, sdkInt: Int): Result<Unit> =
        executeServiceCall { it.restrictBackgroundForUser0(packageName, sdkInt) }

    override suspend fun restoreForUser0(packageName: String, action: RemovalAction, sdkInt: Int): Result<Unit> =
        executeServiceCall { it.restoreForUser0(packageName, action.name, sdkInt) }

    private suspend fun executeServiceCall(
        call: (ITrashRemovalUserService) -> String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val svc = getOrBindService()
            ?: return@withContext Result.failure(IllegalStateException("Shizuku service unavailable"))
        try {
            val response = call(svc)
            if (response == "OK") {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException(response.removePrefix("ERR:")))
            }
        } catch (t: Throwable) {
            boundService = null
            Result.failure(t)
        }
    }

    private fun isShizukuManagerInstalled(): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        }.getOrDefault(false)
    }
}
