package nl.newsfeed.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Ink = Color(0xFF1A1714)
private val Paper = Color(0xFFF6F1E8)
private val Rule = Color(0xFF8C2F2F)
private val Gold = Color(0xFFB0893E)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1F2A37),
    onPrimary = Color.White,
    secondary = Rule,
    onSecondary = Color.White,
    tertiary = Gold,
    background = Paper,
    onBackground = Ink,
    surface = Color(0xFFFFFBF5),
    onSurface = Ink,
    surfaceVariant = Color(0xFFE9E0D2),
    onSurfaceVariant = Color(0xFF5B534A),
    outline = Color(0xFFD3C7B6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE8D7B8),
    onPrimary = Color(0xFF1A1714),
    secondary = Color(0xFFE08A7A),
    onSecondary = Color(0xFF1A1714),
    tertiary = Color(0xFFE0C07A),
    background = Color(0xFF12100E),
    onBackground = Color(0xFFF3EBDD),
    surface = Color(0xFF1B1815),
    onSurface = Color(0xFFF3EBDD),
    surfaceVariant = Color(0xFF2A2520),
    onSurfaceVariant = Color(0xFFCDBFAE),
    outline = Color(0xFF4A433B),
)

@Composable
fun NewsfeedTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colors.copy(
            background = Color.Transparent,
            surface = colors.surface.copy(alpha = 0.72f),
        ),
        typography = NewsTypography,
        content = content,
    )
}
