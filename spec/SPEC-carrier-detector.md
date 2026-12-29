# Spec: carrier-detector — V1

## Objective
Detect carrier/operator bloatware, silent app installers, and safe-to-remove OEM telemetry/ads on any Android device worldwide—covering both well-known global operators and lesser-known regional/local carriers—while guaranteeing that Core OS packages can never be flagged for removal.

## Interfaces & Data Contracts
- **Input:** Installed packages snapshot (`InstalledPackageSnapshot`: `packageName`, `appLabel`, `sourceDir`, `isSystemApp`, `isUpdatedSystemApp`, `isEnabled`, `installerPackageName`, `initiatingPackageName`) + optional `ActiveCarrierContext` (`simOperatorMccMnc`, `carrierName`, `countryIso`).
- **Output:** `List<DetectedTrashItem>` where each item contains:
  - `packageName: String`
  - `displayName: String`
  - `category: TrashCategory` (`CARRIER_BLOAT`, `SILENT_INSTALLER`, `OEM_TELEMETRY`, `CARRIER_PARTNER_APP`)
  - `riskLevel: RiskLevel` (`RECOMMENDED`, `ADVANCED`)
  - `recommendedAction: RemovalAction` (`UNINSTALL_USER_0`, `DISABLE_USER_0`, `RESTRICT_BACKGROUND`)
  - `detectionSource: DetectionSource` (`CURATED_DB`, `PARTITION_HEURISTIC`, `INSTALLER_PROVENANCE`, `CARRIER_IDENTITY_MATCH`)
  - `reasonResKey: String` + localized plain-language explanation (EN/ES)
  - `carrierHint: String?` (e.g. `"Claro"`, `"AT&T"`, `"Digital Turbine"`, `"Xiaomi Telemetry"`, `"Honor Telemetry"`)

## Detection Pipeline
1. **Hard Gate — Two-Layer `CoreOsAllowlist` (Inviolable):**
   - **Static Allowlist:** Immediately excludes `android`, `com.android.systemui`, `com.android.phone`, `com.android.settings`, `com.android.providers.telephony`, `com.android.providers.settings`, `com.android.providers.contacts`, `com.android.providers.media`, `com.android.mms.service`, `com.android.server.telecom`, `com.android.cellbroadcastreceiver`, `com.android.emergency`, `com.android.stk`, `com.android.carrierconfig`, `com.android.carrierdefaultapp`, `com.android.euicc`, `com.android.networkstack*`, `com.android.keychain`, `com.android.certinstaller`, `com.android.packageinstaller`, `com.google.android.packageinstaller`, `com.android.permissioncontroller`, `com.google.android.permissioncontroller`, `com.google.android.gms`, `com.google.android.gsf`, `com.google.android.ims`, `com.android.vending`, `com.android.webview`, `com.google.android.webview`, IMS/VoLTE/WFC/Ril (`com.sec.imsservice`, `com.qualcomm.qti.ims`, `org.codeaurora.ims`, `com.mediatek.ims`), boot-critical OEM security managers (`com.miui.securitycenter`, `com.xiaomi.finddevice`, `com.lbe.security.miui`, `com.hihonor.systemmanager`, `com.huawei.systemmanager`, `com.coloros.safecenter`, `com.oplus.safecenter`, `com.iqoo.secure`), `moe.shizuku.privileged.api`, and Trash Removal itself (`org.trashremoval.app`).
   - **Dynamic Runtime Guard:** Excludes any installed package that (a) has `ApplicationInfo.FLAG_PERSISTENT`, (b) has `uid < 10000` or core `sharedUserId` (`android.uid.system`, `phone`, `radio`, `nfc`, `bluetooth`, `networkstack`), (c) is an RRO resource overlay, (d) declares `BIND_IMS_SERVICE`, `BIND_CARRIER_SERVICES`, `BIND_EUICC_SERVICE`, or `BIND_TELECOM_CONNECTION_SERVICE`, or (e) is the active default Launcher, Dialer, SMS app, WebView provider, or an enabled IME/keyboard.
