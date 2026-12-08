package com.timetracker.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import com.timetracker.app.ui.AppRoot
import com.timetracker.app.ui.EditTarget

class MainActivity : ComponentActivity() {
    /** Entry to open in the editor (set when a notification is tapped). */
    private val editTarget = mutableStateOf<EditTarget?>(null)

    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readIntent(intent)
        if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { AppRoot(editTarget) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(intent: Intent?) {
        if (intent?.hasExtra(EXTRA_JOB) == true) {
            editTarget.value = EditTarget(
                intent.getLongExtra(EXTRA_JOB, -1),
                intent.getLongExtra(EXTRA_DAY, java.time.LocalDate.now().toEpochDay()),
            )
            intent.removeExtra(EXTRA_JOB)
        }
    }

    companion object {
        const val EXTRA_JOB = "job"
        const val EXTRA_DAY = "day"
    }
}
