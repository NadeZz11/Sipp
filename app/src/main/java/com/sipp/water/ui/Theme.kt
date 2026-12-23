package com.sipp.water.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object SippColors {
    val Background = Color(0xFFF6F7F9)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceAlt = Color(0xFFF0F3F7)
    val Border = Color(0xFFE7ECF1)

    val Ink = Color(0xFF1E293B)
    val InkSoft = Color(0xFF475569)
    val Muted = Color(0xFF8A96A8)

    val Sky = Color(0xFF7BB3E6)
    val SkyDark = Color(0xFF4F8CC9)
    val SkySoft = Color(0xFFEAF3FC)

    val Mint = Color(0xFF7BC4B1)
    val MintDark = Color(0xFF449983)
    val MintSoft = Color(0xFFE8F6F2)

    val Lavender = Color(0xFFAFA2E3)
    val LavenderDark = Color(0xFF7766BA)
    val LavenderSoft = Color(0xFFF1EFFC)

    val Peach = Color(0xFFECA892)
    val PeachDark = Color(0xFFC9785D)
    val PeachSoft = Color(0xFFFDF1ED)
}

private val SippColorScheme = lightColorScheme(
    primary = SippColors.SkyDark,
    onPrimary = Color.White,
    primaryContainer = SippColors.SkySoft,
    onPrimaryContainer = SippColors.Ink,
    secondary = SippColors.MintDark,
    onSecondary = Color.White,
    secondaryContainer = SippColors.MintSoft,
    onSecondaryContainer = SippColors.Ink,
    tertiary = SippColors.LavenderDark,
    background = SippColors.Background,
    onBackground = SippColors.Ink,
    surface = SippColors.Surface,
    onSurface = SippColors.Ink,
    surfaceVariant = SippColors.SurfaceAlt,
    onSurfaceVariant = SippColors.InkSoft,
    outline = SippColors.Border
)

private val SippTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        letterSpacing = (-0.8).sp,
        color = SippColors.Ink
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = (-0.4).sp,
        color = SippColors.Ink
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = SippColors.Ink
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = SippColors.InkSoft
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = SippColors.Muted
    )
)

@Composable
fun SippTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SippColorScheme,
        typography = SippTypography,
        content = content
    )
}
