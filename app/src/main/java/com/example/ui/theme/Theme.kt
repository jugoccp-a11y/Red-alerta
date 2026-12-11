package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = CivicSky,
    onPrimary = NightCanvas,
    primaryContainer = NightSurfaceElevated,
    onPrimaryContainer = TextPrimaryDark,
    secondary = SafeEmerald,
    onSecondary = NightCanvas,
    secondaryContainer = SafeEmeraldContainer,
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = CautionAmber,
    onTertiary = NightCanvas,
    tertiaryContainer = CautionAmberContainer,
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = PanicCrimson,
    onError = Color.White,
    errorContainer = PanicCrimsonDark,
    onErrorContainer = Color(0xFFFFE4E6),
    background = NightCanvas,
    onBackground = TextPrimaryDark,
    surface = NightSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NightSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = NightOutline
)

private val LightColorScheme = lightColorScheme(
    primary = CivicSkyDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = SafeEmeraldDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = CautionAmberDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = PanicCrimsonDeep,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightOutline
)

val RedActivaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun RedActivaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = RedActivaTypography,
        shapes = RedActivaShapes,
        content = content
    )
}
