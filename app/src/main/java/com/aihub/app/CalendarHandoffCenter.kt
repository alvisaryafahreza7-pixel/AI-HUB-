package com.aihub.app

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun CalendarHandoffCenter() {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var startAt by remember { mutableStateOf(System.currentTimeMillis() + 3600000L) }
    var endAt by remember { mutableStateOf(System.currentTimeMillis() + 7200000L) }
    var status by remember { mutableStateOf("Events are handed to your installed calendar app for review and saving.") }
    Text("Calendar", style = MaterialTheme.typography.titleMedium)
    Text("Create an event in your calendar. Your calendar app opens so you can review it and choose where to save it.")
    OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Event title") }, singleLine = true)
    OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Details (optional)") }, minLines = 2)
    OutlinedButton(onClick = {
        val c = Calendar.getInstance().apply { timeInMillis = startAt }
        DatePickerDialog(context, { _, year, month, day ->
            val chosen = Calendar.getInstance().apply { timeInMillis = startAt; set(year, month, day) }
            TimePickerDialog(context, { _, hour, minute ->
                chosen.set(Calendar.HOUR_OF_DAY, hour); chosen.set(Calendar.MINUTE, minute); chosen.set(Calendar.SECOND, 0)
                startAt = chosen.timeInMillis
                endAt = startAt + 3600000L
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }, Modifier.fillMaxWidth()) { Text("Choose event date & time") }
    Text("Starts: " + DateFormat.getDateTimeInstance().format(Date(startAt)))
    Button(onClick = {
        try {
            val intent = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, title.trim().take(120))
                .putExtra(CalendarContract.Events.DESCRIPTION, description.trim().take(1000))
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startAt)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endAt)
            context.startActivity(intent)
            status = "Calendar app opened. Confirm the event there to save it."
        } catch (_: Exception) {
            status = "No compatible calendar app was found on this device."
        }
    }, enabled = title.isNotBlank() && startAt > System.currentTimeMillis(), modifier = Modifier.fillMaxWidth()) {
        Text("Review in calendar app")
    }
    Text(status, color = MaterialTheme.colorScheme.secondary)
}
