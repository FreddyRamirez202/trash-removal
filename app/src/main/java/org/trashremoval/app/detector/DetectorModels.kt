package org.trashremoval.app.detector

import kotlinx.serialization.Serializable

@Serializable
enum class TrashCategory {
    CARRIER_BLOAT,
    SILENT_INSTALLER,
    OEM_TELEMETRY,
    CARRIER_PARTNER_APP
}

@Serializable
enum class RiskLevel {
    RECOMMENDED,
    ADVANCED
}

@Serializable
enum class RemovalAction {
    UNINSTALL_USER_0,
    DISABLE_USER_0,
    RESTRICT_BACKGROUND
}

@Serializable
enum class DetectionSource {
    CURATED_DB,
    PARTITION_HEURISTIC,
    INSTALLER_PROVENANCE,
    CARRIER_IDENTITY_MATCH
}

@Serializable
enum class MatchType {
    EXACT,
    PREFIX
}

@Serializable
data class BloatDbEntry(
    val pattern: String,
    val matchType: MatchType,
    val category: TrashCategory,
    val riskLevel: RiskLevel,
    val recommendedAction: RemovalAction,
    val carrierHint: String,
    val descEn: String,
    val descEs: String
)

@Serializable
data class BloatDbFile(
    val version: Int,
    val entries: List<BloatDbEntry>
)

data class InstalledPackageSnapshot(
    val packageName: String,
    val appLabel: String,
    val sourceDir: String,
    val isSystemApp: Boolean,
    val isUpdatedSystemApp: Boolean,
    val isEnabled: Boolean,
    val isPersistent: Boolean = false,
    val isResourceOverlay: Boolean = false,
    val uid: Int = 10000,
    val sharedUserId: String? = null,
    val installerPackageName: String? = null,
    val initiatingPackageName: String? = null,
    val hasCriticalSystemService: Boolean = false,
    val isActiveDefaultRole: Boolean = false
)

data class ActiveCarrierContext(
    val simOperatorMccMnc: String? = null,
    val simOperatorName: String? = null,
    val networkOperatorName: String? = null,
    val countryIso: String? = null,
    val deviceManufacturer: String = ""
)

data class DetectedTrashItem(
    val packageName: String,
    val displayName: String,
    val category: TrashCategory,
    val riskLevel: RiskLevel,
    val recommendedAction: RemovalAction,
    val detectionSource: DetectionSource,
    val carrierHint: String,
    val descEn: String,
    val descEs: String,
    val isEnabled: Boolean
) {
    fun descriptionForLanguage(isSpanish: Boolean): String = if (isSpanish) descEs else descEn
}
