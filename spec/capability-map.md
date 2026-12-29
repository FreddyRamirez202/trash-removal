# Capability Map: Trash Removal — V1

| Module id | Responsibility | Depends on |
|---|---|---|
| `carrier-detector` | Global carrier & OEM telemetry detection: bundled UAD-NG + custom worldwide carrier database, dynamic multi-signal heuristics (partitions `/prism`, `/cust`, `/carrier`, `/odm`, `/oem`; install provenance for DT Ignite/Aura/AppCloud; active SIM MCC/MNC & carrier ID), and inviolable Core OS Protected Allowlist. | — |
| `privilege-engine` | Safe privileged package operations via **Shizuku** (`UserService` / `IPackageManager` primary) and **Root (`su`)** (optional automatic boost): strict package-name validation, allowlist guard, tiered actions (`uninstall --user 0`, `disable-user --user 0`, `appops` background restriction), and 1-tap restore (`install-existing` / `enable`). | — |
| `persistence-watchdog` | Persistent "Trash Watchlist" storage, `BOOT_COMPLETED` + `PACKAGE_ADDED`/`PACKAGE_CHANGED` + periodic `WorkManager` drift detection, silent auto-re-enforcement when Root or active Shizuku is available, and 1-tap notification when Shizuku is inactive post-reboot. | `carrier-detector`, `privilege-engine` |
| `ui-experience` | Bilingual (ES/EN) Jetpack Compose Material 3 UI/UX: Shizuku/Root setup wizard, interactive scan with human-readable descriptions & risk levels, 3 explicit action modes (Remove All / Customize / Do Nothing), real-time visual removal progress, Watchdog status dashboard, and History/Restore screen. | `carrier-detector`, `privilege-engine`, `persistence-watchdog` |

**Build order:** `carrier-detector`, `privilege-engine` → `persistence-watchdog` → `ui-experience`
