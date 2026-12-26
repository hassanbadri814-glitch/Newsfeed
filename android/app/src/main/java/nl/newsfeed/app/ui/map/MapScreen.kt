package nl.newsfeed.app.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import nl.newsfeed.app.map.MapEvent
import nl.newsfeed.app.map.MapRegion
import nl.newsfeed.app.map.MapStyleId
import nl.newsfeed.app.ui.RelativeTime
import nl.newsfeed.app.ui.openArticle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(viewModel: MapViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var translatedEvent by remember { mutableStateOf<MapEvent?>(null) }
    var showOriginal by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        MapLibreView(
            style = state.style,
            region = state.region,
            territoryGeoJson = state.territory?.geojson,
            events = state.visibleEvents,
            showTerritory = state.showTerritory,
            showEvents = state.showEvents,
            selectedEvent = state.selectedEvent,
            rangeRingsKm = state.rangeRingsKm,
            onEventClick = { event ->
                viewModel.selectEvent(event)
                showOriginal = false
                scope.launch { translatedEvent = viewModel.translateEvent(event) }
            },
            onTerritoryClick = viewModel::selectTerritory,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(10.dp),
        ) {
            RadarBar(state)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MapRegion.entries) { region ->
                    nl.newsfeed.app.ui.theme.GlassPillButton(
                        label = region.labelNl,
                        selected = state.region == region,
                        onClick = { viewModel.setRegion(region) },
                    )
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            nl.newsfeed.app.ui.theme.GlassPillButton("Vlakken", state.showTerritory, onClick = viewModel::toggleTerritory)
            nl.newsfeed.app.ui.theme.GlassPillButton("Events", state.showEvents, onClick = viewModel::toggleEvents)
            nl.newsfeed.app.ui.theme.GlassPillButton("Tijd", state.showTimeline, onClick = viewModel::toggleTimeline)
            nl.newsfeed.app.ui.theme.GlassPillButton("Live", state.autoRefresh, onClick = viewModel::toggleAutoRefresh)
            nl.newsfeed.app.ui.theme.GlassPillButton("Nieuw", state.newOnly, onClick = viewModel::toggleNewOnly)
            MapStyleId.entries.forEach { style ->
                nl.newsfeed.app.ui.theme.GlassPillButton(style.labelNl, state.style == style) { viewModel.setStyle(style) }
            }
        }

        nl.newsfeed.app.ui.theme.GlassCard(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
                .fillMaxWidth(0.78f),
            radius = 18.dp,
        ) {
        Column(Modifier.padding(12.dp)) {
            val territory = state.territory
            Text(
                text = buildString {
                    append("Bron: ${territory?.source ?: "DeepStateMap"}")
                    append(" · ")
                    append(territory?.datetimeLabel ?: "laden…")
                    if (territory?.fetchedAtMillis ?: 0L > 0L) {
                        append(" · opgehaald ")
                        append(
                            SimpleDateFormat("d MMM HH:mm", Locale("nl")).format(Date(territory!!.fetchedAtMillis)),
                        )
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "Theatergrenzen zijn landsgrenzen, geen live frontlinie. Frontvlakken: DeepStateMap.",
                style = MaterialTheme.typography.labelSmall,
            )
            if (state.showTimeline && state.snapshots.isNotEmpty()) {
                Slider(
                    value = state.timelineIndex.toFloat(),
                    onValueChange = { viewModel.scrubTimeline(it.toInt()) },
                    valueRange = 0f..(state.snapshots.lastIndex.coerceAtLeast(0)).toFloat(),
                    steps = (state.snapshots.size - 2).coerceAtLeast(0),
                )
            }
            TextButton(onClick = viewModel::refresh) { Text(if (state.refreshing) "Verversen…" else "Verversen") }
        }
        }
    }

    val event = translatedEvent ?: state.selectedEvent
    if (event != null) {
        ModalBottomSheet(
            onDismissRequest = {
                viewModel.selectEvent(null)
                translatedEvent = null
            },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        ) {
            EventSheet(
                event = event,
                showOriginal = showOriginal,
                rangeRingsKm = state.rangeRingsKm,
                onToggleOriginal = { showOriginal = !showOriginal },
                onToggleRing = viewModel::toggleRangeRing,
            )
        }
    } else if (!state.selectedTerritoryName.isNullOrBlank()) {
        ModalBottomSheet(onDismissRequest = { viewModel.selectTerritory(null) }) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(state.selectedTerritoryName ?: "", style = MaterialTheme.typography.headlineSmall)
                Text("Bron: ${state.territory?.source}")
                Text("Laatst bijgewerkt: ${state.territory?.datetimeLabel ?: "onbekend"}")
                Text("Dit vlak komt uit de live GeoJSON van DeepStateMap of uit geografische theatergrenzen.")
            }
        }
    }
}

@Composable
private fun RadarBar(state: MapUiState) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.radar.take(4).forEach { item ->
            Column(Modifier.weight(1f)) {
                Text(item.labelNl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    when (item.trend) {
                        nl.newsfeed.app.intel.RegionActivity.Trend.RISING -> "↑ ${item.recent6h}/6u"
                        nl.newsfeed.app.intel.RegionActivity.Trend.FALLING -> "↓ ${item.recent6h}/6u"
                        nl.newsfeed.app.intel.RegionActivity.Trend.STABLE -> "→ ${item.recent6h}/6u"
                    },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun EventSheet(
    event: MapEvent,
    showOriginal: Boolean,
    rangeRingsKm: List<Int>,
    onToggleOriginal: () -> Unit,
    onToggleRing: (Int) -> Unit,
) {
    val context = LocalContext.current
    val title = if (showOriginal) event.originalTitle else event.title
    val summary = if (showOriginal) event.originalSummary else event.summary
    Column(
        Modifier
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(event.type.labelNl, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text("${event.source} · ${event.placeName} · ${RelativeTime.formatDutch(event.publishedAtMillis)}")
        Text("Coördinaten: ${"%.3f".format(event.lat)}, ${"%.3f".format(event.lon)}")
        Text(if (event.corroborationCount > 1) "✓ ${event.corroborationCount} bronnen" else "1 bron")
        if (summary.isNotBlank()) Text(summary)
        if (event.translated) {
            TextButton(onClick = onToggleOriginal) {
                Text(if (showOriginal) "Toon vertaling" else "Toon origineel")
            }
        }
        Text("Geodesische bereikringen", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(50, 150, 300).forEach { km ->
                nl.newsfeed.app.ui.theme.GlassPillButton("$km km", km in rangeRingsKm) { onToggleRing(km) }
            }
        }
        TextButton(onClick = { openArticle(context, event.link) }) { Text("Lees bij de bron") }
        Spacer(Modifier.height(16.dp))
    }
}
