package com.timetracker.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.timetracker.app.MainActivity
import com.timetracker.app.R
import com.timetracker.app.TimeText
import com.timetracker.app.data.Job
import java.time.LocalDate

object Notifier {
    private const val CHANNEL = "job_questions"

    fun morningId(jobId: Long) = (jobId * 2).toInt() + 1000
    fun eveningId(jobId: Long) = (jobId * 2).toInt() + 1001

    fun createChannels(context: Context) {
        val ch = NotificationChannel(CHANNEL, "Daily questions", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Morning \"working today?\" and evening \"log your hours\" reminders"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun canPost(context: Context) =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun action(context: Context, action: String, jobId: Long, day: Long, k: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, (jobId * 100 + k).toInt(),
            Intent(context, ActionReceiver::class.java).setAction(action)
                .putExtra(Scheduler.EXTRA_JOB, jobId).putExtra(Scheduler.EXTRA_DAY, day),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun openEntry(context: Context, jobId: Long, day: Long, k: Int): PendingIntent =
        PendingIntent.getActivity(
            context, (jobId * 100 + k).toInt(),
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_JOB, jobId)
                .putExtra(MainActivity.EXTRA_DAY, day)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun showMorning(context: Context, job: Job, day: Long) {
        if (!canPost(context)) return
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_clock)
            .setColor(job.color.toInt())
            .setContentTitle(if (job.isPaidWork) "${job.name}: working today?" else "Doing ${job.name} today?")
            .setContentText(TimeText.day(LocalDate.ofEpochDay(day)))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openEntry(context, job.id, day, 10))
            .setAutoCancel(true)
            .addAction(0, "Yes", action(context, ActionReceiver.ACTION_YES, job.id, day, 11))
            .addAction(0, "No", action(context, ActionReceiver.ACTION_NO, job.id, day, 12))
            .build()
        NotificationManagerCompat.from(context).notify(morningId(job.id), n)
    }

    fun showEvening(context: Context, job: Job, day: Long) {
        if (!canPost(context)) return
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_clock)
            .setColor(job.color.toInt())
            .setContentTitle(if (job.isPaidWork) "${job.name}: how was your shift?" else "${job.name}: how long did it take?")
            .setContentText("Tap to set your start and end time")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openEntry(context, job.id, day, 20))
            .setAutoCancel(true)
            .addAction(0, "Log hours", openEntry(context, job.id, day, 21))
            .addAction(0, "Remind me in 1 hour", action(context, ActionReceiver.ACTION_SNOOZE, job.id, day, 22))
            .build()
        NotificationManagerCompat.from(context).notify(eveningId(job.id), n)
    }

    fun cancelFor(context: Context, jobId: Long) {
        NotificationManagerCompat.from(context).cancel(morningId(jobId))
        NotificationManagerCompat.from(context).cancel(eveningId(jobId))
    }
}
