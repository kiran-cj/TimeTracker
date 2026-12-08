package com.timetracker.app.data

import android.content.Context

/** App-wide settings. Per-job settings live in the Job table. */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Job shown when the app opens (-1 = all jobs). */
    var selectedJobId: Long
        get() = sp.getLong("selected_job", -1)
        set(v) = sp.edit().putLong("selected_job", v).apply()
}
