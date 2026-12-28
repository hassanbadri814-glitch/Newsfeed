package nl.newsfeed.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF060B16)
val ObsidianSurface = Color(0xFF0E172A)
val ObsidianSurfaceAlt = Color(0xFF16223A)

val LightBg = Color(0xFFF3F7FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceAlt = Color(0xFFE6EEF7)

val SignalCyan = Color(0xFF38BDF8)
val SignalCyanDeep = Color(0xFF0284C7)
val SignalAmber = Color(0xFFF59E0B)
val SignalEmerald = Color(0xFF34D399)
val SignalRose = Color(0xFFFB7185)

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
    onBackground = Color(0xFFF1F5F9),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = ObsidianSurfaceAlt,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF283754),
)

private val LightColors = lightColorScheme(
    primary = SignalCyanDeep,
    onPrimary = Color.White,
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    error = Color(0xFFE11D48),
    onError = Color.White,
    background = LightBg,
    onBackground = Color(0xFF0F172A),
    surface = LightSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = LightSurfaceAlt,
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
)

@Composable
fun NewsfeedTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = NewsTypography,
        content = content,
    )
}
