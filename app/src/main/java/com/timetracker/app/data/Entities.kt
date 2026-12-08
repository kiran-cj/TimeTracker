package com.timetracker.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/** A job or task you track separately, with its own pay rate and reminder times. */
@Entity(tableName = "jobs")
data class Job(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** ARGB colour used for this job's calendar. */
    val color: Long,
    /** Paid work shows pay; other tasks just track hours. */
    val isPaidWork: Boolean = true,
    /** Pay per hour, 0 = not set. Ignored when not paid work. */
    val hourlyRate: Double = 0.0,
    val remindersOn: Boolean = true,
    /** Minutes after midnight for "working today?". Default 7:00 AM. */
    val morningMin: Int = 7 * 60,
    /** Minutes after midnight for "log your hours". Default 6:00 PM. */
    val eveningMin: Int = 18 * 60,
    /** Last start/end used, so a new entry starts from the usual shift. */
    val lastStartMin: Int = 9 * 60,
    val lastEndMin: Int = 17 * 60,
) {
    /** Rate to use for pay estimates (0 for tasks that aren't paid work). */
    val effectiveRate: Double get() = if (isPaidWork) hourlyRate else 0.0
}

/** One row per job per calendar day. */
@Entity(
    tableName = "entries",
    primaryKeys = ["jobId", "day"],
    foreignKeys = [ForeignKey(Job::class, ["id"], ["jobId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("day")],
)
data class Entry(
    val jobId: Long,
    /** LocalDate.toEpochDay() of the day the shift started. */
    val day: Long,
    /** PENDING = said "yes" in the morning but no hours yet, WORKED, or OFF. */
    val status: String,
    val startMin: Int? = null,
    val endMin: Int? = null,
    val breakMin: Int = 0,
    /** Paid minutes (shift length minus break). */
    val workedMin: Int = 0,
    val note: String = "",
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(day)

    companion object {
        const val PENDING = "PENDING"
        const val WORKED = "WORKED"
        const val OFF = "OFF"

        /** Shift length; an end before the start means it ran past midnight. */
        fun span(startMin: Int, endMin: Int): Int = ((endMin - startMin) + 24 * 60) % (24 * 60)
    }
}

/** Colours offered for jobs. */
val JobColors = listOf(
    0xFF1E5B4FL, 0xFF2F5DA8L, 0xFF8A3FA0L, 0xFFC2553AL, 0xFFB08A1EL, 0xFF3B7D2EL, 0xFF5B5F66L,
)
