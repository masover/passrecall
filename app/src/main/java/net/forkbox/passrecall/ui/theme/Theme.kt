package net.forkbox.passrecall.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class PassRecallColors(
    val obsidianBg: Color,
    val slateSurface: Color,
    val slateContainer: Color,
    val slateContainerHigh: Color,
    val emeraldPrimary: Color,
    val cyanAccent: Color,
    val amberDue: Color,
    val coralRegressed: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderOutline: Color,
    val onAccent: Color,
    val contrastToggleContainer: Color,
    val contrastToggleContent: Color,
    val contrastToggleSubtext: Color,
    val contrastToggleBorder: Color,
    val isHighContrast: Boolean,
    val isLightAppearance: Boolean
) {
    val borderWidth: Dp
        get() = if (isHighContrast) 1.5.dp else 1.dp

    fun tintSurface(accent: Color, standardAlpha: Float = 0.12f): Color {
        return if (isHighContrast) slateContainer else accent.copy(alpha = standardAlpha)
    }

    fun accentBorder(accent: Color, standardAlpha: Float = 0.55f): Color {
        return if (isHighContrast) accent else accent.copy(alpha = standardAlpha)
    }
}

private val StandardDarkPalette = PassRecallColors(
    obsidianBg = ObsidianBg,
    slateSurface = SlateSurface,
    slateContainer = SlateContainer,
    slateContainerHigh = SlateContainerHigh,
    emeraldPrimary = EmeraldPrimary,
    cyanAccent = CyanAccent,
    amberDue = AmberDue,
    coralRegressed = CoralRegressed,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    borderOutline = BorderOutline,
    onAccent = Color(0xFF0F141C),
    // Dark-mode-flavored yet always high contrast so e-reader users can clearly spot and enable High-Contrast Mode.
    contrastToggleContainer = Color(0xFF0B1018),
    contrastToggleContent = Color(0xFFFFFFFF),
    contrastToggleSubtext = Color(0xFFE6ECF5),
    contrastToggleBorder = Color(0xFFE6ECF5),
    isHighContrast = false,
    isLightAppearance = false
)

// High-Contrast Light palette designed for e-paper / monochrome and sunlit bright screens:
// crisp pure white surfaces, pure black text/outlines, and deep high-luminance-contrast accents.
private val HighContrastLightPalette = PassRecallColors(
    obsidianBg = Color(0xFFFFFFFF),
    slateSurface = Color(0xFFFFFFFF),
    slateContainer = Color(0xFFEDEDED),
    slateContainerHigh = Color(0xFFD8D8D8),
    emeraldPrimary = Color(0xFF004D2E),
    cyanAccent = Color(0xFF004659),
    amberDue = Color(0xFF6E3B00),
    coralRegressed = Color(0xFF8C001A),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF1E1E1E),
    borderOutline = Color(0xFF000000),
    onAccent = Color(0xFFFFFFFF),
    contrastToggleContainer = Color(0xFFFFFFFF),
    contrastToggleContent = Color(0xFF000000),
    contrastToggleSubtext = Color(0xFF000000),
    contrastToggleBorder = Color(0xFF000000),
    isHighContrast = true,
    isLightAppearance = true
)

// High-Contrast Dark palette designed for inverted e-paper dark mode and OLED visibility:
// pure black surfaces, pure white text, bright borders, and high-luminance accents.
private val HighContrastDarkPalette = PassRecallColors(
    obsidianBg = Color(0xFF000000),
    slateSurface = Color(0xFF000000),
    slateContainer = Color(0xFF141414),
    slateContainerHigh = Color(0xFF292929),
    emeraldPrimary = Color(0xFF6BFFB8),
    cyanAccent = Color(0xFF70F3FF),
    amberDue = Color(0xFFFFD54F),
    coralRegressed = Color(0xFFFF8A9B),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFE6E6E6),
    borderOutline = Color(0xFFD9D9D9),
    onAccent = Color(0xFF000000),
    contrastToggleContainer = Color(0xFF000000),
    contrastToggleContent = Color(0xFFFFFFFF),
    contrastToggleSubtext = Color(0xFFFFFFFF),
    contrastToggleBorder = Color(0xFFFFFFFF),
    isHighContrast = true,
    isLightAppearance = false
)

