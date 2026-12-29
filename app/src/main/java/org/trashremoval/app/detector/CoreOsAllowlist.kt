package org.trashremoval.app.detector

/**
 * Inviolable two-layer Core OS protection list.
 * Enforced in carrier-detector, privilege-engine, UserService, and RootExecutor.
 */
object CoreOsAllowlist {

    private val exactProtectedPackages: Set<String> = setOf(
        "android",
        "org.trashremoval.app",
        "moe.shizuku.privileged.api",
        // Core Android UI, Settings, Telephony, IMS, Emergency, Storage, Permissions
        "com.android.systemui",
        "com.android.phone",
        "com.android.settings",
        "com.android.providers.telephony",
        "com.android.providers.settings",
        "com.android.providers.contacts",
        "com.android.providers.media",
        "com.android.providers.media.module",
        "com.android.providers.downloads",
        "com.android.mms.service",
        "com.android.server.telecom",
        "com.android.cellbroadcastreceiver",
        "com.android.emergency",
        "com.android.stk",
        "com.android.stk2",
        "com.android.simappdialog",
        "com.android.carrierconfig",
        "com.android.carrierdefaultapp",
        "com.android.euicc",
        "com.hihonor.stk",
        "com.huawei.stk",
        "com.samsung.android.app.telephonyui",
        "com.samsung.android.cidmanager",
        "com.samsung.android.euicc",
        "com.qualcomm.qti.simcontacts",
        "com.qti.qualcomm.datastatusnotification",
        "com.google.android.apps.tycho",
        "com.android.keychain",
        "com.android.certinstaller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.webview",
        "com.google.android.webview",
        "com.android.chrome",
        "com.android.inputmethod.latin",
        "com.android.bluetooth",
        "com.android.nfc",
        "com.android.se",
        "com.android.shell",
        "com.android.externalstorage",
        "com.android.documentsui",
        "com.google.android.documentsui",
        // Google Play Core & Carrier Services / IMS
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.ims",
        "com.google.android.euicc",
        "com.android.vending",
        // Vendor IMS / VoLTE / Modem / RIL
        "com.sec.imsservice",
        "com.sec.epdg",
        "com.samsung.android.messaging",
        "com.samsung.android.dialer",
        "com.samsung.android.incallui",
        "com.qualcomm.qti.ims",
        "org.codeaurora.ims",
        "com.mediatek.ims",
        // Boot-critical OEM security & system managers
        "com.miui.securitycenter",
        "com.xiaomi.finddevice",
        "com.lbe.security.miui",
        "com.miui.home",
        "com.hihonor.systemmanager",
        "com.huawei.systemmanager",
        "com.hihonor.android.launcher",
        "com.huawei.android.launcher",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
        "com.iqoo.secure",
        "com.sec.android.app.launcher"
    )

    private val protectedPrefixes: List<String> = listOf(
        "com.android.networkstack",
        "com.google.android.networkstack",
        "com.android.wifi",
        "com.google.android.wifi",
        "com.android.tethering",
        "com.google.android.tethering",
        "com.android.resolv",
        "com.google.android.resolv",
        "com.android.cellbroadcast",
        "com.google.android.cellbroadcast",
        "com.android.internal.",
        "com.qualcomm.qti.telephony",
        "com.qualcomm.qti.uim",
        "com.mediatek.telephony",
        "com.mediatek.simprocessor"
    )

    private val protectedSharedUserIds: Set<String> = setOf(
        "android.uid.system",
        "android.uid.phone",
        "android.uid.radio",
        "android.uid.nfc",
        "android.uid.bluetooth",
        "android.uid.networkstack",
        "android.uid.systemui"
    )

    /**
     * Static allowlist check (usable in both unprivileged app and privileged UserService).
     */
    fun isProtected(packageName: String): Boolean {
        val normalized = packageName.trim().lowercase()
        if (normalized.isEmpty()) return true
        if (normalized in exactProtectedPackages) return true
        if (protectedPrefixes.any { normalized.startsWith(it) }) return true
        return false
    }

    /**
     * Full two-layer check including dynamic runtime metadata from PackageManager.
     */
    fun isProtectedSnapshot(snapshot: InstalledPackageSnapshot): Boolean {
        if (isProtected(snapshot.packageName)) return true
        if (snapshot.isPersistent) return true
        if (snapshot.isResourceOverlay) return true
        if (snapshot.uid in 0 until 10000) return true
        if (snapshot.sharedUserId != null && snapshot.sharedUserId in protectedSharedUserIds) return true
        if (snapshot.hasCriticalSystemService) return true
        if (snapshot.isActiveDefaultRole) return true
        return false
    }
}
