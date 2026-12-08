package com.timetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.timetracker.app.data.Entry
import java.time.LocalDate
import java.time.YearMonth

private val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")

/**
 * Month grid. Days with logged hours are filled in the job's colour with the hours shown;
 * days off and unlogged days are greyed; a "yes" with no hours yet is outlined in red.
 */
@Composable
fun MonthCalendar(
    month: YearMonth,
    entries: List<Entry>,
    colorOf: (Long) -> Color,
    onDayClick: (Long) -> Unit,
) {
    val byDay = entries.groupBy { it.day }
    val today = LocalDate.now()
    val lead = month.atDay(1).dayOfWeek.value - 1 // weeks start on Monday
    val rows = (lead + month.lengthOfMonth() + 6) / 7
    val error = MaterialTheme.colorScheme.error
    val primary = MaterialTheme.colorScheme.primary

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            weekdays.forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = GreyText)
            }
        }
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in 0 until 7) {
                    val n = r * 7 + c - lead + 1
                    if (n < 1 || n > month.lengthOfMonth()) {
                        Box(Modifier.weight(1f).aspectRatio(1f))
                        continue
                    }
                    val date = month.atDay(n)
                    val dayEntries = byDay[date.toEpochDay()].orEmpty()
                    val worked = dayEntries.filter { it.status == Entry.WORKED }
                    val pending = dayEntries.any { it.status == Entry.PENDING }
                    val minutes = worked.sumOf { it.workedMin }
                    val isWorked = worked.isNotEmpty()
                    val future = date.isAfter(today)
                    val shape = RoundedCornerShape(10.dp)
                    val fill = when {
                        isWorked -> colorOf(worked.first().jobId)
                        future -> Color.Transparent
                        else -> GreyCell
                    }
                    var m = Modifier.weight(1f).aspectRatio(1f).clip(shape).background(fill)
                    if (pending && !isWorked) m = m.border(2.dp, error, shape)
                    else if (date == today && !isWorked) m = m.border(2.dp, primary, shape)
                    Box(m.clickable { onDayClick(date.toEpochDay()) }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                n.toString(),
                                color = if (isWorked) Color.White else GreyText,
                                fontWeight = if (isWorked || date == today) FontWeight.SemiBold else FontWeight.Normal,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (isWorked) {
                                val h = minutes / 60.0
                                Text(
                                    if (minutes % 60 == 0) "${minutes / 60}h" else "%.1fh".format(h),
                                    color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
