# Spec: Trash Removal — V1

## Objective
Build **Trash Removal**, an open-source (GPLv3), offline-first Android APK that detects and removes carrier/operator bloatware, silent app installers (Digital Turbine / DT Ignite, ironSource Aura / AppCloud), and safe-to-remove OEM telemetry/ads (Xiaomi/Redmi/POCO, Honor/Huawei, Samsung, Motorola, etc.) worldwide—**without touching the core OS** and **without requiring root**.

Users get a clean, visual, bilingual (Spanish & English) Material 3 interface where they:
1. See every detected piece of carrier/telemetry bloatware explained in plain language.
2. Choose explicitly before any action: **Remove all recommended trash**, **Customize (keep specific apps)**, or **Do nothing (leave device untouched)**.
3. Watch in real time what is being removed/disabled, with full **1-tap restore** history.
4. Stay protected against reboots, security patches, and OTA updates via a **Persistence Watchdog** that detects reactivated packages and re-cleans them automatically (Root / active Shizuku) or via a 1-tap alert (post-reboot non-root Shizuku).

## Tech Stack
- **Language:** Kotlin 2.0.x (JVM target 17)
- **Android SDK:** `minSdk = 24` (Android 7.0 Nougat), `compileSdk = 34`, `targetSdk = 34`
- **Build System:** Gradle 8.7+ with Android Gradle Plugin (AGP) 8.5.x, Kotlin DSL (`build.gradle.kts`)
- **UI:** Jetpack Compose + Material 3 (`material3`), Navigation Compose, Lifecycle ViewModel Compose
- **Privilege Backends:**
  - Primary: **Shizuku API** (`dev.rikka.shizuku:api` + `dev.rikka.shizuku:provider`, `UserService` over Binder + `HiddenApiBypass` / shell fallback)
  - Optional Auto-Boost: **Root (`su`)** when already present on the device
- **Persistence & Background:** Room (or DataStore + SQLite/JSON atomic store) + AndroidX WorkManager + BroadcastReceivers (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `PACKAGE_ADDED`, `PACKAGE_CHANGED`)
- **Serialization:** `kotlinx.serialization.json` for bundled worldwide carrier/OEM bloatware database (`assets/bloat_db.json`)
- **Testing:** JUnit 4/5, Kotlin Coroutines Test, Robolectric / MockK for unit & Android framework tests

