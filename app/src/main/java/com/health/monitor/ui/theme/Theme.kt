package com.health.monitor.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val Pink = Color(0xFFF472B6)
val PinkDark = Color(0xFFD4468A)
val PinkLight = Color(0xFFFFE0F0)
val PinkContainer = Color(0xFFFFF0F8)
val Purple = Color(0xFF9C27B0)
val Red = Color(0xFFE53935)
val Orange = Color(0xFFFB8C00)
val Green = Color(0xFF43A047)
val Blue = Color(0xFF1E88E5)
val Gray = Color(0xFF9E9E9E)
val LightGray = Color(0xFFF5F5F5)
val DarkText = Color(0xFF1A1A2E)

private val LightColorScheme = lightColorScheme(
    primary = Pink,
    onPrimary = Color.White,
    primaryContainer = PinkContainer,
    onPrimaryContainer = PinkDark,
    secondary = Purple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E5F5),
    background = Color(0xFFFDF2F8),
    onBackground = DarkText,
    surface = Color.White,
    onSurface = DarkText,
    surfaceVariant = LightGray,
    onSurfaceVariant = Color(0xFF666666),
    error = Red,
    onError = Color.White,
    outline = Color(0xFFE0E0E0)
)

@Composable
fun HealthMonitorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.White.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
