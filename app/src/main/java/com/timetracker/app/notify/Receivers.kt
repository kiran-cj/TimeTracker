package com.timetracker.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.timetracker.app.data.AppDatabase
import com.timetracker.app.data.Entry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

private fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try { block() } finally { pending.finish() }
    }
}

/** Fires at each job's morning and evening times. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val jobId = intent.getLongExtra(Scheduler.EXTRA_JOB, -1)
        val day = intent.getLongExtra(Scheduler.EXTRA_DAY, LocalDate.now().toEpochDay())
        runAsync {
            val db = AppDatabase.get(context)
            val job = db.jobs().get(jobId) ?: return@runAsync
            when (intent.action) {
                Scheduler.ACTION_MORNING -> {
                    Scheduler.schedule(context, job) // line up tomorrow's question
                    if (db.entries().get(jobId, day) == null) Notifier.showMorning(context, job, day)
                }
                Scheduler.ACTION_EVENING -> {
                    if (db.entries().get(jobId, day)?.status == Entry.PENDING) Notifier.showEvening(context, job, day)
                }
            }
        }
    }
}

/** Handles the Yes / No / Remind-me buttons on the notifications. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val jobId = intent.getLongExtra(Scheduler.EXTRA_JOB, -1)
        val day = intent.getLongExtra(Scheduler.EXTRA_DAY, LocalDate.now().toEpochDay())
        val nm = NotificationManagerCompat.from(context)
        runAsync {
            val db = AppDatabase.get(context)
            val job = db.jobs().get(jobId) ?: return@runAsync
            when (intent.action) {
                ACTION_YES -> {
                    nm.cancel(Notifier.morningId(jobId))
                    val existing = db.entries().get(jobId, day)
                    if (existing == null || existing.status == Entry.OFF) {
                        db.entries().upsert(Entry(jobId = jobId, day = day, status = Entry.PENDING))
                    }
                    Scheduler.scheduleEvening(context, job, day)
                }
                ACTION_NO -> {
                    nm.cancel(Notifier.morningId(jobId))
                    db.entries().upsert(Entry(jobId = jobId, day = day, status = Entry.OFF))
                    Scheduler.cancelEvening(context, jobId)
                }
                ACTION_SNOOZE -> {
                    nm.cancel(Notifier.eveningId(jobId))
                    Scheduler.snoozeEvening(context, jobId, day)
                }
            }
        }
    }

    companion object {
        const val ACTION_YES = "com.timetracker.app.YES"
        const val ACTION_NO = "com.timetracker.app.NO"
        const val ACTION_SNOOZE = "com.timetracker.app.SNOOZE"
    }
}

/** Alarms are wiped on reboot or when the clock changes, so set them again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync { Scheduler.rescheduleAll(context) }
    }
}
