package nl.newsfeed.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Static zero-allocation surface brushes — 100% matched to ThemeMode for guaranteed text legibility.
private val OledCardFill = Brush.verticalGradient(listOf(Color(0xFF0C111B), Color(0xFF070A10)))
private val DarkCardFill = Brush.verticalGradient(listOf(Color(0xFF131D31), Color(0xFF0D1524)))
private val LightCardFill = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFC)))
private val MapOverlayFill = Brush.verticalGradient(listOf(Color(0xEC060A12), Color(0xE004070D)))

private val OledCardBorder = Brush.verticalGradient(listOf(Color(0xFF2D394F), Color(0xFF151C28)))
private val DarkCardBorder = Brush.verticalGradient(listOf(Color(0x45FFFFFF), Color(0x1838BDF8)))
private val LightCardBorder = Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFFE2E8F0)))
private val MapOverlayBorder = Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color(0x2238BDF8)))

private val SelectedPillFillDark = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0EA5E9)))
private val SelectedPillFillLight = Brush.linearGradient(listOf(Color(0xFF0369A1), Color(0xFF0284C7)))

@Composable
fun GlassBackdrop(content: @Composable BoxScope.() -> Unit) {
    val mode = LocalThemeMode.current
    val base = MaterialTheme.colorScheme.background
    val contentColor = MaterialTheme.colorScheme.onBackground

    val modifier = if (mode == ThemeMode.OLED) {
        // True OLED Black (#000000) keeps pixels completely off for max battery savings & crisp contrast.
        Modifier.fillMaxSize().background(OledBg)
    } else {
        val glowTop = if (mode == ThemeMode.DARK) Color(0x2C38BDF8) else Color(0x2438BDF8)
        val glowBottom = if (mode == ThemeMode.DARK) Color(0x1FF59E0B) else Color(0x1FFBBF24)
        Modifier
            .fillMaxSize()
            .background(base)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowTop, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.06f),
                        radius = size.width * 0.9f,
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.15f, size.height * 0.06f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowBottom, Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.88f),
                        radius = size.width * 0.8f,
                    ),
                    radius = size.width * 0.8f,
                    center = Offset(size.width * 0.92f, size.height * 0.88f),
                )
            }
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(modifier, content = content)
    }
}

/**
 * Guarantees LocalContentColor matches the actual card surface (fixes black titles on dark cards forever).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    darkOverlay: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val mode = LocalThemeMode.current
    val shape = RoundedCornerShape(radius)
    val fill = when {
        darkOverlay -> MapOverlayFill
        mode == ThemeMode.OLED -> OledCardFill
        mode == ThemeMode.DARK -> DarkCardFill
        else -> LightCardFill
    }
    val border = when {
        darkOverlay -> MapOverlayBorder
        mode == ThemeMode.OLED -> OledCardBorder
        mode == ThemeMode.DARK -> DarkCardBorder
        else -> LightCardBorder
    }
    val fg = when {
        darkOverlay -> Color.White
        mode == ThemeMode.LIGHT -> Color(0xFF020617)
        else -> Color.White
    }

    CompositionLocalProvider(LocalContentColor provides fg) {
        Box(
            modifier
                .clip(shape)
                .background(fill)
                .border(1.dp, border, shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            content = content,
        )
    }
}

@Composable
fun GlassPillButton(
    label: String,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    darkOverlay: Boolean = false,
    onClick: () -> Unit,
) {
    val mode = LocalThemeMode.current
    val isDark = darkOverlay || mode != ThemeMode.LIGHT
    val shape = RoundedCornerShape(999.dp)
    val fill = when {
        selected && isDark -> SelectedPillFillDark
        selected -> SelectedPillFillLight
        darkOverlay -> MapOverlayFill
        mode == ThemeMode.OLED -> OledCardFill
        mode == ThemeMode.DARK -> DarkCardFill
        else -> LightCardFill
    }
    val border = when {
        selected -> Brush.verticalGradient(listOf(Color(0xAAFFFFFF), Color(0x44FFFFFF)))
        darkOverlay -> MapOverlayBorder
        mode == ThemeMode.OLED -> OledCardBorder
        mode == ThemeMode.DARK -> DarkCardBorder
        else -> LightCardBorder
    }
    val textColor = when {
        selected && isDark -> Color(0xFF000810)
        selected -> Color.White
        darkOverlay -> Color.White
        mode == ThemeMode.LIGHT -> Color(0xFF0F172A)
        else -> Color.White
    }

    Box(
        modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    darkOverlay: Boolean = false,
    highlighted: Boolean = false,
    highlightColor: Color = SignalCyan,
    onClick: () -> Unit,
) {
    val mode = LocalThemeMode.current
    val fill = when {
        highlighted -> Brush.verticalGradient(listOf(highlightColor.copy(alpha = 0.34f), highlightColor.copy(alpha = 0.18f)))
        darkOverlay -> MapOverlayFill
        mode == ThemeMode.OLED -> OledCardFill
        mode == ThemeMode.DARK -> DarkCardFill
        else -> LightCardFill
    }
    val border = when {
        highlighted -> Brush.verticalGradient(listOf(highlightColor, highlightColor.copy(alpha = 0.5f)))
        darkOverlay -> MapOverlayBorder
        mode == ThemeMode.OLED -> OledCardBorder
        mode == ThemeMode.DARK -> DarkCardBorder
        else -> LightCardBorder
    }
    val tint = when {
        highlighted -> highlightColor
        darkOverlay -> Color.White
        mode == ThemeMode.LIGHT -> Color(0xFF0F172A)
        else -> Color.White
    }

    Box(
        modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
fun GlassTopBar(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null,
    actions: @Composable RowScope.() -> Unit,
) {
    val mode = LocalThemeMode.current
    val titleColor = if (mode == ThemeMode.LIGHT) Color(0xFF020617) else Color.White
    val subtitleColor = if (mode == ThemeMode.LIGHT) Color(0xFF475569) else Color(0xFFCBD5E1)

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        radius = 22.dp,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (leadingDotColor != null) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(leadingDotColor),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}

@Composable
fun GlassBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        radius = 28.dp,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
