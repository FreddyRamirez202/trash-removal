package org.trashremoval.app.detector

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import android.telephony.TelephonyManager
import android.view.inputmethod.InputMethodManager

/**
 * Reads installed packages and zero-permission TelephonyManager metadata on Android.
 * Never requests READ_PHONE_STATE.
 */
class AndroidPackageScanner(private val context: Context) {

    fun collectInstalledPackages(): List<InstalledPackageSnapshot> {
        val pm = context.packageManager
        val activeDefaultRoles = resolveActiveDefaultRoles(pm)
        val criticalServicePackages = resolveCriticalServicePackages(pm)

        val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledApplications(0)
        }

        return apps.mapNotNull { appInfo ->
            val pkg = appInfo.packageName ?: return@mapNotNull null
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val isPersistent = (appInfo.flags and ApplicationInfo.FLAG_PERSISTENT) != 0
            val isOverlay = isResourceOverlay(appInfo)
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkg)
            val (installer, initiator) = readInstallProvenance(pm, pkg)
            val sharedUid = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L)).sharedUserId
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0).sharedUserId
                }
            }.getOrNull()

            InstalledPackageSnapshot(
                packageName = pkg,
                appLabel = label,
                sourceDir = appInfo.sourceDir ?: "",
                isSystemApp = isSystem,
                isUpdatedSystemApp = isUpdatedSystem,
                isEnabled = appInfo.enabled,
                isPersistent = isPersistent,
                isResourceOverlay = isOverlay,
                uid = appInfo.uid,
                sharedUserId = sharedUid,
                installerPackageName = installer,
                initiatingPackageName = initiator,
                hasCriticalSystemService = pkg in criticalServicePackages,
                isActiveDefaultRole = pkg in activeDefaultRoles
            )
        }
    }

    fun collectActiveCarrierContext(): ActiveCarrierContext {
        val tm = runCatching {
            context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        }.getOrNull()

        return ActiveCarrierContext(
            simOperatorMccMnc = runCatching { tm?.simOperator?.takeIf { it.isNotBlank() } }.getOrNull(),
            simOperatorName = runCatching { tm?.simOperatorName?.takeIf { it.isNotBlank() } }.getOrNull(),
            networkOperatorName = runCatching { tm?.networkOperatorName?.takeIf { it.isNotBlank() } }.getOrNull(),
            countryIso = runCatching { tm?.simCountryIso?.takeIf { it.isNotBlank() } }.getOrNull(),
            deviceManufacturer = Build.MANUFACTURER ?: ""
        )
    }

    fun loadCuratedDatabase(): List<BloatDbEntry> {
        val raw = context.assets.open("bloat_db.json").bufferedReader().use { it.readText() }
        return BloatDatabase.parseAndValidate(raw)
    }

    private fun readInstallProvenance(pm: PackageManager, pkg: String): Pair<String?, String?> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val info = pm.getInstallSourceInfo(pkg)
                info.installingPackageName to info.initiatingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(pkg) to null
            }
        }.getOrDefault(null to null)
    }

    private fun isResourceOverlay(appInfo: ApplicationInfo): Boolean {
        val path = appInfo.sourceDir?.lowercase() ?: ""
        return path.contains("/overlay/") || path.endsWith("overlay.apk")
    }

    private fun resolveActiveDefaultRoles(pm: PackageManager): Set<String> {
        val roles = mutableSetOf<String>()
        // Default Launcher
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        runCatching {
            pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        }.getOrNull()?.let { roles += it }

        // Default Dialer
        val dialIntent = Intent(Intent.ACTION_DIAL)
        runCatching {
            pm.resolveActivity(dialIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        }.getOrNull()?.let { roles += it }

        // Default SMS app
        runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()?.let { roles += it }

        // Enabled Input Methods (Keyboards)
        runCatching {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.enabledInputMethodList?.mapNotNull { it.packageName }?.forEach { roles += it }
        }

        return roles
    }

    private fun resolveCriticalServicePackages(pm: PackageManager): Set<String> {
        val critical = mutableSetOf<String>()
        val actions = listOf(
            "android.telephony.ims.ImsService",
            "android.service.carrier.CarrierService",
            "android.service.euicc.EuiccService",
            "android.telecom.ConnectionService"
        )
        for (action in actions) {
            runCatching {
                val services = pm.queryIntentServices(Intent(action), 0)
                services.mapNotNull { it.serviceInfo?.packageName }.forEach { critical += it }
            }
        }
        return critical
    }
}