## Commands
```bash
# Configure local toolchain (JDK 17 + Android SDK 34)
export JAVA_HOME=/home/alex/.local/android-toolchain/jdk-17
export ANDROID_HOME=/home/alex/.local/android-toolchain/android-sdk
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

# Unit tests
./gradlew testDebugUnitTest

# Lint & static checks
./gradlew lintDebug

# Build debug APK
./gradlew assembleDebug

# Build release unsigned/signed APK
./gradlew assembleRelease

# Install on connected device via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Project Structure
```text
trash-removal/
├── .specify/                         # Spec Kit constitution, templates, scripts
├── SPEC.md                           # Master V1 specification (this file)
├── spec/
│   ├── capability-map.md             # Approved module map & dependency order
│   ├── SPEC-carrier-detector.md      # Module 1: Global carrier & telemetry detector
│   ├── SPEC-privilege-engine.md      # Module 2: Shizuku + Root safe executor
│   ├── SPEC-persistence-watchdog.md  # Module 3: Watchlist & OTA/reboot guardian
│   └── SPEC-ui-experience.md         # Module 4: Compose Material 3 bilingual UI
├── tasks/
│   ├── plan.md                       # Technical implementation plan (Phase 2)
│   └── todo.md                       # Ordered verifiable tasks (Phase 3)
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── assets/bloat_db.json  # Curated worldwide carrier + OEM telemetry DB
│       │   ├── res/values/           # English strings
│       │   ├── res/values-es/        # Spanish strings
│       │   └── java/org/trashremoval/app/
│       │       ├── detector/         # carrier-detector module
│       │       ├── engine/           # privilege-engine module + Shizuku UserService
│       │       ├── watchdog/         # persistence-watchdog module
│       │       └── ui/               # ui-experience module (screens, theme, components)
│       └── test/java/org/trashremoval/app/
│           ├── detector/
│           ├── engine/
│           ├── watchdog/
│           └── ui/
├── LICENSE                           # GPL-3.0
└── README.md
```

## Code Style
- Kotlin idiomatic style, immutable `data class` models, sealed interfaces for UI states and action results, `StateFlow` for reactive state, no blocking I/O on `Dispatchers.Main`.
- Strict input validation: every package name passed to `privilege-engine` must match `^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$` and pass `CoreOsAllowlist.isProtected(pkg) == false`.

```kotlin
sealed interface RemovalResult {
    data class Success(val packageName: String, val appliedAction: RemovalAction) : RemovalResult
    data class BlockedBySafety(val packageName: String, val reason: String) : RemovalResult
    data class Failed(val packageName: String, val errorCode: String, val message: String) : RemovalResult
}
```

## Testing Strategy
- **Unit tests (`app/src/test/`)** for every core module:
  - `carrier-detector`: verifies Core OS allowlist blocks critical packages, static DB matching across LATAM/US/EU/Asia/Africa carriers, dynamic partition (`/prism`, `/cust`, `/carrier`, `/odm`) and provenance (`com.dti.*`, `com.aura.*`) scoring, and fallback for unknown regional carriers.
  - `privilege-engine`: verifies package name sanitization (rejects shell metacharacters / injection), defense-in-depth allowlist rejection, tiered fallback (`uninstall` → `disable` → `appops`), and restore logic.
  - `persistence-watchdog`: verifies drift detection when a watchlisted package reappears, silent auto-clean dispatch when privileged backend is ready, and notification trigger when backend is inactive.
  - `ui-experience`: verifies ViewModel state transitions across all 3 user decision paths (Remove All, Customize, Do Nothing) and restore flow.
- **Verification Gate:** `./gradlew testDebugUnitTest assembleDebug` must pass with 0 errors.

## Boundaries
- **Always:**
  - Enforce `CoreOsAllowlist` (static + dynamic runtime guard) in `carrier-detector`, `privilege-engine`, AND inside `ITrashRemovalUserService` / `RootExecutor`.
  - Keep all strings localized in both `values/strings.xml` (EN) and `values-es/strings.xml` (ES).
  - Run `./gradlew testDebugUnitTest` after each module implementation and assert zero overlap between `bloat_db.json` and `CoreOsAllowlist`.
  - Set `android:allowBackup="false"` and explicitly strip `INTERNET` via `<uses-permission android:name="android.permission.INTERNET" tools:node="remove" />`.
  - Restrict V1 manifest permissions strictly to: `QUERY_ALL_PACKAGES`, `RECEIVE_BOOT_COMPLETED`, `POST_NOTIFICATIONS` (optional runtime on API 33+), and `moe.shizuku.manager.permission.API_V23`.
  - Pin exact dependency versions (no `+` dynamic ranges) and set `isDebuggable = false` with R8 keep rules on release builds.
- **Ask first:**
  - Adding any third-party dependency not listed in Tech Stack.
  - Adding `INTERNET` permission (deferred to V2 optional DB updates).
  - Lowering `minSdk` below 24 or raising it above 24.
- **Never:**
  - Modify `/system`, `/vendor`, or any read-only OS partition.
  - Request `READ_PHONE_STATE`, `READ_PRIVILEGED_PHONE_STATE`, `ACCESS_FINE_LOCATION`, or `ACCESS_COARSE_LOCATION`.
  - Expose a generic `exec(String)` method over Shizuku AIDL or execute unvalidated shell strings.
  - Mark any Core OS, telephony, IMS, VoLTE, eSIM, SIM Toolkit, OEM security center, or SystemUI package as removable.
  - Include analytics, crash reporting SDKs, trackers, or ads.

## Success Criteria
1. `./gradlew testDebugUnitTest` and `./gradlew assembleDebug` succeed cleanly with local JDK 17 + Android SDK 34, producing an installable `app-debug.apk`.
2. `carrier-detector` recognizes major and minor carriers globally via bundled database + dynamic partition/provenance/SIM heuristics, plus safe OEM telemetry (Honor, Xiaomi/Redmi/POCO, Samsung, Motorola), while strictly blocking Core OS packages.
3. `privilege-engine` cleanly integrates Shizuku (`UserService` + `IPackageManager` / `cmd package` fallback) and optional Root (`su`), supporting uninstall (`--user 0`), disable (`disable-user`), background restriction (`appops`), and 1-tap restore (`install-existing` / `enable`).
4. `persistence-watchdog` persists user-removed packages across reboots, detects re-activation after reboot/OTA/package change, auto-re-cleans when Root or active Shizuku is available, and posts a 1-tap notification otherwise.
5. `ui-experience` presents a polished Material 3 bilingual (ES/EN) UI with clear explanations, all 3 user decision paths (Remove All / Customize / Do Nothing), live visual removal progress, and 1-tap restore.

## Out of Scope (Deferred to V2)
- **Dhizuku (Device Owner) backend:** Deferred to V2 because Device Owner provisioning requires removing all Google/work accounts; V1 prioritizes zero-wipe Shizuku + optional Root.
- **Online `uad_lists.json` auto-updater:** Deferred to V2 so V1 requires zero `INTERNET` permission for maximum privacy trust.
- **Custom user-shared community lists import/export via cloud:** Deferred to V2 (local JSON export/backup of Watchlist may be added in V2).

## Open Questions
- None blocking V1; ready for human review and approval before Phase 2 (Plan + Tasks).
