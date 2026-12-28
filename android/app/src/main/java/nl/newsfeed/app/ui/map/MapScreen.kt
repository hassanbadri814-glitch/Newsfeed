package nl.newsfeed.app.ui.map

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newsfeed.app.map.EventType
import nl.newsfeed.app.map.MapEvent
import nl.newsfeed.app.map.MapRegion
import nl.newsfeed.app.map.MapRepository
import nl.newsfeed.app.map.MapStyleId
import nl.newsfeed.app.ui.AppIcons
import nl.newsfeed.app.ui.RelativeTime
import nl.newsfeed.app.ui.openArticle
import nl.newsfeed.app.ui.theme.GlassCard
import nl.newsfeed.app.ui.theme.GlassIconButton
import nl.newsfeed.app.ui.theme.GlassPillButton
import nl.newsfeed.app.ui.theme.SignalAmber
import nl.newsfeed.app.ui.theme.SignalCyan
import nl.newsfeed.app.ui.theme.SignalEmerald
import nl.newsfeed.app.ui.theme.SignalRose
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val mapTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM HH:mm", Locale("nl"))

private fun formatTimestamp(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(mapTimeFormatter)

private fun parseEventColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    SignalCyan
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: MapViewModel,
    isVisible: Boolean,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showOriginal by remember { mutableStateOf(false) }

    DisposableEffect(isVisible) {
        viewModel.setMapVisible(isVisible)
        onDispose {
            if (isVisible) viewModel.setMapVisible(false)
        }
    }

    val territoryKey = remember(state.territory?.snapshotId, state.territory?.changedIds?.size) {
        "${state.territory?.snapshotId ?: "none"}-${state.territory?.changedIds?.size ?: 0}"
    }

    Box(Modifier.fillMaxSize()) {
        MapLibreView(
            isVisible = isVisible,
            style = state.style,
            region = state.region,
            cameraResetToken = state.cameraResetToken,
            tilt3d = state.tilt3d,
            territoryKey = territoryKey,
            territoryGeoJson = state.territory?.geojson ?: MapRepository.EMPTY_COLLECTION,
            eventsGeoJson = state.eventsGeoJson,
            eventsRenderKey = state.eventsRenderKey,
            ringsGeoJson = state.ringsGeoJson,
            ringsRenderKey = state.ringsRenderKey,
            events = state.visibleEvents,
            showTerritory = state.showTerritory,
            showEvents = state.showEvents,
            showHeatmap = state.showHeatmap,
            clusterEnabled = state.clusterEnabled,
            onEventClick = { event ->
                showOriginal = false
                viewModel.selectEvent(event)
            },
            onTerritoryClick = viewModel::selectTerritory,
            modifier = Modifier.fillMaxSize(),
        )

        // Top tactical HUD strip
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Summary + quick telemetry bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlassCard(radius = 999.dp, darkOverlay = true) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (state.autoRefresh) SignalEmerald else SignalAmber),
                        )
                        Text(
                            text = "${state.visibleEvents.size} meldingen",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = Color.White,
                        )
                        val changedCount = state.territory?.changedIds?.size ?: 0
                        if (changedCount > 0) {
                            Text(
                                text = "· $changedCount gewijzigd",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = SignalAmber,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillButton(
                        label = "Nieuw",
                        selected = state.newOnly,
                        onClick = viewModel::toggleNewOnly,
                        darkOverlay = true,
                    )
                    GlassIconButton(
                        icon = AppIcons.Layers,
                        contentDescription = "Kaartlagen en stijl",
                        darkOverlay = true,
                        onClick = viewModel::toggleLayersSheet,
                    )
                }
            }

            // Region selector carousel
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(MapRegion.entries, key = { it.name }) { region ->
                    GlassPillButton(
                        label = region.labelNl,
                        selected = state.region == region,
                        onClick = { viewModel.setRegion(region) },
                        darkOverlay = true,
                    )
                }
            }

            // Event-type filter pills with color indicators
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item(key = "all") {
                    MapFilterChip(
                        label = "Alle",
                        dotColor = SignalCyan,
                        selected = state.selectedEventTypes.isEmpty(),
                        onClick = { viewModel.toggleEventType(null) },
                    )
                }
                items(EventType.entries.filter { it != EventType.NEWS }, key = { it.name }) { type ->
                    MapFilterChip(
                        label = type.labelNl,
                        dotColor = parseEventColor(type.hexColor),
                        selected = type in state.selectedEventTypes,
                        onClick = { viewModel.toggleEventType(type) },
                    )
                }
            }
        }

        // Right-side compact tactical control rail
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            GlassIconButton(
                icon = AppIcons.Compass,
                contentDescription = "Centreer regio",
                darkOverlay = true,
                onClick = viewModel::resetCamera,
            )
            GlassIconButton(
                icon = AppIcons.Cube3d,
                contentDescription = "3D-hoek",
                darkOverlay = true,
                highlighted = state.tilt3d,
                onClick = viewModel::toggleTilt3d,
            )
            GlassIconButton(
                icon = AppIcons.Flame,
                contentDescription = "Heatmap",
                darkOverlay = true,
                highlighted = state.showHeatmap,
                onClick = viewModel::toggleHeatmap,
            )
            GlassIconButton(
                icon = AppIcons.Timeline,
                contentDescription = "Tijdslijn",
                darkOverlay = true,
                highlighted = state.showTimeline,
                onClick = viewModel::toggleTimeline,
            )
        }

        // Bottom tactical status + collapsible timeline playback card
        GlassCard(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            radius = 20.dp,
            darkOverlay = true,
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        val terr = state.territory
                        val dateText = terr?.datetimeLabel ?: "Laden…"
                        val statusTag = if (terr?.fromCache == true) "CACHE" else "LIVE"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (terr?.fromCache == true) SignalAmber.copy(alpha = 0.22f) else SignalEmerald.copy(alpha = 0.22f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    statusTag,
                                    color = if (terr?.fromCache == true) SignalAmber else SignalEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                )
                            }
                            Text(
                                "${terr?.source ?: "DeepStateMap"} · $dateText",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if ((terr?.fetchedAtMillis ?: 0L) > 0L) {
                            Text(
                                "Opgehaald ${formatTimestamp(terr!!.fetchedAtMillis)} · Frontvlakken: DeepStateMap",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (state.refreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = SignalCyan,
                        )
                    } else {
                        GlassIconButton(
                            icon = AppIcons.Refresh,
                            contentDescription = "Ververs kaartdata",
                            darkOverlay = true,
                            onClick = viewModel::refresh,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = state.showTimeline && state.snapshots.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(Modifier.padding(top = 8.dp)) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(SignalCyan.copy(alpha = 0.2f))
                                    .border(1.dp, SignalCyan.copy(alpha = 0.6f), CircleShape)
                                    .clickable { viewModel.toggleTimelinePlayback() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (state.isPlayingTimeline) AppIcons.Pause else AppIcons.Play,
                                    contentDescription = if (state.isPlayingTimeline) "Pauzeer tijdslijn" else "Speel tijdslijn af",
                                    tint = SignalCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                val currentSnap = state.snapshots.getOrNull(state.timelineIndex)
                                Text(
                                    "Snapshot ${state.timelineIndex + 1}/${state.snapshots.size} · ${currentSnap?.datetimeLabel ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                                Slider(
                                    value = state.timelineIndex.toFloat(),
                                    onValueChange = { viewModel.scrubTimeline(it.toInt()) },
                                    valueRange = 0f..(state.snapshots.lastIndex.coerceAtLeast(0)).toFloat(),
                                    steps = (state.snapshots.size - 2).coerceAtLeast(0),
                                    colors = SliderDefaults.colors(
                                        thumbColor = SignalCyan,
                                        activeTrackColor = SignalCyan,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Layers & Style Sheet
    if (state.layersOpen) {
        ModalBottomSheet(
            onDismissRequest = viewModel::toggleLayersSheet,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            MapLayersSheet(
                state = state,
                onStyle = viewModel::setStyle,
                onToggleTerritory = viewModel::toggleTerritory,
                onToggleEvents = viewModel::toggleEvents,
                onToggleHeatmap = viewModel::toggleHeatmap,
                onToggleClustering = viewModel::toggleClustering,
                onToggleAutoRefresh = viewModel::toggleAutoRefresh,
                onToggleTilt3d = viewModel::toggleTilt3d,
            )
        }
    }

    // Event Intelligence Detail Sheet
    val event = state.translatedSelectedEvent ?: state.selectedEvent
    if (event != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectEvent(null) },
            containerColor = MaterialTheme.colorScheme.surface,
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
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectTerritory(null) },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(state.selectedTerritoryName.orEmpty(), style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Bron: ${state.territory?.source ?: "DeepStateMap"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Laatst bijgewerkt: ${state.territory?.datetimeLabel ?: "onbekend"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Frontvlakken zijn afkomstig van de live DeepStateMap GeoJSON; theatergrenzen zijn geografische landsgrenzen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun MapFilterChip(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) dotColor.copy(alpha = 0.28f) else Color(0xCC0A1224),
            )
            .border(
                1.dp,
                if (selected) dotColor.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(999.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun MapLayersSheet(
    state: MapUiState,
    onStyle: (MapStyleId) -> Unit,
    onToggleTerritory: () -> Unit,
    onToggleEvents: () -> Unit,
    onToggleHeatmap: () -> Unit,
    onToggleClustering: () -> Unit,
    onToggleAutoRefresh: () -> Unit,
    onToggleTilt3d: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Kaartlagen & stijl", style = MaterialTheme.typography.headlineSmall)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MapStyleId.entries.forEach { styleId ->
                GlassPillButton(
                    label = styleId.labelNl,
                    selected = state.style == styleId,
                    modifier = Modifier.weight(1f),
                    onClick = { onStyle(styleId) },
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        LayerToggleRow("Frontvlakken & theatergrenzen", state.showTerritory, onToggleTerritory)
        LayerToggleRow("Nieuwsmeldingen (markers)", state.showEvents, onToggleEvents)
        LayerToggleRow("GPU-clustering op uitzoomniveau", state.clusterEnabled, onToggleClustering)
        LayerToggleRow("Intensiteits-heatmap", state.showHeatmap, onToggleHeatmap)
        LayerToggleRow("3D tactische perspectiefhoek", state.tilt3d, onToggleTilt3d)
        LayerToggleRow("Live auto-verversen (elke 5 min)", state.autoRefresh, onToggleAutoRefresh)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LayerToggleRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = { onToggle() })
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
    val badgeColor = parseEventColor(event.type.hexColor)
    val coordsText = remember(event.lat, event.lon) {
        String.format(Locale.US, "%.4f, %.4f", event.lat, event.lon)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeColor.copy(alpha = 0.16f))
                    .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    event.type.labelNl.uppercase(),
                    color = badgeColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (event.corroborationCount > 1) {
                Text(
                    "✓ ${event.corroborationCount} bronnen",
                    style = MaterialTheme.typography.labelMedium,
                    color = SignalEmerald,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(
            "${event.source} · ${event.placeName} · ${RelativeTime.formatDutch(event.publishedAtMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .clickable {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Coördinaten", coordsText))
                    Toast.makeText(context, "Coördinaten gekopieerd", Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                coordsText,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            )
            Icon(
                AppIcons.Copy,
                contentDescription = "Kopieer coördinaten",
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (summary.isNotBlank()) {
            Text(summary, style = MaterialTheme.typography.bodyMedium)
        }
        if (event.translated) {
            TextButton(onClick = onToggleOriginal) {
                Icon(AppIcons.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showOriginal) "Toon Nederlandse vertaling" else "Toon originele tekst")
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Text("Geodesische bereikringen", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(50, 150, 300, 500).forEach { km ->
                GlassPillButton(
                    label = "$km km",
                    selected = km in rangeRingsKm,
                    onClick = { onToggleRing(km) },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        GlassPillButton(
            label = "Lees volledig artikel bij bron",
            selected = true,
            modifier = Modifier.fillMaxWidth(),
            onClick = { openArticle(context, event.link) },
        )
        Spacer(Modifier.height(16.dp))
    }
}
