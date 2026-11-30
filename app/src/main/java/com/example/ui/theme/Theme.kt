package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ShowroomNavy,
    onPrimary = Color.White,
    primaryContainer = ShowroomNavyContainer,
    onPrimaryContainer = ShowroomNavyDark,
    secondary = ShowroomAmber,
    onSecondary = Color.White,
    secondaryContainer = ShowroomAmberContainer,
    onSecondaryContainer = ShowroomAmberOnContainer,
    tertiary = ElectricTeal,
    onTertiary = Color.White,
    tertiaryContainer = ElectricTealContainer,
    onTertiaryContainer = ElectricTealOnContainer,
    background = AlabasterBg,
    onBackground = CharcoalInk,
    surface = PureCardSurface,
    onSurface = CharcoalInk,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    outline = HairlineOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = SkyPrimaryDark,
    onPrimary = ShowroomNavyDark,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = AmberSecondaryDark,
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = ShowroomAmberContainer,
    tertiary = CyanTertiaryDark,
    onTertiary = Color(0xFF083344),
    tertiaryContainer = Color(0xFF155E75),
    onTertiaryContainer = ElectricTealContainer,
    background = ObsidianBg,
    onBackground = DarkInk,
    surface = ObsidianSurface,
    onSurface = DarkInk,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF23324B),
    error = Color(0xFFF87171),
    onError = Color(0xFF7F1D1D),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = AlertCrimsonContainer
)

val SvanamShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SvanamMotorsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SvanamShapes,
        content = content
    )
}
