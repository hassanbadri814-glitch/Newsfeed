package nl.newsfeed.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nl.newsfeed.app.data.FeedCatalog
import nl.newsfeed.app.data.SourceHealth
import nl.newsfeed.app.translate.ModelStatus
import nl.newsfeed.app.translate.TranslatorState
import nl.newsfeed.app.ui.theme.SignalAmber
import nl.newsfeed.app.ui.theme.SignalCyan
import nl.newsfeed.app.ui.theme.SignalEmerald
import nl.newsfeed.app.ui.theme.SignalRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesStatusSheet(
    health: List<SourceHealth>,
    translatorState: TranslatorState,
    cacheCount: Int,
    onRetryModel: () -> Unit,
    onDismiss: () -> Unit,
) {
    val healthByName = health.associateBy { it.sourceName }
    val okCount = health.count { it.healthy }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Bronnen & vertaling", style = MaterialTheme.typography.headlineSmall)

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Vertaalengine (on-device ML Kit)", style = MaterialTheme.typography.titleMedium)
                Text(
                    translatorState.message.ifBlank { "Nog geen status" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (translatorState.status == ModelStatus.DOWNLOADING) {
                    LinearProgressIndicator(
                        progress = { translatorState.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = SignalCyan,
                    )
                }
                Text(
                    "Vertaalcache: $cacheCount items · Modellen: ${
                        translatorState.downloadedLanguages.ifEmpty { listOf("geen") }.joinToString()
                    }",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (translatorState.status == ModelStatus.ERROR) {
                    TextButton(onClick = onRetryModel) { Text("Opnieuw proberen") }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Bronstatus", style = MaterialTheme.typography.titleMedium)
                Text(
                    "$okCount/${FeedCatalog.sources.size} actief",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = SignalEmerald,
                )
            }

            FeedCatalog.sources.forEach { source ->
                val item = healthByName[source.name]
                val dotColor = when {
                    item == null -> SignalAmber
                    item.healthy -> SignalEmerald
                    else -> SignalRose
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                    Column(Modifier.weight(1f)) {
                        Text(source.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${source.category.labelNl} · ${item?.lastItemCount ?: 0} items · ${item?.lastDurationMs ?: 0} ms",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!item?.lastError.isNullOrBlank()) {
                            Text(
                                item?.lastError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalRose,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
