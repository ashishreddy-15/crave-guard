package com.ashish.foodhabitcontroller.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Exact Linear (linear.app) dark-graphite design tokens.
 */
object LinearColors {
    val BgCanvas = Color(0xFF08090A)
    val BgDock = Color(0xFF0B0C0E)
    val BgPanel = Color(0xFF101114)
    val BgPanelTop = Color(0xFF15171C)
    val BgElevated = Color(0xFF181A20)
    val BgInput = Color(0xFF0C0D10)
    val BorderSubtle = Color(0x14FFFFFF) // 8% white
    val BorderStrong = Color(0x24FFFFFF) // 14% white
    val TextPrimary = Color(0xFFF7F8F8)
    val TextSecondary = Color(0xFF8A8F98)
    val TextTertiary = Color(0xFF575B64)
    val AccentIndigo = Color(0xFF5E6AD2)
    val AccentIndigoBright = Color(0xFF7C86EE)
    val ActionLight = Color(0xFFF4F5F8)
    val ActionLightInk = Color(0xFF08090A)
    val StatusGreen = Color(0xFF4CB782)
    val StatusAmber = Color(0xFFE29938)
    val StatusRed = Color(0xFFEB5757)
}

private val LinearDarkColorScheme = darkColorScheme(
    primary = LinearColors.AccentIndigo,
    onPrimary = LinearColors.TextPrimary,
    primaryContainer = Color(0xFF1E2240),
    onPrimaryContainer = LinearColors.AccentIndigoBright,
    secondary = LinearColors.TextSecondary,
    onSecondary = LinearColors.BgCanvas,
    secondaryContainer = LinearColors.BgElevated,
    onSecondaryContainer = LinearColors.TextPrimary,
    tertiary = LinearColors.StatusAmber,
    onTertiary = LinearColors.BgCanvas,
    tertiaryContainer = Color(0xFF2B2010),
    onTertiaryContainer = LinearColors.StatusAmber,
    error = LinearColors.StatusRed,
    onError = LinearColors.TextPrimary,
    errorContainer = Color(0xFF2C1417),
    onErrorContainer = LinearColors.StatusRed,
    background = LinearColors.BgCanvas,
    onBackground = LinearColors.TextPrimary,
    surface = LinearColors.BgPanel,
    onSurface = LinearColors.TextPrimary,
    surfaceVariant = LinearColors.BgElevated,
    onSurfaceVariant = LinearColors.TextSecondary,
    outline = LinearColors.BorderStrong,
    outlineVariant = LinearColors.BorderSubtle
)

val CraveGuardTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 34.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.15).sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum"
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun CraveGuardTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LinearDarkColorScheme,
        typography = CraveGuardTypography,
        content = content
    )
}
