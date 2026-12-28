package nl.newsfeed.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.newsfeed.app.intel.BriefingSection
import nl.newsfeed.app.intel.RegionActivity
import nl.newsfeed.app.ui.theme.GlassCard
import nl.newsfeed.app.ui.theme.SignalCyan
import nl.newsfeed.app.ui.theme.SignalEmerald
import nl.newsfeed.app.ui.theme.SignalRose

@Composable
fun ActivityRadarBar(
    radar: List<RegionActivity>,
    onRegionClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (radar.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        radar.forEach { item ->
            val accent = when (item.trend) {
                RegionActivity.Trend.RISING -> SignalRose
                RegionActivity.Trend.FALLING -> SignalEmerald
                RegionActivity.Trend.STABLE -> SignalCyan
            }
            val trendGlyph = when (item.trend) {
                RegionActivity.Trend.RISING -> "↑"
                RegionActivity.Trend.FALLING -> "↓"
                RegionActivity.Trend.STABLE -> "→"
            }

            GlassCard(
                modifier = Modifier.weight(1f),
                radius = 16.dp,
                onClick = { onRegionClick(item.regionId) },
            ) {
                Column(
                    Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = item.labelNl,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "$trendGlyph${item.recent6h}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "/6u",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SparklineBars(
                        values = item.sparkline,
                        barColor = accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SparklineBars(
    values: List<Int>,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (values.isEmpty()) return@Canvas
        val maxVal = (values.maxOrNull() ?: 1).coerceAtLeast(1)
        val count = values.size
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())

        values.forEachIndexed { idx, value ->
            val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0.14f, 1f)
            val h = size.height * ratio
            val x = idx * (barWidth + gap)
            val alpha = if (idx == count - 1) 0.95f else 0.45f
            drawRoundRect(
                color = barColor.copy(alpha = alpha),
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = corner,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BriefingSheet(
    sections: List<BriefingSection>,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Snelle briefing", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Samengesteld uit geclusterde, vertaalde koppen. Geen gegenereerde claims.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            if (sections.isEmpty()) {
                Text(
                    "Nog onvoldoende berichten voor een briefing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            sections.forEach { section ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        section.regionLabel.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = SignalCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    section.items.forEach { item ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "${if (item.sourceCount > 1) "✓ ${item.sourceCount} bronnen" else "1 bron"} · ${item.sources.joinToString()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.sourceCount > 1) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
