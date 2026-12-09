package com.edsonivo.m633.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.edsonivo.m633.core.ThemeMode

data class Extra(val muted: Color, val line: Color, val dark: Boolean)

val LocalExtra = staticCompositionLocalOf { Extra(Color.Gray, Color.LightGray, false) }

private val Light = lightColorScheme(
    primary = Color(0xFF245C45),
    onPrimary = Color(0xFFFFFCF7),
    primaryContainer = Color(0xFFDCE9E0),
    onPrimaryContainer = Color(0xFF123526),
    secondary = Color(0xFFC48A12),
    secondaryContainer = Color(0xFFDCE9E0),
    onSecondaryContainer = Color(0xFF123526),
    background = Color(0xFFF7F4EE),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFFFFCF7),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFEDE7DC),
    onSurfaceVariant = Color(0xFF5E5A54),
    surfaceContainer = Color(0xFFF3EEE4),
    surfaceContainerHigh = Color(0xFFEDE7DC),
    surfaceContainerHighest = Color(0xFFE7E1D6),
    outline = Color(0xFFD9D2C5),
    error = Color(0xFF9A3B2F),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF3E8F6E),
    onPrimary = Color(0xFFF6F1E8),
    primaryContainer = Color(0xFF214838),
    onPrimaryContainer = Color(0xFFD7F0E4),
    secondary = Color(0xFFE6C36A),
    onSecondary = Color(0xFF2A2108),
    secondaryContainer = Color(0xFF214838),
    onSecondaryContainer = Color(0xFFD7F0E4),
    background = Color(0xFF100F0D),
    onBackground = Color(0xFFF4EFE6),
    surface = Color(0xFF181614),
    onSurface = Color(0xFFF4EFE6),
    surfaceVariant = Color(0xFF2C2824),
    onSurfaceVariant = Color(0xFFDDD4C8),
    surfaceContainer = Color(0xFF1E1B18),
    surfaceContainerHigh = Color(0xFF2A2622),
    surfaceContainerHighest = Color(0xFF352F2A),
    outline = Color(0xFF8A8076),
    outlineVariant = Color(0xFF4A433C),
    error = Color(0xFFFFB4A8),
    onError = Color(0xFF442926),
    errorContainer = Color(0xFF5C2E28),
    onErrorContainer = Color(0xFFFFDAD4),
)

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun M633Theme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = isDark(mode)
    val extra = if (dark) Extra(Color(0xFFD0C6BA), Color(0xFF4A433C), true)
    else Extra(Color(0xFF8A867F), Color(0xFFE7E1D6), false)
    CompositionLocalProvider(LocalExtra provides extra) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
    }
}
