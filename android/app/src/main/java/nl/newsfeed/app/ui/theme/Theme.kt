package nl.newsfeed.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import nl.newsfeed.app.data.NewsCategory

// Pure OLED True Black (#000000) — razor-sharp contrast & zero pixel power draw.
val OledBg = Color(0xFF000000)
val OledSurface = Color(0xFF0E131D)
val OledSurfaceAlt = Color(0xFF171F2E)
val OledBorder = Color(0xFF28354B)

// Midnight Sapphire Dark
val ObsidianBg = Color(0xFF070D19)
val ObsidianSurface = Color(0xFF101A2E)
val ObsidianSurfaceAlt = Color(0xFF1A2842)
val ObsidianBorder = Color(0xFF2E4266)

// Crisp Alabaster Light
val LightBg = Color(0xFFEEF3F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceAlt = Color(0xFFE2E8F0)
val LightBorder = Color(0xFFCBD5E1)

// Semantic tactical & category accents (verified high contrast)
val SignalCyan = Color(0xFF38BDF8)
val SignalCyanDeep = Color(0xFF0284C7)
val SignalAmber = Color(0xFFFBBF24)
val SignalAmberDeep = Color(0xFFB45309)
val SignalEmerald = Color(0xFF34D399)
val SignalEmeraldDeep = Color(0xFF047857)
val SignalRose = Color(0xFFFB7185)
val SignalRoseDeep = Color(0xFFBE123C)
val SignalRed = Color(0xFFEF4444)
val SignalIndigo = Color(0xFF818CF8)

/** Dynamic brand accent color per news tab for instant visual orientation. */
fun categoryAccent(category: NewsCategory, themeMode: ThemeMode): Color = when (themeMode) {
    ThemeMode.LIGHT -> when (category) {
        NewsCategory.DUTCH -> SignalCyanDeep
        NewsCategory.WAR -> SignalRoseDeep
        NewsCategory.MIDDLE_EAST -> SignalAmberDeep
        NewsCategory.SPORT -> SignalEmeraldDeep
    }
    ThemeMode.OLED, ThemeMode.DARK -> when (category) {
        NewsCategory.DUTCH -> SignalCyan
        NewsCategory.WAR -> SignalRose
        NewsCategory.MIDDLE_EAST -> SignalAmber
        NewsCategory.SPORT -> SignalEmerald
    }
}

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.OLED }

private val OledColors = darkColorScheme(
    primary = SignalCyan,
    onPrimary = Color(0xFF000A14),
    secondary = SignalAmber,
    onSecondary = Color(0xFF160E00),
    tertiary = SignalEmerald,
    onTertiary = Color(0xFF00160D),
    error = SignalRed,
    onError = Color.White,
    background = OledBg,
    onBackground = Color(0xFFFFFFFF),
    surface = OledSurface,
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = OledSurfaceAlt,
    onSurfaceVariant = Color(0xFFC2D0E3),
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
    onSurfaceVariant = Color(0xFFC7D4E7),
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
    onBackground = Color(0xFF0F172A),
    surface = LightSurface,
    onSurface = Color(0xFF0F172A),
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
