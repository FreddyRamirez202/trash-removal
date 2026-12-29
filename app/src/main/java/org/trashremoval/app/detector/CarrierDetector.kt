package org.trashremoval.app.detector

/**
 * Multi-signal global carrier & OEM telemetry detector.
 * - Layer 0: Two-layer CoreOsAllowlist (inviolable)
 * - Layer 1: Curated global offline DB (bloat_db.json)
 * - Layer 2: Silent installer provenance (DT Ignite / Aura / AppCloud / OMC)
 * - Layer 3: Safe carrier partition & active SIM token heuristics (strictly capped at ADVANCED + DISABLE_USER_0)
 */
class CarrierDetector(
    private val curatedEntries: List<BloatDbEntry>
) {

    companion object {
        private val SILENT_INSTALLER_PREFIXES = listOf(
            "com.dti.",
            "com.aura.",
            "com.ironsource.appcloud",
            "com.LogiaGroup.LogiaDeck",
            "com.samsung.android.app.omcagent",
            "com.facebook.system",
            "com.facebook.appmanager"
        )

        // Dedicated carrier customization paths ONLY (never /odm/ or /product/priv-app)
        private val CARRIER_PARTITIONS = listOf(
            "/prism/app/",
            "/prism/priv-app/",
            "/carrier/app/",
            "/carrier/priv-app/",
            "/cust/app/",
            "/oem/app/"
        )

        private val GENERIC_CARRIER_TOKENS = setOf(
            "free", "smart", "personal", "plus", "one", "mobile",
            "telecom", "wireless", "network", "cellular", "global",
            "home", "data", "voice", "sim", "card", "phone", "android",
            "google", "samsung", "xiaomi", "honor", "huawei", "motorola",
            "redmi", "poco", "oppo", "realme", "oneplus"
        )
    }

    fun scan(
        installedPackages: List<InstalledPackageSnapshot>,
        carrierContext: ActiveCarrierContext = ActiveCarrierContext()
    ): List<DetectedTrashItem> {
        val results = mutableListOf<DetectedTrashItem>()
        val carrierTokens = extractSafeCarrierTokens(carrierContext)

        for (pkg in installedPackages) {
            if (CoreOsAllowlist.isProtectedSnapshot(pkg)) continue

            // 1. Curated database match (highest confidence)
            val curated = matchCurated(pkg.packageName)
            if (curated != null) {
                results += DetectedTrashItem(
                    packageName = pkg.packageName,
                    displayName = pkg.appLabel.ifBlank { pkg.packageName },
                    category = curated.category,
                    riskLevel = curated.riskLevel,
                    recommendedAction = curated.recommendedAction,
                    detectionSource = DetectionSource.CURATED_DB,
                    carrierHint = curated.carrierHint,
                    descEn = curated.descEn,
                    descEs = curated.descEs,
                    isEnabled = pkg.isEnabled
                )
                continue
            }

            // 2. Silent installer provenance (user-space apps silently pushed by DT Ignite / Aura / etc.)
            val silentInstaller = findSilentInstallerSource(pkg)
            if (silentInstaller != null && !pkg.isSystemApp) {
                results += DetectedTrashItem(
                    packageName = pkg.packageName,
                    displayName = pkg.appLabel.ifBlank { pkg.packageName },
                    category = TrashCategory.CARRIER_PARTNER_APP,
                    riskLevel = RiskLevel.RECOMMENDED,
                    recommendedAction = RemovalAction.UNINSTALL_USER_0,
                    detectionSource = DetectionSource.INSTALLER_PROVENANCE,
                    carrierHint = "Installed by $silentInstaller",
                    descEn = "App silently installed by carrier preload agent ($silentInstaller) instead of Google Play.",
                    descEs = "App instalada silenciosamente por un agente de operador ($silentInstaller) en lugar de Google Play.",
                    isEnabled = pkg.isEnabled
                )
                continue
            }

            // 3. Active SIM / Carrier token heuristic (strictly ADVANCED + DISABLE_USER_0)
            val matchedToken = matchCarrierToken(pkg.packageName, carrierTokens)
            if (matchedToken != null) {
                val hint = carrierContext.simOperatorName?.takeIf { it.isNotBlank() }
                    ?: carrierContext.networkOperatorName?.takeIf { it.isNotBlank() }
                    ?: matchedToken.replaceFirstChar { it.uppercase() }
                results += DetectedTrashItem(
                    packageName = pkg.packageName,
                    displayName = pkg.appLabel.ifBlank { pkg.packageName },
                    category = TrashCategory.CARRIER_BLOAT,
                    riskLevel = RiskLevel.ADVANCED,
                    recommendedAction = RemovalAction.DISABLE_USER_0,
                    detectionSource = DetectionSource.CARRIER_IDENTITY_MATCH,
                    carrierHint = hint,
                    descEn = "Detected dynamically by matching your active carrier ($hint). Marked Advanced and set to Freeze for safety.",
                    descEs = "Detectada dinámicamente por coincidir con tu operador activo ($hint). Marcada como Avanzada y configurada para Congelar por seguridad.",
                    isEnabled = pkg.isEnabled
                )
                continue
            }

            // 4. Carrier customization partition heuristic (strictly ADVANCED + DISABLE_USER_0)
            val partition = matchingCarrierPartition(pkg.sourceDir)
            if (partition != null) {
                results += DetectedTrashItem(
                    packageName = pkg.packageName,
                    displayName = pkg.appLabel.ifBlank { pkg.packageName },
                    category = TrashCategory.CARRIER_BLOAT,
                    riskLevel = RiskLevel.ADVANCED,
                    recommendedAction = RemovalAction.DISABLE_USER_0,
                    detectionSource = DetectionSource.PARTITION_HEURISTIC,
                    carrierHint = "Carrier Partition ($partition)",
                    descEn = "Preinstalled inside carrier customization partition ($partition). Marked Advanced and set to Freeze so you can verify safely.",
                    descEs = "Preinstalada en la partición de personalización de operador ($partition). Marcada como Avanzada y en modo Congelar para tu seguridad.",
                    isEnabled = pkg.isEnabled
                )
            }
        }

        return results.sortedWith(
            compareBy<DetectedTrashItem> { it.riskLevel.ordinal }
                .thenBy { it.category.ordinal }
                .thenBy { it.displayName.lowercase() }
        )
    }

    private fun matchCurated(packageName: String): BloatDbEntry? {
        val lower = packageName.lowercase()
        return curatedEntries.firstOrNull { entry ->
            val pat = entry.pattern.lowercase()
            when (entry.matchType) {
                MatchType.EXACT -> lower == pat
                MatchType.PREFIX -> lower.startsWith(pat)
            }
        }
    }

    private fun findSilentInstallerSource(pkg: InstalledPackageSnapshot): String? {
        val candidates = listOfNotNull(pkg.installerPackageName, pkg.initiatingPackageName)
        return candidates.firstOrNull { installer ->
            val lower = installer.lowercase()
            SILENT_INSTALLER_PREFIXES.any { prefix ->
                val p = prefix.lowercase()
                lower == p || lower.startsWith(p)
            }
        }
    }

    internal fun extractSafeCarrierTokens(ctx: ActiveCarrierContext): Set<String> {
        val manufacturerLower = ctx.deviceManufacturer.trim().lowercase()
        val rawNames = listOfNotNull(ctx.simOperatorName, ctx.networkOperatorName)
        val tokens = mutableSetOf<String>()
        for (raw in rawNames) {
            raw.lowercase()
                .split(Regex("[^a-z0-9]+"))
                .map { it.trim() }
                .filter { token ->
                    token.length >= 4 &&
                        token !in GENERIC_CARRIER_TOKENS &&
                        !(token == "vivo" && manufacturerLower.contains("vivo")) &&
                        token != manufacturerLower
                }
                .forEach { tokens += it }
        }
        return tokens
    }

    private fun matchCarrierToken(packageName: String, carrierTokens: Set<String>): String? {
        if (carrierTokens.isEmpty()) return null
        val segments = packageName.lowercase().split(".")
        return carrierTokens.firstOrNull { token -> segments.any { it == token } }
    }

    private fun matchingCarrierPartition(sourceDir: String): String? {
        val normalized = sourceDir.lowercase()
        return CARRIER_PARTITIONS.firstOrNull { normalized.startsWith(it) }
    }
}
