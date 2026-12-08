package com.timetracker.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.timetracker.app.TimeText
import com.timetracker.app.data.AppDatabase
import com.timetracker.app.data.Entry
import com.timetracker.app.data.Job
import com.timetracker.app.data.Prefs
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
private const val ALL = -1L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    jobs: List<Job>,
    editTarget: MutableState<EditTarget?>,
    onEditJob: (Long) -> Unit,
    onAddJob: () -> Unit,
) {
    val context = LocalContext.current
    val db = remember { AppDatabase.get(context) }
    val prefs = remember { Prefs(context) }
    var selected by remember {
        mutableStateOf(prefs.selectedJobId.takeIf { id -> id == ALL || jobs.any { it.id == id } } ?: jobs.first().id)
    }
    if (selected != ALL && jobs.none { it.id == selected }) selected = jobs.first().id
    var month by remember { mutableStateOf(YearMonth.now()) }

    val jobById = jobs.associateBy { it.id }
    val job = jobById[selected]
    val accent = job?.let { Color(it.color) } ?: MaterialTheme.colorScheme.primary
    val colorOf: (Long) -> Color = { id -> jobById[id]?.let { Color(it.color) } ?: Color.Gray }

    val entries by remember(month, selected) {
        db.entries().observeRange(
            if (selected == ALL) null else selected,
            month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay(),
        )
    }.collectAsState(initial = emptyList())

    val worked = entries.filter { it.status == Entry.WORKED }
    val totalMin = worked.sumOf { it.workedMin }
    val pay = worked.sumOf { (jobById[it.jobId]?.effectiveRate ?: 0.0) * it.workedMin / 60.0 }
    val daysWorked = worked.map { it.day }.distinct().size
    val missing = entries.count { it.status == Entry.PENDING }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TimeTracker") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = accent, titleContentColor = Color.White, actionIconContentColor = Color.White,
                ),
                actions = {
                    IconButton(onClick = { shareMonth(context, month, entries, jobById) }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share month")
                    }
                    if (job != null) {
                        IconButton(onClick = { onEditJob(job.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit reminders and settings")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editTarget.value = EditTarget(job?.id ?: jobs.first().id, LocalDate.now().toEpochDay()) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Log hours") },
                containerColor = accent, contentColor = Color.White,
            )
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        ) {
            // Job picker
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (jobs.size > 1) {
                        FilterChip(
                            selected = selected == ALL,
                            onClick = { selected = ALL; prefs.selectedJobId = ALL },
                            label = { Text("All") },
                        )
                    }
                    jobs.forEach { j ->
                        FilterChip(
                            selected = selected == j.id,
                            onClick = { selected = j.id; prefs.selectedJobId = j.id },
                            label = { Text(j.name) },
                            leadingIcon = { Box(Modifier.size(10.dp).background(Color(j.color), CircleShape)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(j.color).copy(alpha = 0.18f),
                            ),
                        )
                    }
                    AssistChip(onClick = onAddJob, label = { Text("New") }, leadingIcon = { Icon(Icons.Filled.Add, null) })
                }
            }
            // Month switcher
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month")
                    }
                    Text(month.format(monthFmt), style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    IconButton(onClick = { month = month.plusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month")
                    }
                }
            }
            // Summary
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(if (job != null) job.name else "Everything", style = MaterialTheme.typography.labelLarge)
                        Text(TimeText.duration(totalMin), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
                        Text("${TimeText.decimalHours(totalMin)} hours", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Stat(if (job == null || job.isPaidWork) "Days worked" else "Days done", daysWorked.toString())
                            if (pay > 0) Stat("Estimated pay", TimeText.money(pay))
                            if (missing > 0) Stat("Hours missing", missing.toString())
                        }
                        if (job == null) {
                            Spacer(Modifier.height(8.dp))
                            jobs.forEach { j ->
                                val mins = worked.filter { it.jobId == j.id }.sumOf { it.workedMin }
                                if (mins > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                        Box(Modifier.size(10.dp).background(Color(j.color), CircleShape))
                                        Text(j.name, Modifier.padding(start = 8.dp).weight(1f))
                                        Text(TimeText.duration(mins), fontWeight = FontWeight.SemiBold)
                                        if (j.effectiveRate > 0) {
                                            Text("  ${TimeText.money(mins / 60.0 * j.effectiveRate)}", color = GreyText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // Calendar
            item {
                MonthCalendar(month, entries, colorOf) { day ->
                    val forJob = job?.id ?: entries.firstOrNull { it.day == day }?.jobId ?: jobs.first().id
                    editTarget.value = EditTarget(forJob, day)
                }
                Spacer(Modifier.height(16.dp))
            }
            // Day list
            items(entries.filter { it.status != Entry.OFF }, key = { "${it.jobId}-${it.day}" }) { e ->
                EntryRow(e, if (job == null) jobById[e.jobId] else null) { editTarget.value = EditTarget(e.jobId, e.day) }
                HorizontalDivider()
            }
        }
    }

    editTarget.value?.let { t ->
        EntryEditor(jobs = jobs, initialJobId = t.jobId, initialDay = t.day, onDismiss = { editTarget.value = null })
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun EntryRow(e: Entry, showJob: Job?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showJob != null) {
                    Box(Modifier.size(10.dp).background(Color(showJob.color), CircleShape))
                    Spacer(Modifier.width(6.dp))
                }
                Text(TimeText.day(e.date) + (showJob?.let { " · ${it.name}" } ?: ""), style = MaterialTheme.typography.titleMedium)
            }
            val detail = if (e.status == Entry.PENDING) "Said yes, hours not logged yet" else buildString {
                if (e.startMin != null && e.endMin != null) append(TimeText.clock(e.startMin)).append(" – ").append(TimeText.clock(e.endMin))
                if (e.breakMin > 0) append(" · ${e.breakMin} min break")
                if (e.note.isNotBlank()) append(" · ").append(e.note)
            }
            Text(
                detail, style = MaterialTheme.typography.bodyMedium,
                color = if (e.status == Entry.PENDING) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (e.status == Entry.WORKED) {
            Text(TimeText.duration(e.workedMin), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun shareMonth(context: Context, month: YearMonth, entries: List<Entry>, jobs: Map<Long, Job>) {
    val worked = entries.filter { it.status == Entry.WORKED }
    val text = buildString {
        appendLine("Hours for ${month.format(monthFmt)}")
        for ((jobId, list) in worked.groupBy { it.jobId }) {
            val j = jobs[jobId] ?: continue
            val total = list.sumOf { it.workedMin }
            appendLine()
            appendLine(j.name)
            for (e in list.sortedBy { it.day }) {
                append("  ").append(TimeText.day(e.date)).append(": ")
                if (e.startMin != null && e.endMin != null) {
                    append(TimeText.clock(e.startMin)).append(" – ").append(TimeText.clock(e.endMin))
                    if (e.breakMin > 0) append(" (−${e.breakMin} min break)")
                    append(" = ")
                }
                appendLine(TimeText.duration(e.workedMin))
            }
            append("  Total: ${TimeText.duration(total)} (${TimeText.decimalHours(total)} h), ${list.size} days")
            if (j.effectiveRate > 0) append(", est. pay ${TimeText.money(total / 60.0 * j.effectiveRate)}")
            appendLine()
        }
        if (worked.isEmpty()) appendLine("Nothing logged.")
    }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Share month"))
}
