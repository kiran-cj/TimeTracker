package com.timetracker.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.timetracker.app.data.AppDatabase
import com.timetracker.app.data.Job

data class EditTarget(val jobId: Long, val day: Long)

/** Which job the job editor is showing: null id = a new job. */
private data class JobScreen(val jobId: Long?)

@Composable
fun AppRoot(editTarget: MutableState<EditTarget?>) {
    AppTheme {
        val context = LocalContext.current
        val db = remember { AppDatabase.get(context) }
        val jobs: List<Job>? by remember { db.jobs().observeAll() }.collectAsState(initial = null)
        var jobScreen by remember { mutableStateOf<JobScreen?>(null) }

        val list = jobs
        when {
            list == null -> Box(Modifier.fillMaxSize())
            list.isEmpty() -> JobEditor(jobId = null, firstTime = true, onDone = {})
            jobScreen != null -> {
                BackHandler { jobScreen = null }
                JobEditor(jobId = jobScreen!!.jobId, firstTime = false, onDone = { jobScreen = null })
            }
            else -> HomeScreen(
                jobs = list,
                editTarget = editTarget,
                onEditJob = { jobScreen = JobScreen(it) },
                onAddJob = { jobScreen = JobScreen(null) },
            )
        }
    }
}
