package net.forkbox.passrecall.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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

private val PassRecallLightColorScheme = lightColorScheme(
    primary = Color(0xFF008753),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF95F7C5),
    onPrimaryContainer = Color(0xFF002111),
    secondary = Color(0xFF006875),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFA2EFFF),
    onSecondaryContainer = Color(0xFF001F24),
    tertiary = Color(0xFF825500),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDF9E),
    onTertiaryContainer = Color(0xFF291800),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF191C20),
    surface = Color.White,
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFDEE3EB),
    onSurfaceVariant = Color(0xFF42474E),
    outline = Color(0xFF72777F)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // We prioritize the sleek dark cyber-vault aesthetic by default or adhere to dark theme
    val colorScheme = if (darkTheme) PassRecallDarkColorScheme else PassRecallDarkColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
