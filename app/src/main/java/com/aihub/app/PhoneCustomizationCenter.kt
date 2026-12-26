package com.aihub.app

import android.content.Context
import android.content.Intent

data class PhoneSettingsShortcut(
    val title: String,
    val description: String,
    val action: String
)

object PhoneCustomizationCenter {
    val shortcuts = listOf(
        PhoneSettingsShortcut(
            "Home screen",
            "Choose or manage the default home app and launcher.",
            "android.settings.HOME_SETTINGS"
        ),
        PhoneSettingsShortcut(
            "Wallpaper",
            "Open Android's wallpaper picker.",
            Intent.ACTION_SET_WALLPAPER
        ),
        PhoneSettingsShortcut(
            "Display",
            "Adjust display preferences supported by the device.",
            "android.settings.DISPLAY_SETTINGS"
        ),
        PhoneSettingsShortcut(
            "Sound",
            "Manage ringtone, volume, and sound preferences.",
            "android.settings.SOUND_SETTINGS"
        ),
        PhoneSettingsShortcut(
            "Notifications",
            "Manage app notifications and notification preferences.",
            "android.settings.NOTIFICATION_SETTINGS"
        ),
        PhoneSettingsShortcut(
            "Apps",
            "Review installed apps and their Android app settings.",
            "android.settings.APPLICATION_SETTINGS"
        ),
        PhoneSettingsShortcut(
            "Default apps",
            "Choose supported default apps such as browser and assistant.",
            "android.settings.MANAGE_DEFAULT_APPS_SETTINGS"
        ),
        PhoneSettingsShortcut(
            "Accessibility",
            "Open Android accessibility options. Enable services only when you understand their access.",
            "android.settings.ACCESSIBILITY_SETTINGS"
        ),
        PhoneSettingsShortcut(
            "All settings",
            "Open the main Android Settings app.",
            "android.settings.SETTINGS"
        )
    )

    fun open(context: Context, shortcut: PhoneSettingsShortcut): Boolean {
        val intent = Intent(shortcut.action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
