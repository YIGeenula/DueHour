package com.duehour.app.ui.theme

import androidx.compose.ui.graphics.Color

// Primary Electric Green Identity (from reference)
val ElectricGreen = Color(0xFF29E366)
val ElectricGreenDark = Color(0xFF06180C)
val ElectricGreenContainerDark = Color(0xFF102819)

val EmeraldLight = Color(0xFF16A34A)
val EmeraldLightContainer = Color(0xFFE6F9ED)

// Dark Mode Surfaces & Text
val DarkBg = Color(0xFF0B0E11)
val DarkSurface = Color(0xFF161A1E)
val DarkSurfaceVariant = Color(0xFF1E242B)
val DarkOutline = Color(0xFF252B32)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFF8B939C)

// Light Mode Surfaces & Text (matching green identity)
val LightBg = Color(0xFFF5F7F6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEBEEEC)
val LightOutline = Color(0xFFDDE2DF)
val LightTextPrimary = Color(0xFF0B0E11)
val LightTextSecondary = Color(0xFF5C646D)

// Semantic Accents
val AmberAccent = Color(0xFFF5C451)
val AmberContainerDark = Color(0xFF2B2310)
val AmberContainerLight = Color(0xFFFEF3C7)

val DangerRed = Color(0xFFEF4444)
val DangerContainerDark = Color(0xFF3B1214)
val DangerContainerLight = Color(0xFFFEE2E2)

// Legacy aliases mapped to semantic tokens for any remaining references
val ForestEmerald = EmeraldLight
val ForestEmeraldSoft = EmeraldLightContainer
val Terracotta = AmberAccent
val TerracottaSoft = AmberContainerLight
val AmberOchre = AmberAccent
val AmberOchreSoft = AmberContainerLight
val CobaltLink = ElectricGreen
val CobaltSoft = ElectricGreenContainerDark
val CrimsonDanger = DangerRed
val CrimsonSoft = DangerContainerLight
val AlabasterBackground = LightBg
val CrispWhiteSurface = LightSurface
val SubtleWarmSurface = LightSurfaceVariant
val HairlineBorder = LightOutline
val DeepCharcoal = LightTextPrimary
val SlateInk = LightTextSecondary
val MutedInk = LightTextSecondary

fun parseHexColor(hex: String, fallback: Color = ElectricGreen): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
