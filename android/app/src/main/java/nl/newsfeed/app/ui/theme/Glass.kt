package nl.newsfeed.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

// Cached static brushes — zero per-recomposition allocations for 120fps scrolling.
private val DarkCardFill = Brush.verticalGradient(
    listOf(Color(0xD9121E36), Color(0xCC0C1526)),
)
private val LightCardFill = Brush.verticalGradient(
    listOf(Color(0xF5FFFFFF), Color(0xE8F8FBFF)),
)
private val MapOverlayFill = Brush.verticalGradient(
    listOf(Color(0xD90A1326), Color(0xCC060C18)),
)

private val DarkCardBorder = Brush.verticalGradient(
    listOf(Color(0x40FFFFFF), Color(0x1038BDF8)),
)
private val LightCardBorder = Brush.verticalGradient(
    listOf(Color(0xFFFFFFFF), Color(0x280F172A)),
)
private val MapOverlayBorder = Brush.verticalGradient(
    listOf(Color(0x47FFFFFF), Color(0x1838BDF8)),
)

private val SelectedPillFillDark = Brush.linearGradient(
    listOf(Color(0xFF38BDF8), Color(0xFF0EA5E9)),
)
private val SelectedPillFillLight = Brush.linearGradient(
    listOf(Color(0xFF0284C7), Color(0xFF0369A1)),
)

/**
 * Lightweight, allocation-free glass backdrop using relative canvas coordinates
 * instead of hardcoded pixel offsets or multi-pass GPU blurs.
 */
@Composable
fun GlassBackdrop(content: @Composable BoxScope.() -> Unit) {
    val dark = isSystemInDarkTheme()
    val base = if (dark) ObsidianBg else LightBg
    val glowTop = if (dark) Color(0x3838BDF8) else Color(0x3D60A5FA)
    val glowBottom = if (dark) Color(0x24F59E0B) else Color(0x2EFCD34D)

    Box(
        Modifier
            .fillMaxSize()
            .background(base)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowTop, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.06f),
                        radius = size.width * 0.95f,
                    ),
                    radius = size.width * 0.95f,
                    center = Offset(size.width * 0.15f, size.height * 0.06f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowBottom, Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.88f),
                        radius = size.width * 0.85f,
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.92f, size.height * 0.88f),
                )
            },
        content = content,
    )
}

/**
 * High-speed translucent frosted card without LazyColumn-killing .shadow() or fake RenderEffect blur.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    darkOverlay: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = isSystemInDarkTheme() || darkOverlay
    val shape = RoundedCornerShape(radius)
    val fill = when {
        darkOverlay -> MapOverlayFill
        dark -> DarkCardFill
        else -> LightCardFill
    }
    val border = when {
        darkOverlay -> MapOverlayBorder
        dark -> DarkCardBorder
        else -> LightCardBorder
    }

    Box(
        modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content,
    )
}

@Composable
fun GlassPillButton(
    label: String,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    darkOverlay: Boolean = false,
    onClick: () -> Unit,
) {
    val dark = isSystemInDarkTheme() || darkOverlay
    val shape = RoundedCornerShape(999.dp)
    val fill = when {
        selected && dark -> SelectedPillFillDark
        selected -> SelectedPillFillLight
        darkOverlay -> MapOverlayFill
        dark -> DarkCardFill
        else -> LightCardFill
    }
    val border = when {
        selected -> Brush.verticalGradient(listOf(Color(0x99FFFFFF), Color(0x33FFFFFF)))
        darkOverlay -> MapOverlayBorder
        dark -> DarkCardBorder
        else -> LightCardBorder
    }
    val textColor = when {
        selected && dark -> Color(0xFF04111D)
        selected -> Color.White
        darkOverlay -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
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
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
    onClick: () -> Unit,
) {
    val dark = isSystemInDarkTheme() || darkOverlay
    val fill = when {
        highlighted -> Brush.verticalGradient(listOf(SignalCyan.copy(alpha = 0.34f), SignalCyan.copy(alpha = 0.18f)))
        darkOverlay -> MapOverlayFill
        dark -> DarkCardFill
        else -> LightCardFill
    }
    val border = when {
        highlighted -> Brush.verticalGradient(listOf(SignalCyan, SignalCyan.copy(alpha = 0.45f)))
        darkOverlay -> MapOverlayBorder
        dark -> DarkCardBorder
        else -> LightCardBorder
    }
    val tint = when {
        highlighted -> SignalCyan
        darkOverlay -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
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
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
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
