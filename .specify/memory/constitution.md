# Project Constitution: Trash Removal

## Core Principles

### I. Zero-OS-Harm (Core OS Inviolability)
Trash Removal **never** modifies `/system`, `/vendor`, `/boot`, or any read-only OS partition, and **never** allows removing or disabling packages critical to boot stability, telephony, SMS, mobile data, IMS/VoLTE, emergency calling, SystemUI, Settings, PackageInstaller, or core Google/OEM frameworks. A hard-coded, unit-tested **Core OS Protected Allowlist** is enforced at both the detector layer and the privilege execution layer (defense in depth).

### II. 100% Open Source, Offline-First & Zero Telemetry
Trash Removal exists to protect user privacy. Therefore, the app itself collects **zero analytics, zero crash telemetry, zero ads, and makes zero network connections by default**. The curated global carrier/OEM bloatware database (`uad_lists.json` + Trash Removal carrier rules) ships bundled offline inside the APK. Any optional database refresh must be explicitly triggered by the user.

### III. Universal Compatibility (Android 7.0 – 15+ / API 24–34+)
The app must work across the widest possible range of Android devices—from older budget phones (Android 7.0 Nougat, API 24) to the latest Android releases—and across all major OEMs (Honor/Huawei, Xiaomi/Redmi/POCO, Samsung, Motorola, OPPO/Realme/OnePlus, Vivo, Nokia/HMD, Sony, ZTE, Alcatel/TCL, Infinix/Tecno) and carriers worldwide (from global Tier-1 operators to small regional MVNOs).

### IV. Informed User Consent & Radical Transparency
Before touching a single package, the user sees:
- Every detected item with a plain-language explanation (in Spanish or English) of *what* it is, *who* put it there (carrier, silent installer, or OEM telemetry), and *why* it is flagged.
- Three unmistakable choices:
  1. **Remove all recommended trash**
  2. **Customize** (remove trash while explicitly keeping selected apps)
  3. **Do nothing** (leave the device untouched, clearly showing what bloatware/telemetry remains active)
- A **live visual execution log** showing each package being removed/frozen/restricted in real time, plus **1-tap restore** for any previously removed package.

### V. Honest Persistence & Reversibility
Never mislead the user about Android's security model:
- `uninstall --user 0` and `disable-user --user 0` survive normal reboots.
- OTA updates, security patches, or SIM swaps may cause OEM provisioning agents to reactivate packages. The **Persistence Watchdog** detects drift automatically and re-cleans silently (if Root or active Shizuku is present) or notifies the user for 1-tap re-cleaning (if non-root Shizuku stopped on reboot).
- Factory reset restores the device to stock, ensuring Trash Removal can never permanently brick a phone.

### VI. Spec-Driven, Audited & Tested Engineering
Every module is specified under Spec Kit before implementation, reviewed with specialized subagents (`security-auditor`, `code-reviewer`, `test-engineer`), and verified with automated unit tests and reproducible APK builds.
