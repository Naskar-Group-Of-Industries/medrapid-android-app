package com.rapidmed.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val PureWhite = Color(0xFFFFFFFF)
val SoftGreyBg = Color(0xFFF5F5F5)
val FieldGrey = Color(0xFFEEEEEE)
val HairlineGrey = Color(0xFFE2E2E2)
val MidGrey = Color(0xFF8C8C8C)
val DarkGrey = Color(0xFF4A4A4A)
val Charcoal = Color(0xFF1A1A1A)
val PureBlack = Color(0xFF0A0A0A)

private val MonochromeLightScheme = lightColorScheme(
    primary = PureBlack,
    onPrimary = PureWhite,
    secondary = Charcoal,
    onSecondary = PureWhite,
    tertiary = DarkGrey,
    background = SoftGreyBg,
    onBackground = PureBlack,
    surface = PureWhite,
    onSurface = PureBlack,
    surfaceVariant = FieldGrey,
    onSurfaceVariant = DarkGrey,
    outline = HairlineGrey
)

private val RapidMedTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun RapidMedTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonochromeLightScheme,
        typography = RapidMedTypography,
        content = content
    )
}
