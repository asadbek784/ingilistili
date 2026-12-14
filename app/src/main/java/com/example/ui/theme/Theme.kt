package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val UzEngLightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = BrandPrimaryLight,
    onPrimaryContainer = BrandPrimaryDark,
    secondary = AccentTeal,
    onSecondary = Color.White,
    secondaryContainer = AccentTealLight,
    onSecondaryContainer = AccentTealDark,
    tertiary = AccentCoral,
    onTertiary = Color.White,
    tertiaryContainer = AccentCoralLight,
    onTertiaryContainer = AccentCoralDark,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = AppSurface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = SemanticError,
    onError = Color.White,
    errorContainer = SemanticErrorLight,
    onErrorContainer = Color(0xFF8C1D36)
)

val UzEngShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun UzEngAiTheme(
    textScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = UzEngLightColorScheme,
        typography = buildAppTypography(textScale),
        shapes = UzEngShapes,
        content = content
    )
}
