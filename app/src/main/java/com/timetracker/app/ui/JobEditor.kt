package com.timetracker.app.ui

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.timetracker.app.TimeText
import com.timetracker.app.data.AppDatabase
import com.timetracker.app.data.Job
import com.timetracker.app.data.JobColors
import com.timetracker.app.data.Prefs
import com.timetracker.app.notify.Notifier
import com.timetracker.app.notify.Scheduler
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Create or edit a job: name, colour, pay per hour and its own reminder times.
 * With [firstTime] it doubles as the welcome screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobEditor(jobId: Long?, firstTime: Boolean, onDone: () -> Unit) {
    val context = LocalContext.current
    val db = remember { AppDatabase.get(context) }
    val scope = rememberCoroutineScope()

    var loaded by remember { mutableStateOf<Job?>(null) }
    var name by remember { mutableStateOf("") }
    var color by remember { mutableLongStateOf(JobColors[0]) }
    var rate by remember { mutableStateOf("") }
    var paidWork by remember { mutableStateOf(true) }
    var remindersOn by remember { mutableStateOf(true) }
    var morning by remember { mutableIntStateOf(7 * 60) }
    var evening by remember { mutableIntStateOf(18 * 60) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(jobId) {
        if (jobId != null) {
            db.jobs().get(jobId)?.let { j ->
                loaded = j
                name = j.name
                color = j.color
                rate = if (j.hourlyRate > 0) j.hourlyRate.toString() else ""
                paidWork = j.isPaidWork
                remindersOn = j.remindersOn
                morning = j.morningMin
                evening = j.eveningMin
            }
        } else {
            // Give each new job a colour that isn't taken yet.
            val used = db.jobs().all().map { it.color }.toSet()
            color = JobColors.firstOrNull { it !in used } ?: JobColors[0]
        }
    }

    fun pick(current: Int, set: (Int) -> Unit) =
        TimePickerDialog(context, { _, h, m -> set(h * 60 + m) }, current / 60, current % 60, false).show()

    fun save() {
        val base = loaded ?: Job(name = "", color = color)
        val job = base.copy(
            name = name.trim().ifEmpty { "My job" },
            color = color,
            isPaidWork = paidWork,
            hourlyRate = rate.replace(',', '.').toDoubleOrNull() ?: 0.0,
            remindersOn = remindersOn,
            morningMin = morning,
            eveningMin = evening,
        )
        scope.launch {
            val saved = if (loaded == null) job.copy(id = db.jobs().insert(job)) else job.also { db.jobs().update(it) }
            Scheduler.schedule(context, saved)
            Prefs(context).selectedJobId = saved.id
            onDone()
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (firstTime) "Welcome" else if (jobId == null) "New job or task" else "Edit job or task") },
            navigationIcon = {
                if (!firstTime) IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            },
        )
    }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (firstTime) {
                Text(
                    "Add the first job or task you want to track. Each one gets its own reminders, " +
                        "hours and monthly total. You can add more later.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Name (e.g. Café job, Study, Gym)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Colour", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                JobColors.forEach { c ->
                    Box(
                        Modifier.size(36.dp).background(Color(c), CircleShape)
                            .then(if (c == color) Modifier.border(3.dp, Color.Black.copy(alpha = 0.6f), CircleShape) else Modifier)
                            .clickable { color = c },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("This is paid work", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (paidWork) "Shows estimated pay from your hourly rate" else "Only hours are tracked, no pay",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = paidWork, onCheckedChange = { paidWork = it })
            }
            if (paidWork) OutlinedTextField(
                value = rate, onValueChange = { rate = it },
                label = { Text("Pay per hour (optional)") },
                supportingText = { Text("Used to estimate pay for the month") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daily reminders", style = MaterialTheme.typography.titleMedium)
                    Text("Ask every morning, and in the evening if you said yes", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = remindersOn, onCheckedChange = { remindersOn = it })
            }
            if (remindersOn) {
                TimeRow(if (paidWork) "\"Working today?\" at" else "\"Doing it today?\" at", morning) { pick(morning) { morning = it } }
                TimeRow("\"Log your hours\" at", evening) { pick(evening) { evening = it } }
            }
            if (Build.VERSION.SDK_INT >= 31 && !Scheduler.canExact(context)) {
                Text(
                    "Reminders may arrive a few minutes late. Allow \"Alarms & reminders\" for on-time notifications.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                    )
                }) { Text("Allow on-time reminders") }
            }
            Button(onClick = { save() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (firstTime) "Get started" else "Save")
            }
            loaded?.let { j ->
                OutlinedButton(
                    onClick = { Notifier.showMorning(context, j, LocalDate.now().toEpochDay()) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Send a test notification") }
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Delete this job or task", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${loaded?.name}?") },
            text = { Text("This removes it and all of its logged hours.") },
            confirmButton = {
                TextButton(onClick = {
                    val j = loaded ?: return@TextButton
                    scope.launch {
                        Scheduler.cancelAll(context, j.id)
                        Notifier.cancelFor(context, j.id)
                        db.jobs().delete(j)
                        Prefs(context).selectedJobId = -1
                        confirmDelete = false
                        onDone()
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun TimeRow(label: String, minutes: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        OutlinedButton(onClick = onClick) { Text(TimeText.clock(minutes)) }
    }
}
