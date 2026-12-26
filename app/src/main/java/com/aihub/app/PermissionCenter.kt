package com.aihub.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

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
                    "Allows the optional Termux integration to receive explicitly initiated commands. Termux must separately enable external app commands.",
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
                    "Can observe screen content and perform actions depending on the service. This is highly sensitive; AI HUB does not silently enable it.",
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
        val permission = item.permission ?: return "Special access • managed separately by Android"
        val granted = context.packageManager.checkPermission(permission, context.packageName) == PackageManager.PERMISSION_GRANTED
        return if (granted) "Declared permission • granted by Android" else "Declared permission • not granted / not available"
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
