package org.trashremoval.app.detector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CarrierDetectorTest {

    private fun loadRealBloatDb(): List<BloatDbEntry> {
        val file = File("src/main/assets/bloat_db.json")
        val raw = file.readText(Charsets.UTF_8)
        return BloatDatabase.parseAndValidate(raw)
    }

    @Test
    fun bloatDb_hasZeroOverlapWithCoreOsAllowlist() {
        val file = File("src/main/assets/bloat_db.json")
        assertTrue("bloat_db.json must exist", file.exists())
        val raw = file.readText(Charsets.UTF_8)
        val parsed = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            .decodeFromString<BloatDbFile>(raw)
        assertTrue("bloat_db.json must have entries", parsed.entries.isNotEmpty())
        for (entry in parsed.entries) {
            assertTrue(
                "Entry ${entry.pattern} must pass safety check and never overlap CoreOsAllowlist",
                BloatDatabase.isSafeEntry(entry)
            )
        }
    }

    @Test
    fun coreOsAllowlist_blocksCriticalStaticAndDynamicPackages() {
        val detector = CarrierDetector(loadRealBloatDb())
        val snapshots = listOf(
            InstalledPackageSnapshot("com.android.systemui", "SystemUI", "/system/priv-app/SystemUI", true, false, true),
            InstalledPackageSnapshot("com.sec.imsservice", "IMS", "/system/priv-app/ims", true, false, true),
            InstalledPackageSnapshot("com.miui.securitycenter", "Security", "/system/priv-app/SecurityCenter", true, false, true),
            InstalledPackageSnapshot("com.hihonor.systemmanager", "SystemManager", "/system/priv-app/SystemManager", true, false, true),
            InstalledPackageSnapshot("com.claro.persistent", "Persistent", "/prism/app/Claro", true, false, true, isPersistent = true),
            InstalledPackageSnapshot("com.claro.overlay", "Overlay", "/prism/app/Overlay", true, false, true, isResourceOverlay = true),
            InstalledPackageSnapshot("com.claro.launcher", "Launcher", "/data/app/Launcher", false, false, true, isActiveDefaultRole = true),
            InstalledPackageSnapshot("com.claro.ims", "CarrierIMS", "/prism/app/IMS", true, false, true, hasCriticalSystemService = true)
        )

        val detected = detector.scan(snapshots)
        assertTrue("No protected Core OS or dynamic-guard package should ever be detected", detected.isEmpty())
    }

    @Test
    fun detector_findsGlobalCarriersSilentInstallersAndOemTelemetry() {
        val detector = CarrierDetector(loadRealBloatDb())
        val snapshots = listOf(
            InstalledPackageSnapshot("com.dti.samsung", "Mobile Services", "/prism/app/DTI", true, false, true),
            InstalledPackageSnapshot("com.claro.contenedor", "Claro Apps", "/prism/app/Claro", true, false, true),
            InstalledPackageSnapshot("com.miui.msa.global", "MSA", "/system/app/MSA", true, false, true),
            InstalledPackageSnapshot("com.hihonor.hiview", "HiView", "/system/app/HiView", true, false, true),
            InstalledPackageSnapshot("com.samsung.android.app.omcagent", "OMC", "/system/priv-app/OMC", true, false, true),
            InstalledPackageSnapshot(
                packageName = "com.random.promotedgame",
                appLabel = "Candy Promo",
                sourceDir = "/data/app/game",
                isSystemApp = false,
                isUpdatedSystemApp = false,
                isEnabled = true,
                installerPackageName = "com.dti.telefonica"
            )
        )

        val detected = detector.scan(snapshots)
        assertEquals(6, detected.size)
        val omc = detected.first { it.packageName == "com.samsung.android.app.omcagent" }
        assertEquals(RiskLevel.ADVANCED, omc.riskLevel)
        assertEquals(RemovalAction.DISABLE_USER_0, omc.recommendedAction)

        val pushedGame = detected.first { it.packageName == "com.random.promotedgame" }
        assertEquals(DetectionSource.INSTALLER_PROVENANCE, pushedGame.detectionSource)
        assertEquals(RiskLevel.RECOMMENDED, pushedGame.riskLevel)
    }

    @Test
    fun detector_catchesUnknownRegionalCarrierSafelyAsAdvancedFreeze() {
        val detector = CarrierDetector(loadRealBloatDb())
        val snapshots = listOf(
            InstalledPackageSnapshot("com.bitel.mibitel", "Mi Bitel", "/data/app/bitel", false, false, true),
            InstalledPackageSnapshot("com.unknown.preload", "Carrier Stub", "/prism/app/Stub", true, false, true),
            // Must NOT flag /odm/ or /product/priv-app by partition alone
            InstalledPackageSnapshot("com.vendor.odmhelper", "ODM Helper", "/odm/app/Helper", true, false, true),
            InstalledPackageSnapshot("com.vendor.prodhelper", "Prod Helper", "/product/priv-app/Helper", true, false, true)
        )
        val ctx = ActiveCarrierContext(simOperatorName = "Bitel PE", deviceManufacturer = "Xiaomi")

        val detected = detector.scan(snapshots, ctx)
        assertEquals(2, detected.size)
        assertTrue(detected.all { it.riskLevel == RiskLevel.ADVANCED && it.recommendedAction == RemovalAction.DISABLE_USER_0 })
        assertFalse(detected.any { it.packageName == "com.vendor.odmhelper" })
        assertFalse(detected.any { it.packageName == "com.vendor.prodhelper" })
    }

    @Test
    fun detector_neverFlagsVivoOemPackagesOnVivoPhone() {
        val detector = CarrierDetector(loadRealBloatDb())
        val ctx = ActiveCarrierContext(simOperatorName = "Vivo", deviceManufacturer = "vivo")
        val tokens = detector.extractSafeCarrierTokens(ctx)
        assertTrue("Token 'vivo' must be excluded on a Vivo phone", tokens.isEmpty())
    }

    @Test
    fun detector_findsCompoundRegionalCarrierPackagesCaseInsensitively() {
        val detector = CarrierDetector(loadRealBloatDb())
        val snapshots = listOf(
            InstalledPackageSnapshot("com.claroColombia.contenedor", "Contenedor", "/cust/app/Claro", true, false, true),
            InstalledPackageSnapshot("com.clarocolombia.miclaro", "Mi Claro", "/data/app/MiClaro", false, false, true),
            InstalledPackageSnapshot("com.clarodrive.android", "Claro Drive", "/data/app/ClaroDrive", false, false, true),
            InstalledPackageSnapshot("com.claropayco.aplicacion", "Claro Pay", "/data/app/ClaroPay", false, false, true)
        )

        val detected = detector.scan(snapshots)
        assertEquals(4, detected.size)
        assertTrue(detected.all { it.riskLevel == RiskLevel.RECOMMENDED })
        assertTrue(detected.all { it.detectionSource == DetectionSource.CURATED_DB })
    }

    @Test
    fun coreOsAllowlist_strictlyProtectsAllSimAndEsimPackages() {
        val simPackages = listOf(
            "com.android.stk",
            "com.android.stk2",
            "com.android.simappdialog",
            "com.android.carrierconfig",
            "com.android.carrierdefaultapp",
            "com.android.euicc",
            "com.google.android.euicc",
            "com.hihonor.stk",
            "com.huawei.stk",
            "com.samsung.android.euicc",
            "com.samsung.android.cidmanager",
            "com.qualcomm.qti.uim.remote.client",
            "com.mediatek.simprocessor.service"
        )
        for (pkg in simPackages) {
            assertTrue("SIM/eSIM package $pkg must ALWAYS be protected", CoreOsAllowlist.isProtected(pkg))
        }
    }
}
