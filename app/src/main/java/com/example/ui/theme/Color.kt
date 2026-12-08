package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val SocialBlue = Color(0xFF1877F2)
val SocialBlueDark = Color(0xFF166FE5)
val SocialBlueTint = Color(0xFFE7F3FF)
val SocialCanvasLight = Color(0xFFF0F2F5)
val SocialSurfaceLight = Color(0xFFFFFFFF)
val SocialInkLight = Color(0xFF050505)
val SocialMutedLight = Color(0xFF65676B)
val SocialDividerLight = Color(0xFFCED0D4)

val SocialBlueNight = Color(0xFF4599FF)
val SocialCanvasDark = Color(0xFF121316)
val SocialSurfaceDark = Color(0xFF1E2025)
val SocialSurfaceVariantDark = Color(0xFF2B2E36)
val SocialInkDark = Color(0xFFE4E6EB)
val SocialMutedDark = Color(0xFFB0B3B8)
val SocialDividerDark = Color(0xFF3A3B3C)

val OnlineGreen = Color(0xFF31A24C)
val ReactionLove = Color(0xFFF33E58)
val ReactionCare = Color(0xFFF7B125)
val ReactionHaha = Color(0xFFF7B125)
val ReactionWow = Color(0xFFF7B125)
val ReactionSad = Color(0xFFF7B125)
val ReactionAngry = Color(0xFFE9710F)

val PostGradientOcean = listOf(Color(0xFF0061FF), Color(0xFF60EFFF))
val PostGradientSunset = listOf(Color(0xFFFF512F), Color(0xFFDD2476))
val PostGradientBerry = listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0))
val PostGradientForest = listOf(Color(0xFF11998E), Color(0xFF38EF7D))
val PostGradientMidnight = listOf(Color(0xFF141E30), Color(0xFF243B55))

fun gradientForKey(key: String?): List<Color> = when (key) {
    "ocean" -> PostGradientOcean
    "sunset" -> PostGradientSunset
    "berry" -> PostGradientBerry
    "forest" -> PostGradientForest
    "midnight" -> PostGradientMidnight
    else -> PostGradientOcean
}
