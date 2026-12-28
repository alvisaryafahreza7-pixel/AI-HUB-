package com.aihub.app

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import com.rosan.dhizuku.api.Dhizuku

data class DhizukuPolicySnapshot(
    val connected: Boolean,
    val permissionGranted: Boolean,
    val ownerComponent: ComponentName?,
    val ownerPackageIsDeviceOwner: Boolean?,
    val ownerAdminActive: Boolean?,
    val delegatedScopes: Set<String>,
    val message: String
)

/**
 * Read-only DPM adapter. It reports the Dhizuku owner component, DPM status,
 * and delegated scopes. It intentionally does not expose policy mutations.
 */
object DhizukuPolicyAdapter {
    fun inspect(context: Context): DhizukuPolicySnapshot {
        val connected = runCatching { Dhizuku.init(context) }.getOrDefault(false)
        if (!connected) {
            return DhizukuPolicySnapshot(
                connected = false,
                permissionGranted = false,
                ownerComponent = null,
                ownerPackageIsDeviceOwner = null,
                ownerAdminActive = null,
                delegatedScopes = emptySet(),
                message = "Dhizuku service is unavailable."
            )
        }

        val granted = runCatching { Dhizuku.isPermissionGranted() }.getOrDefault(false)
        if (!granted) {
            return DhizukuPolicySnapshot(
                connected = true,
                permissionGranted = false,
                ownerComponent = null,
                ownerPackageIsDeviceOwner = null,
                ownerAdminActive = null,
                delegatedScopes = emptySet(),
                message = "Dhizuku permission is not granted."
            )
        }

        return try {
            val owner = Dhizuku.getOwnerComponent(context)
            val scopes = runCatching { Dhizuku.getDelegatedScopes()?.map { it.toString() }?.toSet().orEmpty() }
                .getOrDefault(emptySet())
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val ownerPackageIsDeviceOwner = owner?.let { runCatching { dpm.isDeviceOwnerApp(it.packageName) }.getOrNull() }
            val ownerAdminActive = owner?.let { runCatching { dpm.isAdminActive(it) }.getOrNull() }
            DhizukuPolicySnapshot(
                connected = true,
                permissionGranted = true,
                ownerComponent = owner,
                ownerPackageIsDeviceOwner = ownerPackageIsDeviceOwner,
                ownerAdminActive = ownerAdminActive,
                delegatedScopes = scopes,
                message = if (owner == null) "Dhizuku connected, but no owner component was returned." else "Read-only DevicePolicyManager status retrieved."
            )
        } catch (e: Exception) {
            DhizukuPolicySnapshot(
                connected = true,
                permissionGranted = true,
                ownerComponent = null,
                ownerPackageIsDeviceOwner = null,
                ownerAdminActive = null,
                delegatedScopes = emptySet(),
                message = "Could not inspect DPM status: " + (e.message ?: "unknown error")
            )
        }
    }
}
