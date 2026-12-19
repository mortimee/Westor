package com.example.data.repository

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.model.InstalledAppInfo
import com.example.debug.DebugLogger
import com.example.debug.DebugTag
import com.example.vpn.ScanDiagnostics
import com.example.vpn.VpnRuntimeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AppScannerRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val uidLookup = ConcurrentHashMap<Int, Pair<String, String>>()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    suspend fun refreshInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val startedAt = SystemClock.elapsedRealtime()
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(launcherIntent, 0)
            }
        }.onFailure {
            DebugLogger.e(DebugTag.SCAN, "Failed querying launcher apps", it)
        }.getOrDefault(emptyList())

        val selfPackage = context.packageName
        val seenPackages = HashSet<String>()
        val result = ArrayList<InstalledAppInfo>(resolveInfos.size + DEVICE_SERVICE_PACKAGES.size)
        var launcherCount = 0
        val foundDeviceServices = ArrayList<String>()

        for (resolveInfo in resolveInfos) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == selfPackage || !seenPackages.add(pkg)) continue

            val appInfo = activityInfo.applicationInfo
            val appName = resolveInfo.loadLabel(packageManager)?.toString()?.trim()
                ?.takeIf { it.isNotEmpty() } ?: pkg

            val pkgInfo = queryPackageInfo(pkg)
            val requestsInternet = pkgInfo?.requestedPermissions
                ?.contains(Manifest.permission.INTERNET) ?: true
            val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            val isDeviceService = pkg in DEVICE_SERVICE_PACKAGES

            val info = InstalledAppInfo(
                packageName = pkg,
                appName = appName,
                uid = appInfo.uid,
                isSystemApp = isSystemApp,
                requestsInternet = requestsInternet,
                versionName = pkgInfo?.versionName ?: "1.0",
                isDeviceService = isDeviceService
            )
            result.add(info)
            uidLookup[appInfo.uid] = pkg to appName
            launcherCount++
            if (isDeviceService) {
                foundDeviceServices.add(pkg)
            }
        }

        // Also include known Samsung & Android device service packages even without a launcher icon
        for (pkg in DEVICE_SERVICE_PACKAGES) {
            if (pkg == selfPackage || pkg in seenPackages) continue
            val pkgInfo = queryPackageInfo(pkg) ?: continue
            val appInfo = pkgInfo.applicationInfo ?: continue
            seenPackages.add(pkg)

            val appName = runCatching {
                packageManager.getApplicationLabel(appInfo).toString().trim()
            }.getOrNull()?.takeIf { it.isNotEmpty() } ?: pkg

            val requestsInternet = pkgInfo.requestedPermissions
                ?.contains(Manifest.permission.INTERNET) ?: true
            val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

            val info = InstalledAppInfo(
                packageName = pkg,
                appName = appName,
                uid = appInfo.uid,
                isSystemApp = isSystemApp,
                requestsInternet = requestsInternet,
                versionName = pkgInfo.versionName ?: "1.0",
                isDeviceService = true
            )
            result.add(info)
            uidLookup[appInfo.uid] = pkg to appName
            foundDeviceServices.add(pkg)
        }

        val sorted = result.sortedBy { it.appName.lowercase() }
        val durationMs = SystemClock.elapsedRealtime() - startedAt
        _installedApps.value = sorted

        VpnRuntimeState.updateScanDiagnostics(
            ScanDiagnostics(
                launcherAppCount = launcherCount,
                deviceServiceCount = foundDeviceServices.size,
                deviceServicePackages = foundDeviceServices.sorted(),
                lastScanDurationMs = durationMs,
                lastScannedAt = System.currentTimeMillis()
            )
        )
        DebugLogger.i(
            DebugTag.SCAN,
            "Scanned ${sorted.size} apps ($launcherCount launcher, ${foundDeviceServices.size} device services) in ${durationMs}ms"
        )
        if (foundDeviceServices.isNotEmpty()) {
            DebugLogger.d(
                DebugTag.SCAN,
                "Device services detected: ${foundDeviceServices.sorted().joinToString(", ")}"
            )
        }
        sorted
    }

    private fun queryPackageInfo(pkg: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    pkg,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
            }
        }.getOrNull()
    }

    fun resolveAppByUid(uid: Int): Pair<String, String>? {
        uidLookup[uid]?.let { return it }
        val packages = packageManager.getPackagesForUid(uid) ?: return null
        val pkg = packages.firstOrNull() ?: return null
        val label = runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0)
            }
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(pkg)
        val pair = pkg to label
        uidLookup[uid] = pair
        return pair
    }

    suspend fun getAppIcon(packageName: String): ImageBitmap? {
        iconCache[packageName]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val drawable = packageManager.getApplicationIcon(packageName)
                val bitmap = drawableToBitmap(drawable)
                val imageBitmap = bitmap.asImageBitmap()
                iconCache[packageName] = imageBitmap
                imageBitmap
            }.getOrNull()
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
        val targetSize = 96
        val bitmap = Bitmap.createBitmap(
            minOf(width, targetSize),
            minOf(height, targetSize),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        val DEVICE_SERVICE_PACKAGES: Set<String> = linkedSetOf(
            "com.samsung.android.svcagent",
            "com.samsung.android.lool",
            "com.samsung.android.sm.devicesecurity",
            "com.samsung.android.kgclient",
            "com.samsung.android.sdm.config",
            "com.samsung.android.dqagent",
            "com.samsung.android.app.omcagent",
            "com.samsung.android.app.updatecenter",
            "com.wssyncmldm",
            "com.sec.android.soagent",
            "com.sec.android.diagmonagent",
            "com.samsung.android.fmm",
            "com.samsung.android.rubin.app",
            "com.samsung.android.scs",
            "com.samsung.android.cidmanager",
            "com.samsung.android.forest",
            "com.android.devicelockcontroller",
            "com.google.android.devicelockcontroller",
            "com.google.android.gms",
            "com.android.vending"
        )
    }
}
