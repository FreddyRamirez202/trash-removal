package org.trashremoval.app.watchdog

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.trashremoval.app.TrashRemovalApp
import java.util.concurrent.TimeUnit

class WatchdogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        private const val PERIODIC_WORK_NAME = "trash_removal_watchdog_periodic"
        private const val IMMEDIATE_WORK_NAME = "trash_removal_watchdog_immediate"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<WatchdogWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<WatchdogWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun readAndroidPackageState(context: Context, packageName: String): PackageInstallState {
            val pm = context.packageManager
            return try {
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(packageName, 0)
                }
                val isInstalled = (info.flags and ApplicationInfo.FLAG_INSTALLED) != 0
                if (!isInstalled) {
                    PackageInstallState.NOT_INSTALLED_FOR_USER_0
                } else if (info.enabled) {
                    PackageInstallState.INSTALLED_ENABLED
                } else {
                    PackageInstallState.INSTALLED_DISABLED
                }
            } catch (_: PackageManager.NameNotFoundException) {
                PackageInstallState.NOT_INSTALLED_FOR_USER_0
            } catch (_: Throwable) {
                PackageInstallState.NOT_INSTALLED_FOR_USER_0
            }
        }
    }

    override suspend fun doWork(): Result {
        val app = applicationContext as? TrashRemovalApp ?: return Result.success()
        val report = app.driftDetector.evaluateAndEnforce()
        if (report.pendingManualEntries.isNotEmpty()) {
            WatchdogNotifier.notifyDriftDetected(applicationContext, report.pendingManualEntries.size)
        }
        return Result.success()
    }
}
