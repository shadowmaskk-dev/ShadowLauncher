package com.shadowmaskk.shadowlauncher

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val Scheme = darkColorScheme(
    primary = Color(0xFFE8A9A4),
    onPrimary = Color(0xFF5A0000),
    primaryContainer = Color(0xFF6B0000),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFC9A5A1),
    background = Color(0xFF120A0B),
    onBackground = Color(0xFFEBDDDC),
    surface = Color(0xFF1B1112),
    onSurface = Color(0xFFEBDDDC),
    onSurfaceVariant = Color(0xFFB9A5A3),
    surfaceContainer = Color(0xFF241819),
)

@Composable
fun ShadowTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme) {
        CompositionLocalProvider(LocalContentColor provides Scheme.onSurface) {
            content()
        }
    }
}
