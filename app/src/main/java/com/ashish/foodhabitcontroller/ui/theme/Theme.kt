package com.ashish.foodhabitcontroller.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ashish.foodhabitcontroller.R
import com.ashish.foodhabitcontroller.domain.model.ThemeMode

/** One complete set of Linear design tokens (dark graphite or light). */
@Immutable
class LinearPalette(
    val isDark: Boolean,
    val bgCanvas: Color,
    val bgDock: Color,
    val bgPanel: Color,
    val bgPanelTop: Color,
    val bgElevated: Color,
    val bgInput: Color,
    val bgDisabled: Color,
    val meterTrack: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val borderOnAction: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentIndigo: Color,
    val accentIndigoBright: Color,
    val onAccent: Color,
    val actionLight: Color,
    val actionLightInk: Color,
    val statusGreen: Color,
    val statusAmber: Color,
    val statusRed: Color,
    val onStatus: Color
)

// NOTE: palettes must not reference LinearColors (it reads DarkPalette during init).
private val DarkPalette = LinearPalette(
    isDark = true,
    bgCanvas = Color(0xFF08090A),
    bgDock = Color(0xFF0B0C0E),
    bgPanel = Color(0xFF101114),
    bgPanelTop = Color(0xFF15171C),
    bgElevated = Color(0xFF181A20),
    bgInput = Color(0xFF0C0D10),
    bgDisabled = Color(0xFF16181D),
    meterTrack = Color(0xFF1B1D23),
    borderSubtle = Color(0x14FFFFFF), // 8% white
    borderStrong = Color(0x24FFFFFF), // 14% white
    borderOnAction = Color(0x33FFFFFF),
    textPrimary = Color(0xFFF7F8F8),
    textSecondary = Color(0xFF8A8F98),
    textTertiary = Color(0xFF575B64),
    accentIndigo = Color(0xFF5E6AD2),
    accentIndigoBright = Color(0xFF7C86EE),
    onAccent = Color(0xFFF7F8F8),
    actionLight = Color(0xFFF4F5F8),
    actionLightInk = Color(0xFF08090A),
    statusGreen = Color(0xFF4CB782),
    statusAmber = Color(0xFFE29938),
    statusRed = Color(0xFFEB5757),
    onStatus = Color(0xFF08090A)
)

private val LightPalette = LinearPalette(
    isDark = false,
    bgCanvas = Color(0xFFF4F5F8),
    bgDock = Color(0xFFFFFFFF),
    bgPanel = Color(0xFFFFFFFF),
    bgPanelTop = Color(0xFFFBFBFD),
    bgElevated = Color(0xFFEEF0F4),
    bgInput = Color(0xFFF1F2F6),
    bgDisabled = Color(0xFFE8EAEF),
    meterTrack = Color(0xFFE3E6EC),
    borderSubtle = Color(0x14000000), // 8% black
    borderStrong = Color(0x26000000), // 15% black
    borderOnAction = Color(0x33000000),
    textPrimary = Color(0xFF16181D),
    textSecondary = Color(0xFF5B616B),
    textTertiary = Color(0xFF7C818B),
    accentIndigo = Color(0xFF5E6AD2),
    accentIndigoBright = Color(0xFF4A55BF),
    onAccent = Color(0xFFFFFFFF),
    actionLight = Color(0xFF16181D),
    actionLightInk = Color(0xFFF7F8F8),
    statusGreen = Color(0xFF1F8A5B),
    statusAmber = Color(0xFFB36A0A),
    statusRed = Color(0xFFD13B3B),
    onStatus = Color(0xFFFFFFFF)
)

/**
 * Linear design tokens. Every property resolves against the active palette, which is backed by
 * Compose snapshot state, so existing `LinearColors.X` call sites (composable or draw lambdas)
 * recompose automatically when the theme changes.
 */
object LinearColors {
    private var palette by mutableStateOf(DarkPalette)

    internal fun use(newPalette: LinearPalette) {
        if (palette !== newPalette) palette = newPalette
    }

    val BgCanvas: Color get() = palette.bgCanvas
    val BgDock: Color get() = palette.bgDock
    val BgPanel: Color get() = palette.bgPanel
    val BgPanelTop: Color get() = palette.bgPanelTop
    val BgElevated: Color get() = palette.bgElevated
    val BgInput: Color get() = palette.bgInput
    val BgDisabled: Color get() = palette.bgDisabled
    val MeterTrack: Color get() = palette.meterTrack
    val BorderSubtle: Color get() = palette.borderSubtle
    val BorderStrong: Color get() = palette.borderStrong
    val BorderOnAction: Color get() = palette.borderOnAction
    val TextPrimary: Color get() = palette.textPrimary
    val TextSecondary: Color get() = palette.textSecondary
    val TextTertiary: Color get() = palette.textTertiary
    val AccentIndigo: Color get() = palette.accentIndigo
    val AccentIndigoBright: Color get() = palette.accentIndigoBright
    /** Text/icon colour on top of a solid AccentIndigo fill. */
    val OnAccent: Color get() = palette.onAccent
    val ActionLight: Color get() = palette.actionLight
    val ActionLightInk: Color get() = palette.actionLightInk
    val StatusGreen: Color get() = palette.statusGreen
    val StatusAmber: Color get() = palette.statusAmber
    val StatusRed: Color get() = palette.statusRed
    /** Glyph colour on top of a solid Status* fill. */
    val OnStatus: Color get() = palette.onStatus
}

