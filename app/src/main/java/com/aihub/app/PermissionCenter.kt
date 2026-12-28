package com.aihub.app

import android.Manifest
import android.app.AppOpsManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.content.ComponentName

data class PermissionItem(
    val title: String,
    val explanation: String,
    val actionLabel: String,
    val permission: String? = null,
    val settingsAction: String? = null
)

data class PermissionSection(
    val title: String,
    val items: List<PermissionItem>
)

object PermissionCenter {
    val sections = listOf(
        PermissionSection(
            "App permissions",
            listOf(
                PermissionItem(
                    "Notifications",
                    "Allows reminders and task alerts. Android 13 and newer require an explicit runtime approval.",
                    "Open notification settings",
                    permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null,
                    settingsAction = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                ),
                PermissionItem(
                    "Boot completed",
                    "Lets AI HUB restore scheduled reminders after the phone restarts. This is a system-granted permission, not a user prompt.",
                    "View app information",
                    permission = "android.permission.RECEIVE_BOOT_COMPLETED",
                    settingsAction = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                ),
                PermissionItem(
                    "Termux command bridge",
                    "Optional integration. This app-side declaration does not prove Termux has authorized external commands or that a bridge is connected.",
                    "View app information",
                    permission = "com.termux.permission.RUN_COMMAND",
                    settingsAction = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                )
            )
        ),
        PermissionSection(
            "Optional special access",
            listOf(
                PermissionItem(
                    "Display over other apps",
                    "Only needed for a future floating assistant bubble. This can place content above other apps; leave disabled unless you use that feature.",
                    "Open overlay access",
                    settingsAction = Settings.ACTION_MANAGE_OVERLAY_PERMISSION
                ),
                PermissionItem(
                    "Usage access",
                    "Can reveal which apps are used and when. Only enable if you explicitly want app-usage insights.",
                    "Open usage access",
                    settingsAction = Settings.ACTION_USAGE_ACCESS_SETTINGS
                ),
                PermissionItem(
                    "Notification access",
                    "Can let an approved service read notifications from other apps. This is sensitive; enable only for a clearly chosen notification-assistant feature.",
                    "Open notification access",
                    settingsAction = Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
                ),
                PermissionItem(
                    "Modify system settings",
                    "Can change selected system settings. Grant only when a specific customization action needs it.",
                    "Open modify-settings access",
                    settingsAction = Settings.ACTION_MANAGE_WRITE_SETTINGS
                ),
                PermissionItem(
                    "Accessibility service",
                    "Highly sensitive access. The current AI HUB build does not declare an accessibility service, so there is nothing here to enable for AI HUB.",
                    "Open accessibility settings",
                    settingsAction = Settings.ACTION_ACCESSIBILITY_SETTINGS
                ),
                PermissionItem(
                    "Default digital assistant",
                    "Lets Android route the assistant gesture or button to AI HUB when supported. Android asks you to choose the default assistant.",
                    "Open default assistant settings",
                    settingsAction = Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS
                )
            )
        )
    )

    fun status(context: Context, item: PermissionItem): String {
        if (item.title == "Notifications") {
            return if (Build.VERSION.SDK_INT < 33) "Not required on this Android version"
            else if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) "Allowed"
            else "Not allowed"
        }
        if (item.title == "Boot completed") {
            val declared = context.packageManager.checkPermission(item.permission!!, context.packageName) == PackageManager.PERMISSION_GRANTED
            return if (declared) "Declared • Android grants this normal permission automatically" else "Not declared"
        }
        if (item.title == "Termux command bridge") {
            val declared = context.packageManager.checkPermission(item.permission!!, context.packageName) == PackageManager.PERMISSION_GRANTED
            return if (declared) "Permission granted to AI HUB • Termux-side authorization and connection not verified" else "Declared by AI HUB • not granted; Termux-side authorization and connection not verified"
        }
        return when (item.settingsAction) {
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION ->
                if (Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(context)) "Allowed" else "Not allowed"
            Settings.ACTION_USAGE_ACCESS_SETTINGS -> {
                val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
                val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
                if (mode == AppOpsManager.MODE_ALLOWED) "Allowed" else "Not allowed"
            }
            Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS -> {
                val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
                val hasAccess = enabled.split(':').mapNotNull { ComponentName.unflattenFromString(it) }
                    .any { it.packageName == context.packageName }
                if (hasAccess) "Enabled notification listener detected" else "Not enabled"
            }
            Settings.ACTION_MANAGE_WRITE_SETTINGS ->
                if (Build.VERSION.SDK_INT >= 23 && Settings.System.canWrite(context)) "Allowed" else "Not allowed"
            Settings.ACTION_ACCESSIBILITY_SETTINGS -> {
                val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
                val hasDeclaredService = runCatching {
                    context.packageManager.queryIntentServices(
                        Intent("android.accessibilityservice.AccessibilityService"),
                        PackageManager.GET_META_DATA
                    ).any { it.serviceInfo.packageName == context.packageName }
                }.getOrDefault(false)
                if (!hasDeclaredService) "Unavailable • no AI HUB accessibility service declared"
                else if (enabled.split(':').mapNotNull { ComponentName.unflattenFromString(it) }.any { it.packageName == context.packageName }) "Enabled"
                else "Not enabled"
            }
            Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS -> {
                if (Build.VERSION.SDK_INT >= 29) {
                    val roles = context.getSystemService(RoleManager::class.java)
                    if (roles?.isRoleAvailable(RoleManager.ROLE_ASSISTANT) == true && roles.isRoleHeld(RoleManager.ROLE_ASSISTANT)) "AI HUB is the default assistant"
                    else "AI HUB is not the default assistant"
                } else "Managed by Android settings on this version"
            }
            else -> "Status unavailable"
        }
    }

    fun open(context: Context, item: PermissionItem): Boolean {
        val action = item.settingsAction ?: Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        val intent = if (
            action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS ||
            action == Settings.ACTION_MANAGE_OVERLAY_PERMISSION ||
            action == Settings.ACTION_MANAGE_WRITE_SETTINGS
        ) {
            Intent(action, Uri.parse("package:${context.packageName}"))
        } else {
            Intent(action)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
