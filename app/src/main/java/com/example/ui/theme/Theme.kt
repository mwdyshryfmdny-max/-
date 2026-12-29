package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MorakmeenDarkColorScheme = darkColorScheme(
    primary = MetallicGold,
    onPrimary = MidnightNavy,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = BrightGold,
    secondary = SuccessGreen,
    onSecondary = MidnightNavy,
    secondaryContainer = SuccessGreenContainerDark,
    onSecondaryContainer = SuccessGreen,
    tertiary = InfoBlue,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = SoftIvory,
    surface = MidnightNavy,
    onSurface = SoftIvory,
    surfaceVariant = DeepNavy,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = Color(0xFF0B111D),
    surfaceContainerLow = Color(0xFF141E30),
    surfaceContainer = DeepNavy,
    surfaceContainerHigh = ElevatedNavy,
    surfaceContainerHighest = HighestNavy,
    outline = NavyOutline,
    outlineVariant = NavyOutlineVariant,
    error = WarningRed,
    onError = Color.White,
    errorContainer = WarningRedContainerDark,
    onErrorContainer = Color(0xFFFFB4B8),
)

private val MorakmeenLightColorScheme = lightColorScheme(
    primary = DarkGold,
    onPrimary = Color.White,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = Color(0xFF423007),
    secondary = Color(0xFF1E8E61),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD2F2E3),
    onSecondaryContainer = Color(0xFF0B452C),
    tertiary = Color(0xFF286AA8),
    onTertiary = Color.White,
    background = SoftIvory,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightCardAlt,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = LightCard,
    surfaceContainerLow = LightSurface,
    surfaceContainer = SoftIvory,
    surfaceContainerHigh = LightCardAlt,
    surfaceContainerHighest = Color(0xFFE0DACB),
    outline = LightOutline,
    outlineVariant = Color(0xFFDFD9CB),
    error = WarningRed,
    onError = Color.White,
    errorContainer = Color(0xFFFCE1E2),
    onErrorContainer = Color(0xFF6B1519),
)

private val MorakmeenShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun AlMorakmeenTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MorakmeenDarkColorScheme else MorakmeenLightColorScheme
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MorakmeenShapes,
            content = content,
        )
    }
}
