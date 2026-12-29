# Implementation Plan: Trash Removal — V1

## Architecture & Module Dependency Graph
Build order follows `spec/capability-map.md`:
1. **Gradle & Android Scaffold (`app/`)** — Kotlin 2.0, Compose Material 3, Shizuku API + Provider, WorkManager, kotlinx.serialization, `minSdk = 24`, `compileSdk = 34`, `targetSdk = 34`, `allowBackup = false`, `INTERNET` stripped via `tools:node="remove"`, GPL-3.0 `LICENSE`.
2. **Module 1: `carrier-detector` (`org.trashremoval.app.detector`)** — `CoreOsAllowlist` (static + dynamic runtime guard), `BloatDatabase` (`assets/bloat_db.json` global carriers + silent installers + safe OEM telemetry), `CarrierDetector` (static DB + partition/provenance/SIM token heuristics capped at `ADVANCED` + `DISABLE_USER_0`).
3. **Module 2: `privilege-engine` (`org.trashremoval.app.engine`)** — `PackageNameValidator`, `ITrashRemovalUserService.aidl` (typed-only methods, no generic `exec`), `TrashRemovalUserService` (in-service regex + allowlist guard + 20s timeout + `--user 0` argv arrays + clean `destroy()`), `RootExecutor` (opt-in only), `PrivilegeEngine` (API 24–27 reversibility guard + tiered fallback `UNINSTALL_USER_0` → `DISABLE_USER_0` → `RESTRICT_BACKGROUND` + 1-tap restore).
4. **Module 3: `persistence-watchdog` (`org.trashremoval.app.watchdog`)** — `WatchlistRepository` (atomic `filesDir/watchlist.json`, max 500 entries / 256 KB, `Mutex` sync, re-validation on load), `DriftDetector` (`getChangedPackages` + Watchlist check), `WatchdogWorker` (12h periodic + boot one-shot, silent re-clean if Root/Shizuku ready, immutable PendingIntent notification otherwise), `WatchdogReceiver` (`BOOT_COMPLETED` + `MY_PACKAGE_REPLACED` with strict action validation).
5. **Module 4: `ui-experience` (`org.trashremoval.app.ui`)** — Bilingual `values/strings.xml` + `values-es/strings.xml`, Material 3 theme, `MainViewModel`, Home/Setup screen (Shizuku wizard + Xiaomi tip + Watchdog status + Drift banner), Scan & Decision screen (3 explicit modes: Remove All / Customize with Advanced warning / Do Nothing summary), Live Visual Cleaning screen, History & 1-Tap Restore screen.

## Verification Checkpoints
- **Checkpoint A:** `carrier-detector` + `privilege-engine` JVM unit tests pass (zero overlap between `bloat_db.json` and `CoreOsAllowlist`, injection rejection, API 24–27 downgrade, fallback chain).
- **Checkpoint B:** `persistence-watchdog` + `ui-experience` ViewModel unit tests pass (drift detection, auto-clean vs notification, all 3 decision paths, restore removes from watchlist).
- **Checkpoint C:** `security-auditor` and `code-reviewer` subagents review the codebase; `./gradlew testDebugUnitTest assembleDebug` passes cleanly; merged manifest verified free of `INTERNET` and `READ_PHONE_STATE`.
- **Checkpoint D:** `app-debug.apk` copied to connected Samsung device's `/sdcard/Download/TrashRemoval-v1.0.apk` via `adb push`.
