package com.timetracker.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.timetracker.app.data.AppDatabase
import com.timetracker.app.data.Job
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Sets each job's morning and evening alarms. */
object Scheduler {
    const val ACTION_MORNING = "com.timetracker.app.MORNING"
    const val ACTION_EVENING = "com.timetracker.app.EVENING"
    const val EXTRA_JOB = "job"
    const val EXTRA_DAY = "day"

    // Each job gets its own request codes so alarms don't overwrite each other.
    private fun rcMorning(jobId: Long) = (jobId * 10 + 1).toInt()
    private fun rcEvening(jobId: Long) = (jobId * 10 + 2).toInt()

    suspend fun rescheduleAll(context: Context) {
        val db = AppDatabase.get(context)
        val today = LocalDate.now().toEpochDay()
        for (job in db.jobs().all()) {
            schedule(context, job)
            if (job.remindersOn && db.entries().get(job.id, today)?.status == com.timetracker.app.data.Entry.PENDING) {
                scheduleEvening(context, job, today, fireNowIfPast = false)
            }
        }
    }

    /** (Re)set the next morning question for [job], or cancel its alarms if reminders are off. */
    fun schedule(context: Context, job: Job) {
        if (!job.remindersOn) {
            cancelAll(context, job.id)
            return
        }
        val now = LocalDateTime.now()
        var at = LocalDate.now().atStartOfDay().plusMinutes(job.morningMin.toLong())
        if (!at.isAfter(now)) at = at.plusDays(1)
        set(context, at, intent(context, ACTION_MORNING, job.id, at.toLocalDate().toEpochDay()), rcMorning(job.id))
    }

    /** Evening question for [day]. If that time has passed, it fires right away (or is skipped). */
    fun scheduleEvening(context: Context, job: Job, day: Long, fireNowIfPast: Boolean = true) {
        var at = LocalDate.ofEpochDay(day).atStartOfDay().plusMinutes(job.eveningMin.toLong())
        val now = LocalDateTime.now()
        if (at.isBefore(now)) {
            if (!fireNowIfPast) return
            at = now.plusSeconds(5)
        }
        set(context, at, intent(context, ACTION_EVENING, job.id, day), rcEvening(job.id))
    }

    fun snoozeEvening(context: Context, jobId: Long, day: Long, minutes: Long = 60) {
        set(context, LocalDateTime.now().plusMinutes(minutes), intent(context, ACTION_EVENING, jobId, day), rcEvening(jobId))
    }

    fun cancelEvening(context: Context, jobId: Long) = cancel(context, ACTION_EVENING, rcEvening(jobId))

    fun cancelAll(context: Context, jobId: Long) {
        cancel(context, ACTION_MORNING, rcMorning(jobId))
        cancel(context, ACTION_EVENING, rcEvening(jobId))
    }

    fun canExact(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
    }

    private fun intent(context: Context, action: String, jobId: Long, day: Long) =
        Intent(context, AlarmReceiver::class.java).setAction(action)
            .putExtra(EXTRA_JOB, jobId).putExtra(EXTRA_DAY, day)

    private fun set(context: Context, at: LocalDateTime, intent: Intent, rc: Int) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context, rc, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (canExact(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        } else {
            // Without the "Alarms & reminders" permission Android may deliver this a few minutes late.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        }
    }

    private fun cancel(context: Context, action: String, rc: Int) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context, rc, Intent(context, AlarmReceiver::class.java).setAction(action),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        am.cancel(pi)
        pi.cancel()
    }
}
