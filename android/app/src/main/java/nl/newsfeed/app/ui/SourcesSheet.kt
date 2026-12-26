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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nl.newsfeed.app.data.FeedCatalog
import nl.newsfeed.app.data.SourceHealth
import nl.newsfeed.app.translate.ModelStatus
import nl.newsfeed.app.translate.TranslatorState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesStatusSheet(
    health: List<SourceHealth>,
    translatorState: TranslatorState,
    cacheCount: Int,
    onRetryModel: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Bronnen & vertaling", style = MaterialTheme.typography.headlineSmall)
            Text("Vertaalstatus", style = MaterialTheme.typography.titleMedium)
            Text(translatorState.message.ifBlank { "Nog geen status" })
            if (translatorState.status == ModelStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { translatorState.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text("Opgeslagen vertalingen: $cacheCount")
            if (translatorState.downloadedLanguages.isNotEmpty()) {
                Text("Gedownloade modellen: ${translatorState.downloadedLanguages.joinToString()}")
            }
            if (translatorState.pendingCount > 0 || translatorState.translatedCount > 0) {
                Text("Vertalingen in deze ronde: ${translatorState.translatedCount} klaar, ${translatorState.pendingCount} open")
            }
            if (translatorState.status == ModelStatus.ERROR) {
                TextButton(onClick = onRetryModel) { Text("Opnieuw downloaden") }
            }
            Spacer(Modifier.height(8.dp))
            Text("Bronstatus", style = MaterialTheme.typography.titleMedium)
            val healthByName = health.associateBy { it.sourceName }
            FeedCatalog.sources.forEach { source ->
                val item = healthByName[source.name]
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(source.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            when {
                                item == null -> "Nog niet geladen"
                                item.healthy -> "Gezond"
                                else -> "Probleem"
                            },
                            color = if (item?.healthy == true) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                        )
                    }
                    Text(
                        "${source.category.labelNl} · ${item?.lastItemCount ?: 0} items · ${item?.lastDurationMs ?: 0} ms",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!item?.lastError.isNullOrBlank()) {
                        Text(
                            item?.lastError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
