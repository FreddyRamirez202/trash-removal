# Spec: privilege-engine — V1

## Objective
Execute package removal, freezing, background restriction, and restoration safely on Android 7.0–15+ (`API 24–34+`) without modifying read-only OS partitions, using **Shizuku** as the primary non-root backend and **Root (`su`)** as an optional automatic backend when present.

## Interfaces & Data Contracts
- `PrivilegeBackendStatus`: `SHIZUKU_READY`, `SHIZUKU_PERMISSION_REQUIRED`, `SHIZUKU_NOT_RUNNING`, `SHIZUKU_NOT_INSTALLED`, `ROOT_READY`, `NONE`
- `RemovalAction`:
  - `UNINSTALL_USER_0` (`pm uninstall --user 0 <pkg>` / `IPackageManager.deletePackageAsUser`)
  - `DISABLE_USER_0` (`pm disable-user --user 0 <pkg>` / `IPackageManager.setApplicationEnabledSetting`)
  - `RESTRICT_BACKGROUND` (`cmd appops set <pkg> RUN_ANY_IN_BACKGROUND ignore` + `RUN_IN_BACKGROUND ignore`)
- `PrivilegeEngine`:
  - `suspend fun checkBackendStatus(): PrivilegeBackendStatus`
  - `suspend fun applyAction(packageName: String, action: RemovalAction): RemovalResult`
  - `suspend fun applyWithFallback(packageName: String, preferred: RemovalAction): RemovalResult`
  - `suspend fun restorePackage(packageName: String, previousAction: RemovalAction): RemovalResult`

## Safety & Security Controls (Defense in Depth)
1. **Strict Package Name Validation (Client + Privileged Service):** Reject any `packageName` that does not match `^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$` or exceeds 255 characters. Validation and `CoreOsAllowlist.isProtected(packageName)` run **both** in `PrivilegeEngine` AND **inside `ITrashRemovalUserService` / `RootExecutor`** immediately before execution.
2. **Typed-Only Shizuku `UserService` Contract:**
   - `ITrashRemovalUserService` exposes **only** fixed, typed methods (`uninstallForUser0(pkg)`, `disableForUser0(pkg)`, `restrictBackgroundForUser0(pkg, sdkInt)`, `restoreForUser0(pkg, actionName, sdkInt)`, `destroy()`). **Never** expose a generic `exec(String)` method over AIDL.
   - `ITrashRemovalUserService` is NOT declared as an exported `<service>` in `AndroidManifest.xml`, and `destroy()` calls `exitProcess(0)` cleanly when unbound.
   - `ShizukuProvider` retains `android:permission="android.permission.INTERACT_ACROSS_USERS_FULL"`.
   - Every subprocess uses `ProcessBuilder` with explicit `argv` arrays, explicit `--user 0` scope (never mutating Work Profiles), a hard 20-second timeout with `destroyForcibly()`, and bounded stdout/stderr capture.
3. **API 24–27 Reversibility Guard (Android 7.0–8.1):**
   - Because `install-existing` and `RUN_ANY_IN_BACKGROUND` were introduced in Android 9 (API 28), on `API < 28` any `UNINSTALL_USER_0` request for a system/carrier app is automatically downgraded to `DISABLE_USER_0` (100% reversible via `pm enable --user 0`), and `RESTRICT_BACKGROUND` uses `RUN_IN_BACKGROUND` (adding `RUN_ANY_IN_BACKGROUND` on API 28+).
4. **Root (`su`) Optional Backend:**
   - Detect `su` binary presence on disk without executing `su` until the user explicitly opts into Root mode (prevents surprise superuser prompts).
   - Executes only closed, pre-validated command templates scoped to `--user 0` with the same 20-second timeout.
5. **1-Tap Restoration:**
   - Restores `UNINSTALL_USER_0` (API 28+) via `cmd package install-existing --user 0 <pkg>` (fallback `pm install-existing <pkg>`).
   - Restores `DISABLE_USER_0` via `pm enable --user 0 <pkg>` (fallback `pm enable <pkg>`).
   - Restores `RESTRICT_BACKGROUND` via `cmd appops set --user 0 <pkg> RUN_IN_BACKGROUND allow` (+ `RUN_ANY_IN_BACKGROUND allow` on API 28+).

## Success Criteria
- Rejects shell injection payloads (e.g. `com.foo; rm -rf /`, `com.foo$(id)`) in unit tests.
- Rejects Core OS packages even if called directly bypassing `carrier-detector`.
- Falls back cleanly from `UNINSTALL_USER_0` → `DISABLE_USER_0` → `RESTRICT_BACKGROUND` on OEM restriction errors.
- Restores any previously removed/disabled/restricted package accurately.
