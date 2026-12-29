package org.trashremoval.app

import android.app.Application
import android.content.Context
import org.trashremoval.app.detector.AndroidPackageScanner
import org.trashremoval.app.detector.CarrierDetector
import org.trashremoval.app.engine.PrivilegeBackendStatus
import org.trashremoval.app.engine.PrivilegeEngine
import org.trashremoval.app.engine.RootExecutor
import org.trashremoval.app.engine.ShizukuExecutor
import org.trashremoval.app.watchdog.DriftDetector
import org.trashremoval.app.watchdog.WatchdogWorker
import org.trashremoval.app.watchdog.WatchlistRepository
import java.io.File

class TrashRemovalApp : Application() {

    lateinit var packageScanner: AndroidPackageScanner
        private set
    lateinit var carrierDetector: CarrierDetector
        private set
    lateinit var shizukuExecutor: ShizukuExecutor
        private set
    lateinit var rootExecutor: RootExecutor
        private set
    lateinit var privilegeEngine: PrivilegeEngine
        private set
    lateinit var watchlistRepository: WatchlistRepository
        private set
    lateinit var driftDetector: DriftDetector
        private set

    private val prefs by lazy {
        getSharedPreferences("trash_removal_prefs", Context.MODE_PRIVATE)
    }

    var isRootOptedIn: Boolean
        get() = prefs.getBoolean("root_opt_in", false)
        set(value) {
            prefs.edit().putBoolean("root_opt_in", value).apply()
        }

    override fun onCreate() {
        super.onCreate()
        packageScanner = AndroidPackageScanner(this)
        carrierDetector = CarrierDetector(packageScanner.loadCuratedDatabase())
        shizukuExecutor = ShizukuExecutor(this)
        rootExecutor = RootExecutor(isRootOptedIn = { isRootOptedIn })
        privilegeEngine = PrivilegeEngine(
            shizukuExecutor = shizukuExecutor,
            rootExecutor = rootExecutor,
            statusProvider = { resolveBackendStatus() }
        )
        watchlistRepository = WatchlistRepository(File(filesDir, "watchlist.json"))
        driftDetector = DriftDetector(
            watchlistRepository = watchlistRepository,
            packageStateReader = { pkg -> WatchdogWorker.readAndroidPackageState(this, pkg) },
            privilegeEngine = privilegeEngine
        )
        WatchdogWorker.schedulePeriodic(this)
    }

    suspend fun resolveBackendStatus(): PrivilegeBackendStatus {
        val shizukuStatus = shizukuExecutor.checkStatus()
        if (shizukuStatus == PrivilegeBackendStatus.SHIZUKU_READY) {
            return PrivilegeBackendStatus.SHIZUKU_READY
        }
        if (isRootOptedIn && rootExecutor.isReady()) {
            return PrivilegeBackendStatus.ROOT_READY
        }
        return shizukuStatus
    }
}
