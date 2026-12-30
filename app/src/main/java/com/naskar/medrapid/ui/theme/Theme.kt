package com.naskar.medrapid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF060913)
val SurfaceGlass = Color(0xFF0F172A)
val SurfaceGlassLight = Color(0xFF162036)
val BorderGlass = Color(0xFF24324D)
val MedicalRed = Color(0xFFEF4444)
val MedicalRedDark = Color(0xFFB91C1C)
val EmeraldLive = Color(0xFF10B981)
val GoldPremium = Color(0xFFF59E0B)
val CyanAccent = Color(0xFF38BDF8)
val TextPrimary = Color(0xFFF8FAFC)
val TextMuted = Color(0xFF94A3B8)

private val DarkMedicalScheme = darkColorScheme(
    primary = MedicalRed,
    onPrimary = Color.White,
    secondary = CyanAccent,
    onSecondary = BgDark,
    tertiary = GoldPremium,
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceGlass,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceGlassLight,
    onSurfaceVariant = TextMuted,
    outline = BorderGlass
)

@Composable
fun NaskarMedRapidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkMedicalScheme,
        content = content
    )
}
