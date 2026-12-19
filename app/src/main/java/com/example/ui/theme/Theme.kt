package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.AppThemeMode

private val ShahriarDarkColorScheme = darkColorScheme(
    primary = PersianTealDarkPrimary,
    onPrimary = PersianOnDarkPrimary,
    primaryContainer = PersianTealDarkContainer,
    onPrimaryContainer = PersianOnTealDarkContainer,
    secondary = TazhibGoldDarkSecondary,
    onSecondary = TazhibOnDarkSecondary,
    secondaryContainer = TazhibGoldDarkContainer,
    onSecondaryContainer = TazhibOnGoldDarkContainer,
    tertiary = PomegranateDarkTertiary,
    onTertiary = PomegranateOnDarkTertiary,
    tertiaryContainer = PomegranateDarkContainer,
    onTertiaryContainer = PomegranateOnDarkContainer,
    background = MidnightTealBackground,
    onBackground = MidnightOnSurface,
    surface = MidnightTealSurface,
    onSurface = MidnightOnSurface,
    surfaceVariant = MidnightTealSurfaceVariant,
    onSurfaceVariant = MidnightOnSurfaceVariant,
    outline = MidnightOutline
)

private val ShahriarLightColorScheme = lightColorScheme(
    primary = PersianTealPrimary,
    onPrimary = PersianOnPrimary,
    primaryContainer = PersianTealContainer,
    onPrimaryContainer = PersianOnTealContainer,
    secondary = TazhibGoldSecondary,
    onSecondary = TazhibOnSecondary,
    secondaryContainer = TazhibGoldContainer,
    onSecondaryContainer = TazhibOnGoldContainer,
    tertiary = PomegranateTertiary,
    onTertiary = PomegranateOnTertiary,
    tertiaryContainer = PomegranateContainer,
    onTertiaryContainer = PomegranateOnContainer,
    background = ParchmentBackground,
    onBackground = ParchmentOnSurface,
    surface = ParchmentSurface,
    onSurface = ParchmentOnSurface,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = ParchmentOnSurfaceVariant,
    outline = ParchmentOutline
)

val ShahriarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun OstadShahriarTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) ShahriarDarkColorScheme else ShahriarLightColorScheme

    // Full RTL layout direction for Persian UI
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ShahriarShapes,
            content = content
        )
    }
}
