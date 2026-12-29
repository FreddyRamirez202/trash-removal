<div align="center">

# Trash Removal

**100% Free, Non-Profit, Open-Source Android Carrier Bloatware & Telemetry Cleaner**

[![Android CI](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml/badge.svg)](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-emerald.svg)](LICENSE)
[![Android API](https://img.shields.io/badge/Android-7.0%20to%2015%2B%20(API%2024--34)-blue.svg)](#compatibility)
[![Zero Telemetry](https://img.shields.io/badge/INTERNET%20Permission-NONE-brightgreen.svg)](#privacy-guarantee)

**Read in other languages:**  
**English** | [Español](docs/README.es.md) | [中文 (简体)](docs/README.zh.md) | [हिन्दी](docs/README.hi.md) | [العربية](docs/README.ar.md)

</div>

---

## Objective
**Trash Removal** empowers any Android user worldwide to inspect, remove, freeze, or restore carrier/operator bloatware, silent app installers (*Digital Turbine / DT Ignite*, *ironSource Aura / AppCloud*, *Meta App Installer*), and unnecessary OEM telemetry/ad frameworks—**without root and without touching the core operating system**.

## Mission
To make mobile privacy and device cleanliness accessible to everyone through a single, transparent, easy-to-use, **100% free and non-profit** open-source APK that respects user consent and never collects a single byte of data.

## Vision
A world where smartphones belong exclusively to their owners—free from silent carrier adware, unwanted background tracking, and forced operator stores—while keeping the underlying OS, SIM/eSIM, calls, and security 100% intact.

---

## Privacy Guarantee (100% Free, Non-Profit & Zero Telemetry)
- **Zero `INTERNET` permission:** Verified automatically in CI (`aapt2 dump permissions`). The app cannot send data anywhere.
- **Zero ads, zero trackers, zero paywalls:** Completely free and open-source under **GNU GPL v3.0** (Copyright © 2026).
- **100% Offline-First:** The worldwide carrier and telemetry database ships bundled inside the APK.

## Core OS & SIM/eSIM Safety
Trash Removal **never** modifies `/system`, `/vendor`, or any read-only OS partition. A strict two-layer `CoreOsAllowlist` (static + dynamic runtime checks) permanently blocks:
- **SIM / eSIM / Telephony:** SIM Toolkit (`com.android.stk*`, `com.hihonor.stk`, `com.huawei.stk`), `CarrierConfig`, `CarrierDefaultApp`, `eUICC`, IMS/VoLTE/Wi-Fi Calling, Dialer, SMS, and emergency calling.
- **System Stability:** `SystemUI`, `Settings`, `PackageInstaller`, `PermissionController`, Google Play Services, active Launcher, active Keyboard (IME), persistent system processes, and RRO overlays.
- **Reversible by Design:** On Android 9+, removed apps can be restored in **1 tap** (individually, selectively, or all at once). On Android 7.0–8.1 (API 24–27), system apps are safely frozen (`disable-user`) so restoration is always guaranteed.

---

## Step-by-Step Guide

### 1. Install Trash Removal & Shizuku
1. Download the latest `TrashRemoval` APK from [GitHub Actions / Releases](https://github.com/FreddyRamirez202/trash-removal/actions) and install it.
2. Open **Trash Removal** → tap one of the official Shizuku links (**Official Site**, **Google Play**, or **GitHub**) to install **Shizuku**.

### 2. Activate Shizuku (No Root Required)
1. Enable **Developer Options** on your phone (*Settings → About phone → tap Build number 7 times*).
2. Open **Shizuku** → **Pairing** → open **Developer Options → Wireless Debugging → Pair device with pairing code**.
3. Enter the 6-digit code into Shizuku's notification and tap **Start**.
4. **Device-specific tips:**
   - **Xiaomi / Redmi / POCO:** Also enable *"USB Debugging (Security settings)"*.
   - **Honor / Huawei (MagicOS / EMUI):** Enable *"Allow ADB debugging in charge only mode"* so Shizuku stays running if you unplug USB.
5. Return to **Trash Removal**, tap **Grant Shizuku Permission**, and tap **Refresh Status**.

### 3. Scan & Choose Your Action
Tap **Scan Device for Bloat & Telemetry**. Before anything is touched, you see every detected app with a plain-language explanation and **3 explicit choices**:
1. **Remove All Recommended Trash:** Cleans only curated, safe-to-remove carrier bloat, silent installers, and adware.
2. **Customize Selection:** Check/uncheck exactly what to remove and what to keep (any *Advanced* or heuristic item requires an extra confirmation and defaults to safe Freeze).
3. **Do Nothing:** Leaves your device 100% untouched.

### 4. Live Progress, Persistence Watchdog & Undo/Restore
- Watch each package cleaned in real time.
- Every removed package is saved to the **Persistence Watchdog** (`Protected` tab), which monitors reboots and OTA/security updates (auto-cleaning when Root or active Shizuku is present, or alerting you for 1-tap re-cleaning).
- **Undo anytime:** In the **Protected** tab, restore a single app, select specific apps to restore, or tap **Undo & Restore All**.

---

## Compatibility
- **Android 7.0 Nougat to Android 15+ (API 24–34+)**
- Tested across global carriers and OEMs (Honor, Xiaomi/Redmi/POCO, Samsung, Motorola, OPPO/Realme/OnePlus, etc.).

## Build from Source
```bash
git clone https://github.com/FreddyRamirez202/trash-removal.git
cd trash-removal
./gradlew testDebugUnitTest assembleDebug
```

## License
Copyright © 2026 FreddyRamirez202 and Contributors.  
Licensed under the **GNU General Public License v3.0 or later (GPL-3.0-or-later)**. See [LICENSE](LICENSE) and [NOTICE](NOTICE) for details.
