# Spec: persistence-watchdog — V1

## Objective
Keep the device clean after reboots, security patches, OTA updates, and SIM swaps by tracking every package the user chose to remove/disable in a persistent **Trash Watchlist**, automatically detecting when the system or carrier re-activates any of them, and either silently re-cleaning them (when Root or active Shizuku is available) or alerting the user for 1-tap re-cleaning (when non-root Shizuku stopped on reboot).

## Interfaces & Data Contracts
- `WatchlistEntry`: `packageName`, `displayName`, `appliedAction`, `removedAtEpochMs`, `lastVerifiedAtEpochMs`, `carrierHint`
- `DriftReport`: `reactivatedEntries: List<WatchlistEntry>`, `checkedAtEpochMs: Long`, `autoCleanedCount: Int`, `pendingManualCount: Int`
- `WatchlistRepository`: persists `List<WatchlistEntry>` atomically in app-private CE storage (`filesDir/watchlist.json` with atomic temp-file rename, `android:allowBackup="false"`, bounded cap of max 500 entries / 256 KB, and re-validation of every loaded entry against package-name regex + `CoreOsAllowlist`). All mutations and Watchdog drift checks share a `Mutex` to prevent UI Restore vs. Watchdog TOCTOU races.

## Trigger & Enforcement Flow
1. **Triggers (zero privileges required to detect drift):**
   - `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED` BroadcastReceiver (`WatchdogReceiver`, strictly validating `intent.action` and ignoring untrusted `intent.data`) → enqueues one-time `WatchdogWorker`. (`LOCKED_BOOT_COMPLETED` is intentionally omitted to avoid Direct Boot CE storage crashes.)
   - Periodic `WorkManager` job (`WatchdogWorker`, every 12 hours, battery-friendly, zero network) + foreground app resume check using `PackageManager.getChangedPackages(sequenceNumber)` on API 26+ alongside full Watchlist verification.
2. **Drift Evaluation:**
   - For each validated `WatchlistEntry`:
     - If `appliedAction == UNINSTALL_USER_0`: drift occurred if the package is once again installed & visible for User 0 (`PackageManager.getApplicationInfo` succeeds and `FLAG_INSTALLED` is set).
     - If `appliedAction == DISABLE_USER_0`: drift occurred if `ApplicationInfo.enabled == true`.
3. **Response:**
   - If `reactivatedEntries` is empty → update `lastVerifiedAtEpochMs`, stay silent.
   - If `PrivilegeEngine.checkBackendStatus()` is `ROOT_READY` (user opted in) or `SHIZUKU_READY` → acquire Watchlist `Mutex`, re-verify membership, re-apply `appliedAction` automatically for each drifted entry, and log the auto-clean event.
   - If backend is `SHIZUKU_NOT_RUNNING` / `SHIZUKU_PERMISSION_REQUIRED` → post a local high-priority notification (in EN/ES) using an explicit `Intent` + `PendingIntent.FLAG_IMMUTABLE`: *"Carrier/system update restored N removed packages — Tap to re-clean"* opening Trash Removal directly to the **Re-Clean Drift** dialog. All internal app components explicitly set `android:exported="false"`.

## Success Criteria
- Watchlist survives app restarts and device reboots.
- Unit tests verify drift detection for both re-installed (`UNINSTALL_USER_0`) and re-enabled (`DISABLE_USER_0`) packages.
- Unit tests verify silent auto-clean when privileged backend is ready, and notification dispatch when backend is unavailable.
- Removing an item via "Restore" in UI removes it from the Watchlist so the Watchdog does not re-delete it.
