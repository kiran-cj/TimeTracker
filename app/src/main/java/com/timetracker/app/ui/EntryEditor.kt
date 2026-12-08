package com.timetracker.app.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.timetracker.app.TimeText
import com.timetracker.app.data.AppDatabase
import com.timetracker.app.data.Entry
import com.timetracker.app.data.Job
import com.timetracker.app.notify.Notifier
import com.timetracker.app.notify.Scheduler
import kotlinx.coroutines.launch
import java.time.LocalDate

private val breakChoices = listOf(0, 15, 30, 45, 60)

/** Add or change one day for one job: start and end on half-hour wheels, optional unpaid break. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditor(jobs: List<Job>, initialJobId: Long, initialDay: Long, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val db = remember { AppDatabase.get(context) }
    val scope = rememberCoroutineScope()

    var jobId by remember { mutableLongStateOf(if (jobs.any { it.id == initialJobId }) initialJobId else jobs.first().id) }
    var day by remember { mutableLongStateOf(initialDay) }
    var worked by remember { mutableStateOf(true) }
    var start by remember { mutableIntStateOf(9 * 60) }
    var end by remember { mutableIntStateOf(17 * 60) }
    var breakMin by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    var exists by remember { mutableStateOf(false) }
    val job = jobs.first { it.id == jobId }

    // Load what's saved for this job and day, or start from the job's usual shift.
    LaunchedEffect(jobId, day) {
        val e = db.entries().get(jobId, day)
        exists = e != null && e.status != Entry.PENDING
        worked = e?.status != Entry.OFF
        start = e?.startMin ?: job.lastStartMin
        end = e?.endMin ?: job.lastEndMin
        breakMin = e?.breakMin ?: 0
        note = e?.note ?: ""
    }

    val paid = (Entry.span(start, end) - breakMin).coerceAtLeast(0)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(Modifier.fillMaxWidth().padding(16.dp)) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(if (exists) "Edit hours" else "Log hours", style = MaterialTheme.typography.titleLarge)

                if (jobs.size > 1) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        jobs.forEach { j ->
                            FilterChip(
                                selected = j.id == jobId, onClick = { jobId = j.id },
                                label = { Text(j.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(j.color), selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }

                OutlinedButton(onClick = {
                    val d = LocalDate.ofEpochDay(day)
                    DatePickerDialog(context, { _, y, m, dd ->
                        day = LocalDate.of(y, m + 1, dd).toEpochDay()
                    }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                }) { Text(TimeText.day(LocalDate.ofEpochDay(day))) }

                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = worked, onClick = { worked = true },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text(if (job.isPaidWork) "Worked" else "Did it") }
                    SegmentedButton(
                        selected = !worked, onClick = { worked = false },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text(if (job.isPaidWork) "Day off" else "Not today") }
                }

                if (worked) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Start", style = MaterialTheme.typography.labelLarge)
                            TimeWheel(start, { start = it })
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("End", style = MaterialTheme.typography.labelLarge)
                            TimeWheel(end, { end = it })
                        }
                    }

                    Text(if (job.isPaidWork) "Unpaid break" else "Break", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        breakChoices.forEach { b ->
                            FilterChip(
                                selected = breakMin == b, onClick = { breakMin = b },
                                label = { Text(if (b == 0) "None" else "$b min") },
                            )
                        }
                    }

                    Column {
                        Text("Hours", style = MaterialTheme.typography.labelLarge)
                        Text(TimeText.duration(paid), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                        if (end < start) Text("Ends after midnight", style = MaterialTheme.typography.bodySmall)
                        if (job.effectiveRate > 0) {
                            Text("≈ ${TimeText.money(paid / 60.0 * job.effectiveRate)}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    OutlinedTextField(
                        value = note, onValueChange = { note = it },
                        label = { Text("Note (optional)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (exists) {
                        TextButton(onClick = {
                            scope.launch {
                                db.entries().delete(jobId, day)
                                onDismiss()
                            }
                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = {
                        scope.launch {
                            if (worked) {
                                db.entries().upsert(Entry(jobId, day, Entry.WORKED, start, end, breakMin, paid, note.trim()))
                                db.jobs().update(job.copy(lastStartMin = start, lastEndMin = end))
                            } else {
                                db.entries().upsert(Entry(jobId, day, Entry.OFF))
                            }
                            if (day == LocalDate.now().toEpochDay()) {
                                Scheduler.cancelEvening(context, jobId)
                                Notifier.cancelFor(context, jobId)
                            }
                            onDismiss()
                        }
                    }) { Text("Save") }
                }
            }
        }
    }
}
