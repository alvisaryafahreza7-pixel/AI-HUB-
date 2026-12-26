package com.aihub.app

import android.content.Context
import android.content.Intent
import android.app.NotificationManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

object AndroidControlCenter {
    fun openWifi(context: Context): Boolean = open(context,
        if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS))

    fun openBluetooth(context: Context): Boolean = open(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))

    fun autoRotateEnabled(context: Context): Boolean = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
    }.getOrDefault(false)

    fun setAutoRotate(context: Context, enabled: Boolean): Boolean {
        if (!canWriteSettings(context)) return false
        return runCatching {
            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (enabled) 1 else 0)
        }.getOrDefault(false)
    }

    fun canControlDoNotDisturb(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 23) return false
        return (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .isNotificationPolicyAccessGranted
    }

    fun doNotDisturbEnabled(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT < 23 || !canControlDoNotDisturb(context)) false
        else (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE
    }.getOrDefault(false)

    fun setDoNotDisturb(context: Context, enabled: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < 23 || !canControlDoNotDisturb(context)) return false
        return runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .setInterruptionFilter(if (enabled) NotificationManager.INTERRUPTION_FILTER_NONE
                    else NotificationManager.INTERRUPTION_FILTER_ALL)
            true
        }.getOrDefault(false)
    }

    fun openRotation(context: Context): Boolean = open(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))

    fun openDoNotDisturb(context: Context): Boolean = open(context,
        if (Build.VERSION.SDK_INT >= 23) Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        else Intent(Settings.ACTION_SOUND_SETTINGS))

    fun maxMusicVolume(context: Context): Int =
        context.getSystemService(Context.AUDIO_SERVICE).let { it as AudioManager }
            .getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    fun musicVolume(context: Context): Int =
        (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
            .getStreamVolume(AudioManager.STREAM_MUSIC)

    fun setMusicVolume(context: Context, value: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(0, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)), 0)
    }

    fun canWriteSettings(context: Context): Boolean =
        Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(context)

    fun brightness(context: Context): Int = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128).coerceIn(0, 255)
    }.getOrDefault(128)

    fun setBrightness(context: Context, value: Int): Boolean {
        if (!canWriteSettings(context)) return false
        return runCatching {
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value.coerceIn(1, 255))
        }.getOrDefault(false)
    }

    fun requestWriteSettings(context: Context): Boolean = open(context,
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
        })

    private fun open(context: Context, intent: Intent): Boolean = runCatching {
        if (intent.resolveActivity(context.packageManager) == null) return false
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)
}

