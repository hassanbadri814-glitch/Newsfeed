package nl.newsfeed.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Pure OLED True Black (#000000) — maximum battery savings and razor-sharp contrast.
val OledBg = Color(0xFF000000)
val OledSurface = Color(0xFF090D14)
val OledSurfaceAlt = Color(0xFF131924)
val OledBorder = Color(0xFF232C3D)

// Deep Obsidian Dark
val ObsidianBg = Color(0xFF070C17)
val ObsidianSurface = Color(0xFF10192B)
val ObsidianSurfaceAlt = Color(0xFF19253D)
val ObsidianBorder = Color(0xFF2B3B5A)

// Crisp High-Contrast Light
val LightBg = Color(0xFFEEF2F7)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceAlt = Color(0xFFE2E8F0)
val LightBorder = Color(0xFFCBD5E1)

// Semantic tactical accents (verified high contrast on both dark & light)
val SignalCyan = Color(0xFF38BDF8)
val SignalCyanDeep = Color(0xFF0369A1)
val SignalAmber = Color(0xFFFBBF24)
val SignalAmberDeep = Color(0xFFB45309)
val SignalEmerald = Color(0xFF34D399)
val SignalEmeraldDeep = Color(0xFF047857)
val SignalRose = Color(0xFFFB7185)
val SignalRoseDeep = Color(0xFFBE123C)
val SignalRed = Color(0xFFEF4444)

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.OLED }

private val OledColors = darkColorScheme(
    primary = SignalCyan,
    onPrimary = Color(0xFF000810),
    secondary = SignalAmber,
    onSecondary = Color(0xFF120B00),
    tertiary = SignalEmerald,
    onTertiary = Color(0xFF00140C),
    error = SignalRed,
    onError = Color.White,
    background = OledBg,
    onBackground = Color(0xFFFFFFFF),
    surface = OledSurface,
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = OledSurfaceAlt,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = OledBorder,
)

private val DarkColors = darkColorScheme(
    primary = SignalCyan,
    onPrimary = Color(0xFF04111D),
    secondary = SignalAmber,
    onSecondary = Color(0xFF1A1102),
    tertiary = SignalEmerald,
    onTertiary = Color(0xFF041B12),
    error = SignalRose,
    onError = Color(0xFF1E050A),
    background = ObsidianBg,
    onBackground = Color(0xFFFFFFFF),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = ObsidianSurfaceAlt,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = ObsidianBorder,
)

private val LightColors = lightColorScheme(
    primary = SignalCyanDeep,
    onPrimary = Color.White,
    secondary = SignalAmberDeep,
    onSecondary = Color.White,
    tertiary = SignalEmeraldDeep,
    onTertiary = Color.White,
    error = SignalRoseDeep,
    onError = Color.White,
    background = LightBg,
    onBackground = Color(0xFF020617),
    surface = LightSurface,
    onSurface = Color(0xFF020617),
    surfaceVariant = LightSurfaceAlt,
    onSurfaceVariant = Color(0xFF334155),
    outline = LightBorder,
)

@Composable
fun NewsfeedTheme(
    themeMode: ThemeMode = ThemeMode.OLED,
    content: @Composable () -> Unit,
) {
    val colors = when (themeMode) {
        ThemeMode.OLED -> OledColors
        ThemeMode.DARK -> DarkColors
        ThemeMode.LIGHT -> LightColors
    }
    CompositionLocalProvider(
        LocalThemeMode provides themeMode,
        LocalContentColor provides colors.onSurface,
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = NewsTypography,
            content = content,
        )
    }
}
