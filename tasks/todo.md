# Tasks: Trash Removal — V1

- [x] Task 1: Scaffold Gradle Android project, Manifest, AIDL, GPL-3.0 LICENSE, and bilingual string resources
  - Acceptance: Project configures with local JDK 17 + Android SDK 34; `allowBackup="false"`; `INTERNET` stripped; EN/ES strings present.
  - Verify: `./gradlew tasks` succeeds.
  - Files: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/aidl/org/trashremoval/app/engine/ITrashRemovalUserService.aidl`, `LICENSE`

- [x] Task 2: Implement `carrier-detector` module and bundled global `assets/bloat_db.json`
  - Acceptance: Two-layer `CoreOsAllowlist`, global carrier + silent installer + OEM telemetry DB, safe dynamic heuristics capped at `ADVANCED`/`DISABLE_USER_0`, zero `READ_PHONE_STATE`.
  - Verify: `./gradlew testDebugUnitTest --tests "*detector*"` passes including zero-overlap DB test.
  - Files: `app/src/main/assets/bloat_db.json`, `app/src/main/java/org/trashremoval/app/detector/*`, `app/src/test/java/org/trashremoval/app/detector/*`

- [x] Task 3: Implement `privilege-engine` module (Shizuku `UserService` + opt-in Root + API 24–27 guard)
  - Acceptance: Typed-only AIDL, regex + allowlist enforced client-side and service-side, 20s subprocess timeout, `--user 0` scope, tiered fallback, 1-tap restore.
  - Verify: `./gradlew testDebugUnitTest --tests "*engine*"` passes.
  - Files: `app/src/main/java/org/trashremoval/app/engine/*`, `app/src/test/java/org/trashremoval/app/engine/*`

- [x] Task 4: Implement `persistence-watchdog` module (WatchlistRepository, DriftDetector, WatchdogWorker, WatchdogReceiver)
  - Acceptance: Atomic JSON store with Mutex & 500-entry/256KB cap, drift detection, silent re-clean or `FLAG_IMMUTABLE` notification, `BOOT_COMPLETED`/`MY_PACKAGE_REPLACED` action-validated receiver.
  - Verify: `./gradlew testDebugUnitTest --tests "*watchdog*"` passes.
  - Files: `app/src/main/java/org/trashremoval/app/watchdog/*`, `app/src/test/java/org/trashremoval/app/watchdog/*`

- [x] Task 5: Implement `ui-experience` module (Compose Material 3 bilingual UI + MainViewModel + MainActivity)
  - Acceptance: Home/Shizuku guide, Scan & 3-mode Decision screen (Remove All / Customize with Advanced warning / Do Nothing honest summary), Live Visual Cleaning screen, History & 1-Tap Restore screen.
  - Verify: `./gradlew testDebugUnitTest --tests "*ui*"` passes.
  - Files: `app/src/main/java/org/trashremoval/app/ui/*`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-es/strings.xml`, `app/src/test/java/org/trashremoval/app/ui/*`

- [x] Task 6: Subagent security audit, code review, full APK compilation, manifest permission verification, and transfer to Samsung Downloads
  - Acceptance: `security-auditor` and `code-reviewer` sign off; `./gradlew testDebugUnitTest assembleDebug` passes; APK has no `INTERNET`/`READ_PHONE_STATE`; APK pushed to `/sdcard/Download/TrashRemoval-v1.0.apk`.
  - Verify: `adb shell ls -lh /sdcard/Download/TrashRemoval-v1.0.apk` confirms transfer.
  - Files: `app/build/outputs/apk/debug/app-debug.apk`
