# Spec Delta: Regional Carrier Compound Prefixes & Honor ADB Guide Tip — V1.2

Status: implemented

## Objective
1. Expand `assets/bloat_db.json` with regional carrier compound package prefixes (e.g., `com.clarocolombia.`, `com.clarodrive.`, `com.claropayco.`, `com.clarovideo.`, `com.claromusica.`, `com.claroargentina.`, `com.clarochile.`, `com.claroperu.`, `com.claroecuador.`, `com.clarobrasil.`, `com.movistarco.`, `com.tigocolombia.`, `com.tigomoney.`) discovered during live testing on Honor `BRP-NX3`.
2. Add the Honor/Huawei MagicOS/EMUI tip (*"Allow ADB debugging in charge only mode"*) to the bilingual Shizuku setup guide so Shizuku does not stop when unplugging USB.
3. Explicitly preserve two-layer `CoreOsAllowlist` protection so OS-persistent/privileged packages remain strictly untouched.
4. Bump `versionCode = 3`, `versionName = "1.2.0"`.

## Success Criteria
- `CarrierDetectorTest` verifies case-insensitive matching of `com.claroColombia.contenedor`, `com.clarocolombia.miclaro`, `com.clarodrive.android`, and `com.claropayco.aplicacion` as `RECOMMENDED`, with zero overlap with `CoreOsAllowlist`.
- `./gradlew testDebugUnitTest assembleDebug` passes cleanly with zero `INTERNET` permission.
- APK installed/updated on connected Honor (`BRP-NX3`) and copied to `/sdcard/Download/TrashRemoval-v1.2.apk`.
