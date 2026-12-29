package org.trashremoval.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.trashremoval.app.R
import org.trashremoval.app.detector.DetectedTrashItem
import org.trashremoval.app.detector.RemovalAction
import org.trashremoval.app.detector.RiskLevel
import org.trashremoval.app.detector.TrashCategory
import org.trashremoval.app.engine.PrivilegeBackendStatus
import org.trashremoval.app.watchdog.WatchlistEntry
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashRemovalRoot(
    state: TrashRemovalUiState,
    onSelectTab: (AppTab) -> Unit,
    onGrantShizuku: () -> Unit,
    onRefreshStatus: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onToggleRoot: (Boolean) -> Unit,
    onScanDevice: () -> Unit,
    onRecleanDrift: () -> Unit,
    onTogglePackage: (String) -> Unit,
    onSetFilter: (CategoryFilter) -> Unit,
    onSetSearch: (String) -> Unit,
    onCleanAllRecommended: () -> Unit,
    onRequestCleanSelected: () -> Unit,
    onConfirmAdvanced: () -> Unit,
    onChooseDoNothing: () -> Unit,
    onDismissOverlay: (Boolean) -> Unit,
    onRestoreEntry: (WatchlistEntry) -> Unit,
    onToggleRestoreSelection: (String) -> Unit,
    onSelectAllRestore: () -> Unit,
    onClearRestoreSelection: () -> Unit,
    onRestoreAll: () -> Unit,
    onRestoreSelected: () -> Unit
) {
    val isSpanish = Locale.getDefault().language.equals("es", ignoreCase = true)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.activeTab == AppTab.HOME,
                    onClick = { onSelectTab(AppTab.HOME) },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_home)) }
                )
                NavigationBarItem(
                    selected = state.activeTab == AppTab.SCAN,
                    onClick = { onSelectTab(AppTab.SCAN) },
                    icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_scan)) }
                )
                NavigationBarItem(
                    selected = state.activeTab == AppTab.HISTORY,
                    onClick = { onSelectTab(AppTab.HISTORY) },
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_history)) }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (state.activeTab) {
                AppTab.HOME -> HomeScreen(
                    state = state,
                    onGrantShizuku = onGrantShizuku,
                    onRefreshStatus = onRefreshStatus,
                    onOpenExternalUrl = onOpenExternalUrl,
                    onToggleRoot = onToggleRoot,
                    onScanDevice = onScanDevice,
                    onRecleanDrift = onRecleanDrift
                )
                AppTab.SCAN -> ScanDecisionScreen(
                    state = state,
                    isSpanish = isSpanish,
                    onScanDevice = onScanDevice,
                    onTogglePackage = onTogglePackage,
                    onSetFilter = onSetFilter,
                    onSetSearch = onSetSearch,
                    onCleanAllRecommended = onCleanAllRecommended,
                    onRequestCleanSelected = onRequestCleanSelected,
                    onChooseDoNothing = onChooseDoNothing
                )
                AppTab.HISTORY -> HistoryRestoreScreen(
                    entries = state.watchlist,
                    selectedPackages = state.selectedRestorePackages,
                    backendReady = state.backendStatus == PrivilegeBackendStatus.SHIZUKU_READY ||
                        state.backendStatus == PrivilegeBackendStatus.ROOT_READY,
                    onToggleSelection = onToggleRestoreSelection,
                    onSelectAll = onSelectAllRestore,
                    onClearSelection = onClearRestoreSelection,
                    onRestoreAll = onRestoreAll,
                    onRestoreSelected = onRestoreSelected,
                    onRestoreEntry = onRestoreEntry
                )
            }

            when (val overlay = state.overlay) {
                ActiveOverlay.None -> Unit
                is ActiveOverlay.ConfirmAdvanced -> {
                    AlertDialog(
                        onDismissRequest = { onDismissOverlay(false) },
                        icon = { Icon(Icons.Default.Warning, contentDescription = null) },
                        title = { Text(stringResource(R.string.advanced_warning_title)) },
                        text = {
                            Text(stringResource(R.string.advanced_warning_body, overlay.advancedCount))
                        },
                        confirmButton = {
                            Button(onClick = onConfirmAdvanced) {
                                Text(stringResource(R.string.btn_confirm))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { onDismissOverlay(false) }) {
                                Text(stringResource(R.string.btn_cancel))
                            }
                        }
                    )
                }
                is ActiveOverlay.LiveCleaning -> {
                    LiveCleaningDialog(
                        items = overlay.items,
                        isFinished = overlay.isFinished,
                        mode = overlay.mode,
                        onDismiss = { onDismissOverlay(false) }
                    )
                }
                is ActiveOverlay.DoNothingSummary -> {
                    AlertDialog(
                        onDismissRequest = { onDismissOverlay(true) },
                        icon = { Icon(Icons.Default.Shield, contentDescription = null) },
                        title = { Text(stringResource(R.string.do_nothing_title)) },
                        text = {
                            Text(stringResource(R.string.do_nothing_body, overlay.activeTrashCount))
                        },
                        confirmButton = {
                            Button(onClick = { onDismissOverlay(true) }) {
                                Text(stringResource(R.string.btn_back_home))
                            }
                        }
                    )
                }
            }
        }
    }
}

