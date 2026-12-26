package nl.newsfeed.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nl.newsfeed.app.intel.BriefingSection
import nl.newsfeed.app.intel.RegionActivity

@Composable
fun ActivityRadarBar(radar: List<RegionActivity>, modifier: Modifier = Modifier) {
    nl.newsfeed.app.ui.theme.GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        radius = 18.dp,
    ) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        radar.forEach { item ->
            Column(Modifier.weight(1f)) {
                Text(item.labelNl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                val trend = when (item.trend) {
                    RegionActivity.Trend.RISING -> "↑"
                    RegionActivity.Trend.FALLING -> "↓"
                    RegionActivity.Trend.STABLE -> "→"
                }
                Text("$trend ${item.recent6h} in 6u · ${item.baseline24h}/24u", style = MaterialTheme.typography.labelSmall)
                Text(item.sparkline.joinToString(" "), style = MaterialTheme.typography.labelSmall)
            }
        }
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
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Snelle briefing", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Samengesteld uit geclusterde, vertaalde koppen. Geen gegenereerde claims.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (sections.isEmpty()) {
                Text("Nog onvoldoende berichten voor een briefing.")
            }
            sections.forEach { section ->
                Text(section.regionLabel, style = MaterialTheme.typography.titleMedium)
                section.items.forEach { item ->
                    Text("• ${item.title}")
                    Text(
                        "${if (item.sourceCount > 1) "✓ ${item.sourceCount} bronnen" else "1 bron"} · ${item.sources.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
