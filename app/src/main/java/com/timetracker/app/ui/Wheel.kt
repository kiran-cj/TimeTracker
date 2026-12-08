package com.timetracker.app.ui

import android.widget.NumberPicker
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.timetracker.app.Slots

/** A scroll wheel with every half hour of the day (12:00 AM ... 11:30 PM). */
@Composable
fun TimeWheel(minutes: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            NumberPicker(ctx).apply {
                minValue = 0
                maxValue = Slots.labels.size - 1
                displayedValues = Slots.labels
                wrapSelectorWheel = true
                descendantFocusability = NumberPicker.FOCUS_BLOCK_DESCENDANTS // scroll only, no keyboard
            }
        },
        update = { picker ->
            val idx = Slots.index(minutes)
            if (picker.value != idx) picker.value = idx
            picker.setOnValueChangedListener { _, _, new -> onChange(Slots.minutes(new)) }
        },
    )
}
