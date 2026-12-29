package org.trashremoval.app.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import org.trashremoval.app.R
import org.trashremoval.app.TrashRemovalApp
import org.trashremoval.app.watchdog.WatchdogNotifier
import rikka.shizuku.Shizuku

class TrashRemovalAndroidViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TrashRemovalApp

    val stateHolder = TrashRemovalViewModel(
        carrierDetector = app.carrierDetector,
        privilegeEngine = app.privilegeEngine,
        watchlistRepository = app.watchlistRepository,
        driftDetector = app.driftDetector,
        installedPackagesProvider = { app.packageScanner.collectInstalledPackages() },
        carrierContextProvider = { app.packageScanner.collectActiveCarrierContext() },
        suPresentProvider = { app.rootExecutor.isSuBinaryPresent() },
        rootOptInSetter = { app.isRootOptedIn = it },
        rootOptInGetter = { app.isRootOptedIn }
    )

    override fun onCleared() {
        super.onCleared()
        stateHolder.clear()
    }
}

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: TrashRemovalViewModel

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, _ ->
        viewModel.refreshAll()
    }

    private val shizukuBinderReceivedListener = Shizuku.OnBinderReceivedListener {
        viewModel.refreshAll()
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional permission */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as TrashRemovalApp
        val holder = ViewModelProvider(this)[TrashRemovalAndroidViewModel::class.java]
        viewModel = holder.stateHolder
        handleDriftIntent(intent)

        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.addBinderReceivedListenerSticky(shizukuBinderReceivedListener)
        requestOptionalNotificationPermission()

        setContent {
            TrashRemovalTheme {
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.statusMessage) {
                    val msg = state.statusMessage ?: return@LaunchedEffect
                    Toast.makeText(
                        this@MainActivity,
                        if (msg.startsWith("Error:")) msg else getString(R.string.restored_toast, msg),
                        Toast.LENGTH_SHORT
                    ).show()
                    viewModel.clearStatusMessage()
                }

                TrashRemovalRoot(
                    state = state,
                    onSelectTab = viewModel::selectTab,
                    onGrantShizuku = { app.shizukuExecutor.requestPermission() },
                    onRefreshStatus = viewModel::refreshAll,
                    onOpenExternalUrl = ::openExternalUrl,
                    onToggleRoot = viewModel::toggleRootOptIn,
                    onScanDevice = { viewModel.scanDevice(switchToScanTab = true) },
                    onRecleanDrift = viewModel::recleanDriftedEntries,
                    onTogglePackage = viewModel::togglePackageSelection,
                    onSetFilter = viewModel::setCategoryFilter,
                    onSetSearch = viewModel::setSearchQuery,
                    onCleanAllRecommended = viewModel::cleanAllRecommended,
                    onRequestCleanSelected = viewModel::requestCleanSelected,
                    onConfirmAdvanced = viewModel::confirmCleanSelectedAfterWarning,
                    onChooseDoNothing = viewModel::chooseDoNothing,
                    onDismissOverlay = viewModel::dismissOverlay,
                    onRestoreEntry = viewModel::restoreEntry,
                    onToggleRestoreSelection = viewModel::toggleRestoreSelection,
                    onSelectAllRestore = viewModel::selectAllForRestore,
                    onClearRestoreSelection = viewModel::clearRestoreSelection,
                    onRestoreAll = viewModel::restoreAllEntries,
                    onRestoreSelected = viewModel::restoreSelectedEntries
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDriftIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.removeBinderReceivedListener(shizukuBinderReceivedListener)
        if (!isChangingConfigurations) {
            (application as TrashRemovalApp).shizukuExecutor.unbindIfNeeded()
        }
    }

    private fun openExternalUrl(url: String) {
        val uri = Uri.parse(url)
        if (uri.scheme != "https") return
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        runCatching {
            startActivity(intent)
        }.onFailure {
            Toast.makeText(this, getString(R.string.error_no_browser), Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleDriftIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(WatchdogNotifier.EXTRA_OPEN_DRIFT, false) == true) {
            viewModel.selectTab(AppTab.HOME)
            viewModel.refreshAll()
        }
    }

    private fun requestOptionalNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