private val PassRecallDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = CyanAccent,
    onSecondary = Color(0xFF00363A),
    secondaryContainer = CyanContainer,
    onSecondaryContainer = Color(0xFF99F5FB),
    tertiary = AmberDue,
    onTertiary = Color(0xFF422C00),
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberOnContainer,
    error = CoralRegressed,
    onError = Color.White,
    errorContainer = CoralContainer,
    onErrorContainer = Color(0xFFFFB3BC),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateContainer,
    onSurfaceVariant = TextSecondary,
    outline = BorderOutline,
    outlineVariant = SlateContainerHigh
)

private val PassRecallHighContrastLightColorScheme = lightColorScheme(
    primary = HighContrastLightPalette.emeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EFE2),
    onPrimaryContainer = Color(0xFF000000),
    secondary = HighContrastLightPalette.cyanAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6EBF2),
    onSecondaryContainer = Color(0xFF000000),
    tertiary = HighContrastLightPalette.amberDue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF5E6D3),
    onTertiaryContainer = Color(0xFF000000),
    error = HighContrastLightPalette.coralRegressed,
    onError = Color.White,
    errorContainer = Color(0xFFF8D7DD),
    onErrorContainer = Color(0xFF000000),
    background = HighContrastLightPalette.obsidianBg,
    onBackground = HighContrastLightPalette.textPrimary,
    surface = HighContrastLightPalette.slateSurface,
    onSurface = HighContrastLightPalette.textPrimary,
    surfaceVariant = HighContrastLightPalette.slateContainer,
    onSurfaceVariant = HighContrastLightPalette.textSecondary,
    outline = HighContrastLightPalette.borderOutline,
    outlineVariant = Color(0xFF3A3A3A)
)

private val PassRecallHighContrastDarkColorScheme = darkColorScheme(
    primary = HighContrastDarkPalette.emeraldPrimary,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF003B21),
    onPrimaryContainer = Color.White,
    secondary = HighContrastDarkPalette.cyanAccent,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF00363D),
    onSecondaryContainer = Color.White,
    tertiary = HighContrastDarkPalette.amberDue,
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF3D2A00),
    onTertiaryContainer = Color.White,
    error = HighContrastDarkPalette.coralRegressed,
    onError = Color.Black,
    errorContainer = Color(0xFF4D0A16),
    onErrorContainer = Color.White,
    background = HighContrastDarkPalette.obsidianBg,
    onBackground = HighContrastDarkPalette.textPrimary,
    surface = HighContrastDarkPalette.slateSurface,
    onSurface = HighContrastDarkPalette.textPrimary,
    surfaceVariant = HighContrastDarkPalette.slateContainer,
    onSurfaceVariant = HighContrastDarkPalette.textSecondary,
    outline = HighContrastDarkPalette.borderOutline,
    outlineVariant = Color(0xFF8C8C8C)
)

val LocalPassRecallColors = staticCompositionLocalOf { StandardDarkPalette }

object PassRecallTheme {
    val colors: PassRecallColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPassRecallColors.current
}

@Composable
fun MyApplicationTheme(
    highContrast: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val (colorScheme, palette) = when {
        highContrast && darkTheme -> PassRecallHighContrastDarkColorScheme to HighContrastDarkPalette
        highContrast && !darkTheme -> PassRecallHighContrastLightColorScheme to HighContrastLightPalette
        else -> PassRecallDarkColorScheme to StandardDarkPalette
    }

    CompositionLocalProvider(LocalPassRecallColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
