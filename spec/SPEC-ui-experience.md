# Spec: ui-experience — V1

## Objective
Deliver a clean, trustworthy, high-contrast **Jetpack Compose (Material 3)** user experience in **Spanish and English** (automatic system locale) that makes carrier bloatware & telemetry removal effortless and transparent for both non-technical users and power users.

## Core Screens & Flows
1. **Home / Overview & Setup Status:**
   - Top status card showing current privilege backend (**Shizuku Active**, **Root Active**, or **Setup Required**) with a clear, step-by-step visual guide to enable Wireless Debugging + Shizuku (including Xiaomi/Redmi "USB Debugging (Security settings)" tip).
   - Prominent **"Scan Device / Escanear dispositivo"** CTA + Watchdog protection status badge ("Permanent Guard Active" + last check timestamp).
   - If Watchdog detected reactivated packages after an OTA/reboot, displays a highlighted banner: **"N packages reactivated by system/carrier — Re-clean now"**.
2. **Scan Results & Pre-Removal Decision Screen (Core UX Requirement):**
   - Summary header: count of detected Carrier Bloat, Silent Installers, and OEM Telemetry items, plus detected active SIM carrier (if present).
   - Interactive list with category filter chips (`All`, `Carrier`, `Installers`, `Telemetry`), search bar, and expandable cards explaining in plain language **what each app does**, **why it's flagged**, **recommended action** (Uninstall / Disable / Restrict), and **risk badge** (Recommended / Advanced).
   - **Three Explicit User Decision Modes** clearly presented before executing anything:
     1. **Remove All Recommended Trash / Quitar toda la basura recomendada** — selects ONLY `RECOMMENDED` curated items (never heuristic-only `ADVANCED` items) and starts cleaning.
     2. **Customize Selection / Quitar basura pero mantener esto...** — user toggles checkboxes to keep specific apps and remove the rest, then confirms. Selecting any `RiskLevel.ADVANCED` item triggers a clear secondary warning explaining why it is marked Advanced (e.g., heuristic detection or OEM service) before proceeding.
     3. **Keep Everything (Do Nothing) / No quitar nada** — explicit opt-out button that opens a clear, honest summary screen showing the user chose to keep the device untouched (noting which telemetry/carrier bloatware remains active) and returns safely without modifying a single package.
3. **Live Visual Cleaning Screen:**
   - Real-time progress bar + animated per-package checklist showing each app transitioning from `Pending` → `Removing...` → `Removed / Frozen / Restricted` (or `Failed` with reason), so the user visually sees everything being cleaned.
   - Final summary card showing how many items were cleaned, added to the Persistence Watchdog, and estimated background bloat eliminated.
4. **History & 1-Tap Restore Screen:**
   - Lists every package currently in the Trash Watchlist with date removed, action taken, and a **1-tap "Restore / Restaurar"** button that reinstalls/re-enables the package and removes it from the Watchlist.
   - Clear note explaining factory reset behavior and Watchdog protection.

## Design & Accessibility Standards
- Material 3 dynamic color (Android 12+) with a clean dark/light privacy-focused fallback palette (deep slate + emerald/teal accents + amber warnings).
- WCAG AA contrast, large touch targets (`>= 48dp`), semantic content descriptions, zero ads, zero dark patterns.
- Complete localization in `res/values/strings.xml` (English) and `res/values-es/strings.xml` (Spanish).

## Success Criteria
- All 3 user decision paths (Remove All, Customize, Do Nothing) are reachable, visually clear, and verified in ViewModel unit tests.
- Live cleaning progress updates incrementally per package.
- 1-tap restore updates both device state and Watchlist UI immediately.
- Zero hardcoded user-facing strings (all localized in EN and ES).
