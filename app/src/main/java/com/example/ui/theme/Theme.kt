package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppThemeMode(val label: String) {
    DARK("Studio Dark"),
    OLED("OLED Black"),
    LIGHT("Light"),
    SYSTEM("System")
}

private val StudioDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = OnElectricViolet,
    primaryContainer = ElectricVioletContainer,
    onPrimaryContainer = TextPrimaryDark,
    secondary = AcousticCyan,
    onSecondary = OnAcousticCyan,
    secondaryContainer = AcousticCyanContainer,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = VinylAmber,
    onTertiary = OnVinylAmber,
    tertiaryContainer = VinylAmberContainer,
    onTertiaryContainer = TextPrimaryDark,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2B3042),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1F2331),
    error = SignalRose
)

private val OledBlackColorScheme = StudioDarkColorScheme.copy(
    background = OledBg,
    surface = OledSurface,
    surfaceVariant = OledSurfaceHigh,
    surfaceContainerLowest = OledBg,
    surfaceContainerLow = OledSurface,
    surfaceContainer = OledSurfaceHigh,
    surfaceContainerHigh = OledSurfaceHighest,
    surfaceContainerHighest = Color(0xFF242838)
)

private val LightStudioColorScheme = lightColorScheme(
    primary = ElectricVioletLight,
    onPrimary = Color.White,
    primaryContainer = ElectricVioletLightContainer,
    onPrimaryContainer = Color(0xFF220B5E),
    secondary = AcousticCyanLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFF4FF),
    onSecondaryContainer = Color(0xFF03324D),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD8DCEB),
    outline = Color(0xFFC6CCE0),
    outlineVariant = Color(0xFFE3E7F2),
    error = Color(0xFFE11D48)
)

@Composable
fun LevyraTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.DARK, AppThemeMode.OLED -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dyn = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (themeMode == AppThemeMode.OLED) {
                dyn.copy(
                    background = OledBg,
                    surface = OledSurface,
                    surfaceContainerLowest = OledBg,
                    surfaceContainerLow = OledSurface
                )
            } else dyn
        }
        themeMode == AppThemeMode.OLED -> OledBlackColorScheme
        useDark -> StudioDarkColorScheme
        else -> LightStudioColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    MaterialTheme(
        colorScheme = baseScheme,
        typography = Typography,
        content = content
    )
}
