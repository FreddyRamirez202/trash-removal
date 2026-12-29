# Spec Delta: Shizuku Guide/Download Links & Batch/Selective Undo Restore — V1.1

Status: implemented

## Objective
Enhance `ui-experience` based on user testing feedback on Samsung Galaxy S25 Ultra:
1. Inside the Shizuku status card on `HomeScreen`, provide a direct step-by-step guide toggle/section AND direct external links to download Shizuku from its official website, Google Play Store, or official GitHub Releases—without adding `INTERNET` permission to Trash Removal.
2. In `HistoryRestoreScreen` (Protected / Watchlist tab), support **full ("Restore All") and selective ("Restore Selected") undo/restore** with per-item checkboxes and a live visual progress dialog, mirroring the cleaning selection UX, in addition to 1-tap single-item restore.

## Current Behavior
- [SPEC-ui-experience.md](spec/SPEC-ui-experience.md): Shows setup guide only when backend is not ready, with no download links; History screen supports only 1-tap per-item restore.

## New Behavior
- `HomeScreen` status card always includes an expandable/visible Shizuku Guide + 3 official download buttons (**Official Site**, **Google Play**, **GitHub**) launched via safe `Intent.ACTION_VIEW` with `runCatching` (no `INTERNET` permission required).
- `HistoryRestoreScreen` includes checkboxes per removed item, Select All / Clear controls, **Restore All (N)**, **Restore Selected (M)**, individual 1-tap restore, and reuses the live visual progress dialog (`LiveOperation` in `CLEAN` or `RESTORE` mode).
- `versionCode` bumped to `2` (`versionName = "1.1.0"`).

## Success Criteria
- Zero `INTERNET` permission in merged APK manifest (`aapt2 dump permissions`).
- Unit tests verify selective restore (`restoreSelected`), full restore (`restoreAll`), and watchlist cleanup after batch restore.
- `./gradlew testDebugUnitTest assembleDebug` passes with 0 failures.
- Old `/sdcard/Download/TrashRemoval-v1.0.apk` removed from connected Samsung and replaced with `/sdcard/Download/TrashRemoval-v1.1.apk`.

## Boundaries
- Inherits all V1 boundaries from [SPEC.md](SPEC.md) (strictly zero `INTERNET`, zero `READ_PHONE_STATE`, `CoreOsAllowlist` inviolable).