private fun colorSchemeFor(p: LinearPalette) = if (p.isDark) {
    darkColorScheme(
        primary = p.accentIndigo,
        onPrimary = p.onAccent,
        primaryContainer = Color(0xFF1E2240),
        onPrimaryContainer = p.accentIndigoBright,
        secondary = p.textSecondary,
        onSecondary = p.bgCanvas,
        secondaryContainer = p.bgElevated,
        onSecondaryContainer = p.textPrimary,
        tertiary = p.statusAmber,
        onTertiary = p.bgCanvas,
        tertiaryContainer = Color(0xFF2B2010),
        onTertiaryContainer = p.statusAmber,
        error = p.statusRed,
        onError = p.textPrimary,
        errorContainer = Color(0xFF2C1417),
        onErrorContainer = p.statusRed,
        background = p.bgCanvas,
        onBackground = p.textPrimary,
        surface = p.bgPanel,
        onSurface = p.textPrimary,
        surfaceVariant = p.bgElevated,
        onSurfaceVariant = p.textSecondary,
        outline = p.borderStrong,
        outlineVariant = p.borderSubtle
    )
} else {
    lightColorScheme(
        primary = p.accentIndigo,
        onPrimary = p.onAccent,
        primaryContainer = Color(0xFFE4E7FA),
        onPrimaryContainer = p.accentIndigoBright,
        secondary = p.textSecondary,
        onSecondary = p.bgPanel,
        secondaryContainer = p.bgElevated,
        onSecondaryContainer = p.textPrimary,
        tertiary = p.statusAmber,
        onTertiary = p.onStatus,
        tertiaryContainer = Color(0xFFFBEFD9),
        onTertiaryContainer = p.statusAmber,
        error = p.statusRed,
        onError = p.onStatus,
        errorContainer = Color(0xFFFBE3E3),
        onErrorContainer = p.statusRed,
        background = p.bgCanvas,
        onBackground = p.textPrimary,
        surface = p.bgPanel,
        onSurface = p.textPrimary,
        surfaceVariant = p.bgElevated,
        onSurfaceVariant = p.textSecondary,
        outline = p.borderStrong,
        outlineVariant = p.borderSubtle
    )
}

/**
 * Inter (bundled variable font, res/font/inter.ttf, SIL OFL: docs/licenses). One file serves
 * every weight. Same family and type scale as the Spend Probe app.
 */
@OptIn(ExperimentalTextApi::class)
private val Inter = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { w ->
        Font(R.font.inter, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))
    }
)

private fun Typography.withFont(f: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = f), displayMedium = displayMedium.copy(fontFamily = f), displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f), headlineMedium = headlineMedium.copy(fontFamily = f), headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f), titleMedium = titleMedium.copy(fontFamily = f), titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f), bodyMedium = bodyMedium.copy(fontFamily = f), bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f), labelMedium = labelMedium.copy(fontFamily = f), labelSmall = labelSmall.copy(fontFamily = f)
)

/** Tabular figures keep columns of amounts aligned (kept from the previous typography). */
private fun TextStyle.tnum() = copy(fontFeatureSettings = "tnum")

/** Inter everywhere on the Material 3 type scale; numbers and headings semibold, tight tracking. */
val CraveGuardTypography = Typography().withFont(Inter).let { t ->
    val semi = FontWeight.SemiBold
    Typography(
        displayLarge = t.displayLarge.copy(fontWeight = semi, letterSpacing = (-1.5).sp).tnum(),
        displayMedium = t.displayMedium.tnum(),
        displaySmall = t.displaySmall.tnum(),
        headlineLarge = t.headlineLarge.copy(fontWeight = semi, letterSpacing = (-0.6).sp).tnum(),
        headlineMedium = t.headlineMedium.tnum(),
        headlineSmall = t.headlineSmall.copy(fontWeight = semi).tnum(),
        titleLarge = t.titleLarge.copy(fontWeight = semi).tnum(),
        titleMedium = t.titleMedium.copy(fontWeight = semi).tnum(),
        titleSmall = t.titleSmall.copy(fontWeight = semi).tnum(),
        bodyLarge = t.bodyLarge.tnum(),
        bodyMedium = t.bodyMedium.tnum(),
        bodySmall = t.bodySmall.tnum(),
        labelLarge = t.labelLarge.copy(fontWeight = semi).tnum(),
        labelMedium = t.labelMedium.tnum(),
        labelSmall = t.labelSmall.tnum()
    )
}

/** Whether [this] resolves to the dark palette right now (SYSTEM follows the device). */
@Composable
fun ThemeMode.resolveDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun CraveGuardTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = themeMode.resolveDark()
    val palette = if (dark) DarkPalette else LightPalette
    // Publish the palette *before* content composes so the first frame already uses it
    // (a SideEffect would flash the previous palette for one frame on startup).
    remember(palette) { LinearColors.use(palette) }
    MaterialTheme(
        colorScheme = remember(palette) { colorSchemeFor(palette) },
        typography = CraveGuardTypography,
        content = content
    )
}