2. **Curated Worldwide Database (`assets/bloat_db.json`):**
   - Validated at load time (regex + `CoreOsAllowlist` rejection) and verified by a mandatory unit test asserting **zero overlap** with `CoreOsAllowlist`.
   - Curated entries modeled on UAD-NG (`Carrier` + safe `Oem` telemetry/ads) covering:
     - **Global Silent Installers:** Digital Turbine (`com.dti.*`, `com.LogiaGroup.LogiaDeck`, `com.sprint.ce.updater`), ironSource Aura / AppCloud (`com.aura.*`, `com.ironsource.appcloud*`), Meta App Installer/Manager (`com.facebook.system`, `com.facebook.appmanager`, `com.facebook.services`).
     - **Americas:** Claro / América Móvil / Telcel (`com.claro.*`, `com.telcel.*`, `com.amx.*`, `com.americamovil.*`), Movistar / Telefónica (`com.movistar.*`, `com.telefonica.*`), Tigo / Millicom (`com.tigo.*`), Entel, Wom, Personal, Vivo BR, TIM, Oi, AT&T, Verizon, T-Mobile, Metro, Cricket, Dish/Boost, Rogers, Bell, Telus.
     - **Europe:** Vodafone, Orange, SFR, Bouygues, Free, Telekom/T-Mobile DE, O2, Three, EE, Swisscom, TIM IT, WindTre, Yoigo, MásMóvil, Digi, A1, KPN, Proximus, Telenor, Telia.
     - **Asia-Pacific & Middle East / Africa:** NTT Docomo, KDDI/au, SoftBank, Rakuten, SKT, KT, LG U+, Singtel, Telstra, Optus, Jio, Airtel, Vi, Globe, Smart, Telkomsel, XL, Etisalat, STC, Zain, MTN, Vodacom, Safaricom.
     - **OEM Telemetry & Ads (Honor, Xiaomi/Redmi/POCO, Samsung, Motorola, OPPO/Realme/OnePlus, Vivo):** `com.miui.msa.global`, `com.miui.analytics`, `com.xiaomi.joyose` (Advanced), `com.hihonor.hiview`, `com.hihonor.hiviewtunnel`, `com.hihonor.awareness`, `com.huawei.hiview`, `com.samsung.android.app.omcagent` (Disable recommended), `com.samsung.android.rubin.app`, `com.motorola.ccc.notification`, `com.motorola.brapps`, etc.
3. **Dynamic Multi-Signal Heuristics (Catches Unknown / Small Regional Carriers Safely):**
   - **Carrier Partition Inspection:** APKs residing in dedicated carrier customization paths (`/prism/`, `/carrier/`, `/cust/app/`, `/oem/app/`) that are NOT persistent, NOT RRO overlays, and NOT in `CoreOsAllowlist`. **Never** flag `/odm/` or `/product/priv-app` by partition alone.
   - **Silent Installer Provenance:** User-space (`/data/app`) packages whose `installerPackageName` or `initiatingPackageName` is a known silent installer (`com.dti.*`, `com.aura.*`, `com.ironsource.*`, `omcagent`, carrier stub).
   - **Active SIM / Carrier Name Matching (Zero-Permission `TelephonyManager`):** Reads non-privileged `simOperator`, `simOperatorName`, `simCountryIso`, and `networkOperatorName` wrapped in `try/catch (SecurityException)` (**never** requests `READ_PHONE_STATE`). Requires normalized token length `>= 4`, exact dot-separated package-segment match (never substring), a generic-token denylist (`free`, `smart`, `personal`, `plus`, `one`, `mobile`, `telecom`, `wireless`, plus excluding `vivo` when `Build.MANUFACTURER` is Vivo), and non-persistent/non-overlay apps only.
   - **Safety Cap for Heuristics:** All heuristic-only detections (`PARTITION_HEURISTIC`, `CARRIER_IDENTITY_MATCH`) are strictly forced to `RiskLevel.ADVANCED` and `RemovalAction.DISABLE_USER_0` so they are **never** auto-selected by "Remove All Recommended Trash".

## Success Criteria
- Zero Core OS packages can ever be returned by `CarrierDetector.scan(...)`.
- Detects curated global carriers, silent installers, Honor/Redmi/Samsung telemetry, AND unlisted regional carriers via partition + provenance + SIM token heuristics.
- 100% unit-tested with pure JVM tests (no device required).