private const val SHIZUKU_URL_SITE = "https://shizuku.rikka.app/download/"
private const val SHIZUKU_URL_PLAY = "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api"
private const val SHIZUKU_URL_GITHUB = "https://github.com/RikkaApps/Shizuku/releases"

@Composable
private fun HomeScreen(
    state: TrashRemovalUiState,
    onGrantShizuku: () -> Unit,
    onRefreshStatus: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onToggleRoot: (Boolean) -> Unit,
    onScanDevice: () -> Unit,
    onRecleanDrift: () -> Unit
) {
    val isReady = state.backendStatus == PrivilegeBackendStatus.SHIZUKU_READY ||
        state.backendStatus == PrivilegeBackendStatus.ROOT_READY
    var showGuide by remember(isReady) { mutableStateOf(!isReady) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.driftedEntries.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.watchdog_drift_banner, state.driftedEntries.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRecleanDrift,
                            enabled = isReady,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(stringResource(R.string.watchdog_reclean_now))
                        }
                    }
                }
            }
        }

        item {
            val statusText = when (state.backendStatus) {
                PrivilegeBackendStatus.SHIZUKU_READY -> stringResource(R.string.status_shizuku_ready)
                PrivilegeBackendStatus.ROOT_READY -> stringResource(R.string.status_root_ready)
                PrivilegeBackendStatus.SHIZUKU_PERMISSION_REQUIRED -> stringResource(R.string.status_shizuku_perm)
                PrivilegeBackendStatus.SHIZUKU_NOT_RUNNING -> stringResource(R.string.status_shizuku_stopped)
                PrivilegeBackendStatus.SHIZUKU_NOT_INSTALLED,
                PrivilegeBackendStatus.NONE -> stringResource(R.string.status_shizuku_missing)
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isReady) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isReady) Icons.Default.CheckCircle else Icons.Default.Security,
                            contentDescription = null,
                            tint = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.backendStatus == PrivilegeBackendStatus.SHIZUKU_PERMISSION_REQUIRED) {
                            Button(onClick = onGrantShizuku) {
                                Text(stringResource(R.string.btn_grant_shizuku))
                            }
                        }
                        OutlinedButton(onClick = onRefreshStatus) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_refresh_status))
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { showGuide = !showGuide },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (showGuide) stringResource(R.string.btn_toggle_guide_hide)
                            else stringResource(R.string.btn_toggle_guide_show)
                        )
                    }

                    AnimatedVisibility(visible = showGuide) {
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text(
                                text = stringResource(R.string.setup_guide_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.setup_guide_steps),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.shizuku_download_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    AssistChip(
                                        onClick = { onOpenExternalUrl(SHIZUKU_URL_SITE) },
                                        leadingIcon = {
                                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(stringResource(R.string.btn_shizuku_site)) }
                                    )
                                }
                                item {
                                    AssistChip(
                                        onClick = { onOpenExternalUrl(SHIZUKU_URL_PLAY) },
                                        leadingIcon = {
                                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(stringResource(R.string.btn_shizuku_play)) }
                                    )
                                }
                                item {
                                    AssistChip(
                                        onClick = { onOpenExternalUrl(SHIZUKU_URL_GITHUB) },
                                        leadingIcon = {
                                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(stringResource(R.string.btn_shizuku_github)) }
                                    )
                                }
                            }
                        }
                    }

                    if (state.isSuAvailable) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.btn_enable_root),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = state.isRootOptedIn,
                                onCheckedChange = onToggleRoot
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onScanDevice,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !state.isScanning
            ) {
                if (state.isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_scan_device), fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.watchdog_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.watchdog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ScanDecisionScreen(
    state: TrashRemovalUiState,
    isSpanish: Boolean,
    onScanDevice: () -> Unit,
    onTogglePackage: (String) -> Unit,
    onSetFilter: (CategoryFilter) -> Unit,
    onSetSearch: (String) -> Unit,
    onCleanAllRecommended: () -> Unit,
    onRequestCleanSelected: () -> Unit,
    onChooseDoNothing: () -> Unit
) {
    val backendReady = state.backendStatus == PrivilegeBackendStatus.SHIZUKU_READY ||
        state.backendStatus == PrivilegeBackendStatus.ROOT_READY

    val filtered = remember(state.detectedItems, state.categoryFilter, state.searchQuery) {
        state.detectedItems.filter { item ->
            val matchesCat = when (state.categoryFilter) {
                CategoryFilter.ALL -> true
                CategoryFilter.CARRIER -> item.category == TrashCategory.CARRIER_BLOAT ||
                    item.category == TrashCategory.CARRIER_PARTNER_APP
                CategoryFilter.INSTALLERS -> item.category == TrashCategory.SILENT_INSTALLER
                CategoryFilter.TELEMETRY -> item.category == TrashCategory.OEM_TELEMETRY
            }
            val q = state.searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                item.displayName.lowercase().contains(q) ||
                item.packageName.lowercase().contains(q) ||
                item.carrierHint.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    val recommendedCount = state.detectedItems.count { it.riskLevel == RiskLevel.RECOMMENDED }
    val selectedCount = state.selectedPackages.size

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.scan_summary_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onScanDevice) {
                    Text(stringResource(R.string.btn_rescan))
                }
            }

            if (!state.activeCarrierLabel.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.scan_carrier_detected, state.activeCarrierLabel),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSetSearch,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
            )

            Spacer(Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.categoryFilter == CategoryFilter.ALL,
                        onClick = { onSetFilter(CategoryFilter.ALL) },
                        label = { Text(stringResource(R.string.filter_all)) }
                    )
                }
                item {
                    FilterChip(
                        selected = state.categoryFilter == CategoryFilter.CARRIER,
                        onClick = { onSetFilter(CategoryFilter.CARRIER) },
                        label = { Text(stringResource(R.string.filter_carrier)) }
                    )
                }
                item {
                    FilterChip(
                        selected = state.categoryFilter == CategoryFilter.INSTALLERS,
                        onClick = { onSetFilter(CategoryFilter.INSTALLERS) },
                        label = { Text(stringResource(R.string.filter_installers)) }
                    )
                }
                item {
                    FilterChip(
                        selected = state.categoryFilter == CategoryFilter.TELEMETRY,
                        onClick = { onSetFilter(CategoryFilter.TELEMETRY) },
                        label = { Text(stringResource(R.string.filter_telemetry)) }
                    )
                }
            }
        }

        if (state.isScanning) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.scan_none_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.packageName }) { item ->
                    TrashItemCard(
                        item = item,
                        isSpanish = isSpanish,
                        checked = item.packageName in state.selectedPackages,
                        onToggle = { onTogglePackage(item.packageName) }
                    )
                }
            }
        }

        if (state.detectedItems.isNotEmpty()) {
            Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.decision_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = onCleanAllRecommended,
                        enabled = backendReady && recommendedCount > 0,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.decision_remove_all, recommendedCount))
                    }
                    OutlinedButton(
                        onClick = onRequestCleanSelected,
                        enabled = backendReady && selectedCount > 0,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.decision_customize, selectedCount))
                    }
                    TextButton(
                        onClick = onChooseDoNothing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.decision_do_nothing))
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashItemCard(
    item: DetectedTrashItem,
    isSpanish: Boolean,
    checked: Boolean,
    onToggle: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = checked, onCheckedChange = { onToggle() })
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }

            Row(
                modifier = Modifier.padding(start = 48.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { expanded = !expanded },
                    label = {
                        Text(
                            if (item.riskLevel == RiskLevel.RECOMMENDED) {
                                stringResource(R.string.badge_recommended)
                            } else {
                                stringResource(R.string.badge_advanced)
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
                AssistChip(
                    onClick = { expanded = !expanded },
                    label = {
                        Text(
                            when (item.recommendedAction) {
                                RemovalAction.UNINSTALL_USER_0 -> stringResource(R.string.action_uninstall)
                                RemovalAction.DISABLE_USER_0 -> stringResource(R.string.action_disable)
                                RemovalAction.RESTRICT_BACKGROUND -> stringResource(R.string.action_restrict)
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 48.dp, top = 8.dp)) {
                    Text(
                        text = item.carrierHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.descriptionForLanguage(isSpanish),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveCleaningDialog(
    items: List<CleaningItemProgress>,
    isFinished: Boolean,
    mode: OperationMode,
    onDismiss: () -> Unit
) {
    val doneCount = items.count { it.status == CleaningStepStatus.CLEANED || it.status == CleaningStepStatus.FAILED }
    val cleanedCount = items.count { it.status == CleaningStepStatus.CLEANED }
    val failedCount = items.count { it.status == CleaningStepStatus.FAILED }
    val fraction = if (items.isEmpty()) 1f else doneCount.toFloat() / items.size.toFloat()

    AlertDialog(
        onDismissRequest = { if (isFinished) onDismiss() },
        title = {
            Text(
                when {
                    mode == OperationMode.RESTORE && isFinished -> stringResource(R.string.restoring_done_title)
                    mode == OperationMode.RESTORE -> stringResource(R.string.restoring_title)
                    isFinished -> stringResource(R.string.cleaning_done_title)
                    else -> stringResource(R.string.cleaning_title)
                }
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (isFinished) {
                    Text(
                        text = if (mode == OperationMode.RESTORE) {
                            stringResource(R.string.restoring_summary, cleanedCount, failedCount)
                        } else {
                            stringResource(R.string.cleaning_summary, cleanedCount, failedCount)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                }
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.packageName }) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (item.status) {
                                CleaningStepStatus.PENDING -> Icon(
                                    Icons.Default.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CleaningStepStatus.WORKING -> CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                CleaningStepStatus.CLEANED -> Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                CleaningStepStatus.FAILED -> Icon(
                                    Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.detail.isNotBlank()) {
                                    Text(
                                        text = item.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isFinished) {
                Button(onClick = onDismiss) {
                    Text(stringResource(R.string.btn_back_home))
                }
            }
        }
    )
}

@Composable
private fun HistoryRestoreScreen(
    entries: List<WatchlistEntry>,
    selectedPackages: Set<String>,
    backendReady: Boolean,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onRestoreAll: () -> Unit,
    onRestoreSelected: () -> Unit,
    onRestoreEntry: (WatchlistEntry) -> Unit
) {
    if (entries.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.history_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.history_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onSelectAll) {
                        Text(stringResource(R.string.btn_select_all))
                    }
                    TextButton(onClick = onClearSelection) {
                        Text(stringResource(R.string.btn_clear_selection))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(entries, key = { it.packageName }) { entry ->
                    val checked = entry.packageName in selectedPackages
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onToggleSelection(entry.packageName) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleSelection(entry.packageName) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.carrierHint.isNotBlank()) {
                                    Text(
                                        text = entry.carrierHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            OutlinedButton(
                                onClick = { onRestoreEntry(entry) },
                                enabled = backendReady,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.btn_restore))
                            }
                        }
                    }
                }
            }

            Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRestoreAll,
                        enabled = backendReady && entries.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_restore_all, entries.size))
                    }
                    OutlinedButton(
                        onClick = onRestoreSelected,
                        enabled = backendReady && selectedPackages.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.btn_restore_selected, selectedPackages.size))
                    }
                }
            }
        }
    }
}
