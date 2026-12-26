package com.aihub.app

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import rikka.shizuku.Shizuku
import com.rosan.dhizuku.api.Dhizuku

data class SystemIntegrationSnapshot(
    val sdkInt: Int,
    val shizukuInstalled: Boolean,
    val shizukuBinderAlive: Boolean,
    val shizukuPermissionGranted: Boolean,
    val shizukuUid: Int?,
    val dhizukuInstalled: Boolean,
    val dhizukuConnected: Boolean,
    val dhizukuPermissionGranted: Boolean,
    val termuxInstalled: Boolean,
    val androidHarnessInstalled: Boolean,
    val deviceOwnerPackage: String?,
    val thisAppIsDeviceOwner: Boolean
)

object SystemIntegrationBridge {
    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private const val DHIZUKU_PACKAGE = "com.rosan.dhizuku"
    private const val TERMUX_PACKAGE = "com.termux"
    private const val HARNESS_PACKAGE = "com.androidharness.app"

    @Suppress("DEPRECATION")
    private fun isInstalled(context: Context, packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    } catch (_: RuntimeException) {
        false
    }

    fun inspect(context: Context): SystemIntegrationSnapshot {
        val shizukuInstalled = isInstalled(context, SHIZUKU_PACKAGE)
        val shizukuAlive = shizukuInstalled && runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val shizukuGranted = shizukuAlive && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val shizukuUid = if (shizukuAlive) runCatching { Shizuku.getUid() }.getOrNull() else null

        val dhizukuInstalled = isInstalled(context, DHIZUKU_PACKAGE)
        val dhizukuConnected = dhizukuInstalled && runCatching { Dhizuku.init(context) }.getOrDefault(false)
        val dhizukuGranted = dhizukuConnected && runCatching { Dhizuku.isPermissionGranted() }.getOrDefault(false)

        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val thisAppOwner = runCatching { dpm.isDeviceOwnerApp(context.packageName) }.getOrDefault(false)
        val ownerPackage = runCatching { Dhizuku.getOwnerComponent(context)?.packageName }.getOrNull()

        return SystemIntegrationSnapshot(
            sdkInt = Build.VERSION.SDK_INT,
            shizukuInstalled = shizukuInstalled,
            shizukuBinderAlive = shizukuAlive,
            shizukuPermissionGranted = shizukuGranted,
            shizukuUid = shizukuUid,
            dhizukuInstalled = dhizukuInstalled,
            dhizukuConnected = dhizukuConnected,
            dhizukuPermissionGranted = dhizukuGranted,
            termuxInstalled = isInstalled(context, TERMUX_PACKAGE),
            androidHarnessInstalled = isInstalled(context, HARNESS_PACKAGE),
            deviceOwnerPackage = ownerPackage,
            thisAppIsDeviceOwner = thisAppOwner
        )
    }

    fun openPackage(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        return runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
}
