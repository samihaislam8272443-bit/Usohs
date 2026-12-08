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

private val DarkColorScheme = darkColorScheme(
    primary = SocialBlueNight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = OnlineGreen,
    onSecondary = Color.White,
    tertiary = ReactionLove,
    onTertiary = Color.White,
    background = SocialCanvasDark,
    onBackground = SocialInkDark,
    surface = SocialSurfaceDark,
    onSurface = SocialInkDark,
    surfaceVariant = SocialSurfaceVariantDark,
    onSurfaceVariant = SocialMutedDark,
    outline = SocialDividerDark,
    outlineVariant = Color(0xFF2D2F34)
)

private val LightColorScheme = lightColorScheme(
    primary = SocialBlue,
    onPrimary = Color.White,
    primaryContainer = SocialBlueTint,
    onPrimaryContainer = SocialBlueDark,
    secondary = OnlineGreen,
    onSecondary = Color.White,
    tertiary = ReactionLove,
    onTertiary = Color.White,
    background = SocialCanvasLight,
    onBackground = SocialInkLight,
    surface = SocialSurfaceLight,
    onSurface = SocialInkLight,
    surfaceVariant = Color(0xFFE4E6EB),
    onSurfaceVariant = SocialMutedLight,
    outline = SocialDividerLight,
    outlineVariant = Color(0xFFE4E6EB)
)

val CircleBookShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CircleBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CircleBookTypography,
        shapes = CircleBookShapes,
        content = content
    )
}
