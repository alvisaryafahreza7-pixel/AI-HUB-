package com.aihub.app

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

data class HubReminder(val id: Long, val title: String, val note: String, val triggerAt: Long)

class ReminderStore(context: Context) : SQLiteOpenHelper(context.applicationContext, "aihub_reminders.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE reminders (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, note TEXT NOT NULL, trigger_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    fun add(title: String, note: String, triggerAt: Long): Long {
        require(title.isNotBlank()) { "Reminder title is required" }
        require(triggerAt > System.currentTimeMillis()) { "Choose a future time" }
        val values = android.content.ContentValues().apply {
            put("title", title.trim().take(100)); put("note", note.trim().take(500)); put("trigger_at", triggerAt)
        }
        return writableDatabase.insertOrThrow("reminders", null, values)
    }
    fun all(): List<HubReminder> {
        val out = mutableListOf<HubReminder>()
        readableDatabase.rawQuery("SELECT id,title,note,trigger_at FROM reminders ORDER BY trigger_at", null).use { c ->
            while (c.moveToNext()) out.add(HubReminder(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3)))
        }
        return out
    }
    fun delete(id: Long) { writableDatabase.delete("reminders", "id=?", arrayOf(id.toString())) }
}

object ReminderScheduler {
    const val CHANNEL = "aihub_reminders"
    fun schedule(context: Context, item: HubReminder) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("id", item.id); putExtra("title", item.title); putExtra("note", item.note)
        }
        val pending = PendingIntent.getBroadcast(context, item.id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.triggerAt, pending)
    }
    fun cancel(context: Context, id: Long) {
        val pending = PendingIntent.getBroadcast(context, id.toInt(), Intent(context, ReminderReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending); pending.cancel()
    }
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_DEFAULT)
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
    fun reschedule(context: Context) { ReminderStore(context).all().filter { it.triggerAt > System.currentTimeMillis() }.forEach { schedule(context, it) } }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) { ReminderScheduler.reschedule(context); return }
        ReminderScheduler.ensureChannel(context)
        val title = intent.getStringExtra("title") ?: "AI HUB reminder"
        val note = intent.getStringExtra("note").orEmpty()
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(context, ReminderScheduler.CHANNEL) else android.app.Notification.Builder(context)
        val notification = builder.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title)
            .setContentText(note.ifBlank { "It's time." }).setContentIntent(open).setAutoCancel(true).build()
        context.getSystemService(NotificationManager::class.java).notify(intent.getLongExtra("id", 0L).toInt(), notification)
        if (intent.hasExtra("id")) ReminderStore(context).delete(intent.getLongExtra("id", -1L))
    }
}

@Composable
fun ReminderCenter(store: ReminderStore) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedAt by remember { mutableStateOf(System.currentTimeMillis() + 3600000L) }
    var items by remember { mutableStateOf(store.all()) }
    var status by remember { mutableStateOf("Local reminders use battery-friendly, inexact Android alarms.") }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "Notification permission granted." else "Notifications are disabled; enable them in Android settings."
    }
    Text("Personal reminders", style = MaterialTheme.typography.titleMedium)
    Text("Choose a date and time. Delivery can be slightly delayed by Android battery optimization.")
    OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Reminder title") }, singleLine = true)
    OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Note (optional)") }, minLines = 2)
    OutlinedButton(onClick = {
        val c = Calendar.getInstance().apply { timeInMillis = selectedAt }
        DatePickerDialog(context, { _, y, m, d ->
            val chosen = Calendar.getInstance().apply { timeInMillis = selectedAt; set(y, m, d) }
            TimePickerDialog(context, { _, h, min ->
                chosen.set(Calendar.HOUR_OF_DAY, h); chosen.set(Calendar.MINUTE, min); chosen.set(Calendar.SECOND, 0); chosen.set(Calendar.MILLISECOND, 0)
                selectedAt = chosen.timeInMillis
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }, Modifier.fillMaxWidth()) { Text("Choose date & time") }
    Text("Selected: " + DateFormat.getDateTimeInstance().format(Date(selectedAt)))
    Button(onClick = {
        try {
            val id = store.add(title, note, selectedAt)
            ReminderScheduler.ensureChannel(context)
            ReminderScheduler.schedule(context, HubReminder(id, title.trim().take(100), note.trim().take(500), selectedAt))
            title = ""; note = ""; items = store.all(); status = "Reminder scheduled on this device."
        } catch (e: Exception) { status = e.message ?: "Could not save reminder." }
    }, enabled = title.isNotBlank() && selectedAt > System.currentTimeMillis(), modifier = Modifier.fillMaxWidth()) { Text("Save & schedule") }
    if (Build.VERSION.SDK_INT >= 33) {
        OutlinedButton(onClick = { notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS) }, modifier = Modifier.fillMaxWidth()) { Text("Allow reminder notifications") }
    }
    Text(status, color = MaterialTheme.colorScheme.secondary)
    Text("Upcoming", style = MaterialTheme.typography.titleSmall)
    if (items.isEmpty()) Text("No upcoming reminders.")
    items.forEach { item ->
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                    if (item.note.isNotBlank()) Text(item.note)
                    Text(DateFormat.getDateTimeInstance().format(Date(item.triggerAt)), style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = { ReminderScheduler.cancel(context, item.id); store.delete(item.id); items = store.all(); status = "Reminder cancelled." }) { Text("Cancel") }
            }
        }
    }
}