@Composable
fun AndroidControlCenterPanel() {
    val context = LocalContext.current
    val maxVolume = remember(context) { AndroidControlCenter.maxMusicVolume(context) }
    var volume by remember(context) { mutableFloatStateOf(AndroidControlCenter.musicVolume(context).toFloat()) }
    var brightness by remember(context) { mutableFloatStateOf(AndroidControlCenter.brightness(context).toFloat()) }
    var message by remember { androidx.compose.runtime.mutableStateOf("Volume control is available. Grant the relevant Android access to enable direct system controls.") }
    var autoRotate by remember(context) { mutableStateOf(AndroidControlCenter.autoRotateEnabled(context)) }
    var dndEnabled by remember(context) { mutableStateOf(AndroidControlCenter.doNotDisturbEnabled(context)) }
    var dndAccess by remember(context) { mutableStateOf(AndroidControlCenter.canControlDoNotDisturb(context)) }
    val canWrite = AndroidControlCenter.canWriteSettings(context)

    Text("Android Control Center", style = MaterialTheme.typography.titleMedium)
    Text("Direct controls are used only where Android permits them. Wi-Fi, Bluetooth, rotation and Do Not Disturb open Android-managed settings or panels.")
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Media volume • ${volume.toInt()} / $maxVolume", style = MaterialTheme.typography.titleSmall)
            Slider(value = volume, onValueChange = { volume = it }, valueRange = 0f..maxVolume.toFloat(),
                onValueChangeFinished = { AndroidControlCenter.setMusicVolume(context, volume.toInt()) })
            OutlinedButton(onClick = { volume = AndroidControlCenter.musicVolume(context).toFloat() }) { Text("Refresh volume") }
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Screen brightness • ${(brightness / 255f * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
            Slider(value = brightness, onValueChange = { brightness = it },
                valueRange = 1f..255f, enabled = canWrite,
                onValueChangeFinished = {
                    message = if (AndroidControlCenter.setBrightness(context, brightness.toInt())) "System brightness updated."
                    else "Could not update system brightness. Check Android access."
                })
            if (!canWrite) {
                Text("Grant Modify system settings to enable global brightness control.")
                Button(onClick = {
                    message = if (AndroidControlCenter.requestWriteSettings(context)) "Opened Android's Modify system settings page."
                    else "Android settings page is unavailable."
                }, modifier = Modifier.fillMaxWidth()) { Text("Grant brightness access") }
            } else {
                OutlinedButton(onClick = { brightness = AndroidControlCenter.brightness(context).toFloat() }) { Text("Refresh brightness") }
            }
        }
    }
    Text("Direct system controls", style = MaterialTheme.typography.titleMedium)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Auto-rotate • " + if (autoRotate) "On" else "Off", style = MaterialTheme.typography.titleSmall)
            Button(onClick = {
                if (!AndroidControlCenter.canWriteSettings(context)) {
                    message = if (AndroidControlCenter.requestWriteSettings(context)) "Approve Modify system settings, return, then refresh."
                    else "Android settings page is unavailable."
                } else {
                    val changed = AndroidControlCenter.setAutoRotate(context, !autoRotate)
                    autoRotate = AndroidControlCenter.autoRotateEnabled(context)
                    message = if (changed) "Auto-rotate updated." else "Could not update auto-rotate."
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(if (autoRotate) "Turn auto-rotate off" else "Turn auto-rotate on") }
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Do Not Disturb • " + if (!dndAccess) "Access needed" else if (dndEnabled) "On" else "Off",
                style = MaterialTheme.typography.titleSmall)
            Button(onClick = {
                if (!AndroidControlCenter.canControlDoNotDisturb(context)) {
                    message = if (AndroidControlCenter.openDoNotDisturb(context)) "Grant Notification Policy Access, return, then refresh."
                    else "Android access settings are unavailable."
                } else {
                    val changed = AndroidControlCenter.setDoNotDisturb(context, !dndEnabled)
                    dndEnabled = AndroidControlCenter.doNotDisturbEnabled(context)
                    message = if (changed) "Do Not Disturb updated." else "Could not update Do Not Disturb."
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (!dndAccess) "Grant DND access" else if (dndEnabled) "Turn DND off" else "Turn DND on")
            }
            OutlinedButton(onClick = {
                dndAccess = AndroidControlCenter.canControlDoNotDisturb(context)
                dndEnabled = AndroidControlCenter.doNotDisturbEnabled(context)
                autoRotate = AndroidControlCenter.autoRotateEnabled(context)
                brightness = AndroidControlCenter.brightness(context).toFloat()
                message = "System control states refreshed."
            }, modifier = Modifier.fillMaxWidth()) { Text("Refresh system control states") }
            Text("Requires Android Notification Policy Access. Android displays the system consent screen.")
        }
    }
    Text("System panels", style = MaterialTheme.typography.titleMedium)
    listOf(
        "Wi-Fi" to { AndroidControlCenter.openWifi(context) },
        "Bluetooth" to { AndroidControlCenter.openBluetooth(context) },
        "Display settings" to { AndroidControlCenter.openRotation(context) },
        "Do Not Disturb access settings" to { AndroidControlCenter.openDoNotDisturb(context) }
    ).forEach { (label, action) ->
        OutlinedButton(onClick = {
            message = if (action()) "Opened Android settings: $label" else "This settings panel is unavailable on this device."
        }, modifier = Modifier.fillMaxWidth()) { Text(label) }
    }
    Text(message, color = MaterialTheme.colorScheme.secondary)
}
