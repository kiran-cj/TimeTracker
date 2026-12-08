package com.timetracker.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val colors = lightColorScheme(
    primary = Color(0xFF1E5B4F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EBE4),
    onPrimaryContainer = Color(0xFF0B2A24),
    secondaryContainer = Color(0xFFDDEBE6),
    background = Color(0xFFF7F7F4),
    surface = Color(0xFFF7F7F4),
    surfaceVariant = Color(0xFFECEBE5),
    error = Color(0xFFB3261E),
)

val GreyCell = Color(0xFFE4E3DE)
val GreyText = Color(0xFF8F8E88)

@Composable
fun AppTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, content = content)
