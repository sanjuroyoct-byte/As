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
    primary = ClinicalTeal,
    onPrimary = Color.White,
    primaryContainer = ClinicalTealContainer,
    onPrimaryContainer = OnClinicalTealContainer,
    secondary = CobaltBlue,
    onSecondary = Color.White,
    secondaryContainer = CobaltContainer,
    onSecondaryContainer = OnCobaltContainer,
    tertiary = ReviewViolet,
    onTertiary = Color.White,
    tertiaryContainer = ReviewVioletContainer,
    onTertiaryContainer = OnReviewVioletContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkClinicalTeal,
    onPrimary = Color(0xFF002428),
    primaryContainer = DarkClinicalTealContainer,
    onPrimaryContainer = ClinicalTealContainer,
    secondary = DarkCobaltBlue,
    onSecondary = Color(0xFF04223B),
    secondaryContainer = DarkCobaltContainer,
    onSecondaryContainer = CobaltContainer,
    tertiary = DarkReviewViolet,
    onTertiary = Color(0xFF210754),
    tertiaryContainer = DarkReviewVioletContainer,
    onTertiaryContainer = ReviewVioletContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkCrimson,
    onError = Color(0xFF3E0505),
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = CrimsonContainer
)

val MedPrepShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MedPrepTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MedPrepTypography,
        shapes = MedPrepShapes,
        content = content
    )
}
