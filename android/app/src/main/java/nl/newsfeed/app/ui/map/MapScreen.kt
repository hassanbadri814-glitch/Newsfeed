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
import androidx.compose.foundation.lazy.LazyColumn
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
import nl.newsfeed.app.map.MapStyleId
import nl.newsfeed.app.map.MapUnit
import nl.newsfeed.app.map.SplitTerritoryGeoJson
import nl.newsfeed.app.map.TerrainStats
import nl.newsfeed.app.ui.AppIcons
import nl.newsfeed.app.ui.RelativeTime
import nl.newsfeed.app.ui.openArticle
import nl.newsfeed.app.ui.theme.GlassCard
import nl.newsfeed.app.ui.theme.GlassIconButton
import nl.newsfeed.app.ui.theme.GlassPillButton
import nl.newsfeed.app.ui.theme.SignalAmber
import nl.newsfeed.app.ui.theme.SignalCyan
import nl.newsfeed.app.ui.theme.SignalEmerald
import nl.newsfeed.app.ui.theme.SignalRed
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val mapTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM HH:mm", Locale("nl"))

private fun formatTimestamp(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(mapTimeFormatter)

private fun formatKm2(km2: Double): String = when {
    km2 >= 10_000 -> String.format(Locale("nl"), "%,.0f", km2)
    km2 >= 100 -> String.format(Locale("nl"), "%,.0f", km2)
    else -> String.format(Locale("nl"), "%.1f", km2)
}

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

    val terr = state.territory
    val territoryKey = remember(terr?.snapshotId, terr?.changedIds?.size) {
        "${terr?.snapshotId ?: "none"}-${terr?.changedIds?.size ?: 0}"
    }

    Box(if (isVisible) Modifier.fillMaxSize() else Modifier.size(0.dp)) {
        MapLibreView(
            isVisible = isVisible,
            style = state.style,
            region = state.region,
            cameraTarget = state.cameraTarget,
            tilt3d = state.tilt3d,
            territoryKey = territoryKey,
            splitTerritory = terr?.split ?: SplitTerritoryGeoJson(),
            units = terr?.units.orEmpty(),
            eventsGeoJson = state.eventsGeoJson,
            eventsRenderKey = state.eventsRenderKey,
            ringsGeoJson = state.ringsGeoJson,
            ringsRenderKey = state.ringsRenderKey,
            events = state.visibleEvents,
            showTerritory = state.showTerritory,
            showUnits = state.showUnits,
            showAttacks = state.showAttacks,
            showEvents = state.showEvents,
            showHeatmap = state.showHeatmap,
            clusterEnabled = state.clusterEnabled,
            onEventClick = { event ->
                showOriginal = false
                viewModel.selectEvent(event)
            },
            onUnitClick = viewModel::selectUnit,
            onTerritoryClick = viewModel::selectTerritory,
            modifier = if (isVisible) Modifier.fillMaxSize() else Modifier.size(0.dp),
        )

        if (!isVisible) return@Box

        // Top tactical intelligence HUD
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // Row 1: Telemetry & quick buttons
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
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (terr?.fromCache == false) SignalEmerald else SignalAmber),
                        )
                        Text(
                            text = "${state.visibleEvents.size} meldingen · ${terr?.stats?.unitCount ?: 0} eenh.",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    GlassIconButton(
                        icon = AppIcons.ListFeed,
                        contentDescription = "Live incidentenlijst",
                        darkOverlay = true,
                        onClick = viewModel::toggleIncidentFeed,
                    )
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

            // Row 2: Live DeepStateMap terrain stats pill (Bezet / Bevrijd / Aanvalsrichtingen)
            terr?.stats?.let { stats ->
                if (stats.occupiedKm2 > 0 || stats.attackArrowCount > 0) {
                    TerrainStatsStrip(stats = stats)
                }
            }

            // Row 3: Region jump selector (incl. zoomed Donbas & Koersk frontlines)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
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

            // Row 4: Tactical incident filter pills (Raket, Drone, Beschieting, Offensief, Defensief, ...)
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
                items(
                    EventType.entries.filter { it != EventType.NEWS && it != EventType.FRONTLINE },
                    key = { it.name },
                ) { type ->
                    MapFilterChip(
                        label = type.labelNl,
                        dotColor = parseEventColor(type.hexColor),
                        selected = type in state.selectedEventTypes,
                        onClick = { viewModel.toggleEventType(type) },
                    )
                }
            }
        }

        // Right-side compact control rail
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            GlassIconButton(
                icon = AppIcons.Target,
                contentDescription = "Centreer frontlinie",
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
                highlightColor = SignalAmber,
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

        // Bottom live legend + source status + timeline playback
        GlassCard(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            radius = 20.dp,
            darkOverlay = true,
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                // Compact color legend
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(Color(0xFFEF4444), "Bezet")
                    LegendDot(Color(0xFF10B981), "Bevrijd")
                    LegendDot(Color(0xFFFBBF24), "Betwist")
                    LegendDot(Color(0xFFFF3B30), "Aanval")
                    LegendDot(Color(0xFF991B1B), "Eenheid")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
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
                                "${terr?.source ?: "DeepStateMap"} · ${terr?.datetimeLabel ?: "Laden…"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if ((terr?.fetchedAtMillis ?: 0L) > 0L) {
                            Text(
                                "Opgehaald ${formatTimestamp(terr!!.fetchedAtMillis)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = Color(0xFFCBD5E1),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (state.refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = SignalCyan)
                    } else {
                        GlassIconButton(
                            icon = AppIcons.Refresh,
                            contentDescription = "Ververs frontlinie",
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
                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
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
                                    .border(1.dp, SignalCyan.copy(alpha = 0.7f), CircleShape)
                                    .clickable { viewModel.toggleTimelinePlayback() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (state.isPlayingTimeline) AppIcons.Pause else AppIcons.Play,
                                    contentDescription = if (state.isPlayingTimeline) "Pauzeer" else "Afspelen",
                                    tint = SignalCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                val snap = state.snapshots.getOrNull(state.timelineIndex)
                                Text(
                                    "Snapshot ${state.timelineIndex + 1}/${state.snapshots.size} · ${snap?.datetimeLabel ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = Color.White,
                                )
                                Slider(
                                    value = state.timelineIndex.toFloat(),
                                    onValueChange = { viewModel.scrubTimeline(it.toInt()) },
                                    valueRange = 0f..(state.snapshots.lastIndex.coerceAtLeast(0)).toFloat(),
                                    steps = (state.snapshots.size - 2).coerceAtLeast(0),
                                    colors = SliderDefaults.colors(
                                        thumbColor = SignalCyan,
                                        activeTrackColor = SignalCyan,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Liveuamap-style Chronological Incident Feed Sheet
    if (isVisible && state.incidentFeedOpen) {
        ModalBottomSheet(
            onDismissRequest = viewModel::toggleIncidentFeed,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            IncidentFeedSheet(
                events = state.visibleEvents,
                onSelectEvent = viewModel::flyToEvent,
            )
        }
    }

    // Layers & Style Sheet
    if (isVisible && state.layersOpen) {
        ModalBottomSheet(
            onDismissRequest = viewModel::toggleLayersSheet,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            MapLayersSheet(
                state = state,
                onStyle = viewModel::setStyle,
                onToggleTerritory = viewModel::toggleTerritory,
                onToggleAttacks = viewModel::toggleAttacks,
                onToggleUnits = viewModel::toggleUnits,
                onToggleEvents = viewModel::toggleEvents,
                onToggleHeatmap = viewModel::toggleHeatmap,
                onToggleClustering = viewModel::toggleClustering,
                onToggleAutoRefresh = viewModel::toggleAutoRefresh,
                onToggleTilt3d = viewModel::toggleTilt3d,
            )
        }
    }

    // Incident Event Sheet
    val event = state.translatedSelectedEvent ?: state.selectedEvent
    val unit = state.selectedUnit
    if (isVisible && event != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectEvent(null) },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            EventSheet(
                event = event,
                showOriginal = showOriginal,
                rangeRingsKm = state.rangeRingsKm,
                onToggleOriginal = { showOriginal = !showOriginal },
                onToggleRing = viewModel::toggleRangeRing,
            )
        }
    } else if (isVisible && unit != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectUnit(null) },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            UnitDetailSheet(unit = unit)
        }
    } else if (isVisible && !state.selectedTerritoryName.isNullOrBlank()) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectTerritory(null) },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(state.selectedTerritoryName.orEmpty(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                Text("Bron: ${terr?.source ?: "DeepStateMap"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Laatst bijgewerkt: ${terr?.datetimeLabel ?: "onbekend"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TerrainStatsStrip(stats: TerrainStats) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            val delta = if (abs(stats.deltaOccupiedKm2) >= 0.5) {
                val sign = if (stats.deltaOccupiedKm2 > 0) "+" else ""
                " ($sign${formatKm2(stats.deltaOccupiedKm2)})"
            } else ""
            StatBadge("Bezet", "${formatKm2(stats.occupiedKm2)} km²$delta", SignalRed)
        }
        item {
            StatBadge("Bevrijd", "${formatKm2(stats.liberatedKm2)} km²", SignalEmerald)
        }
        if (stats.contestedKm2 > 0.5) {
            item { StatBadge("Betwist", "${formatKm2(stats.contestedKm2)} km²", SignalAmber) }
        }
        if (stats.attackArrowCount > 0) {
            item { StatBadge("Aanvalsrichtingen", "${stats.attackArrowCount}", Color(0xFFFACC15)) }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xE8060A12))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(
            "$label: ",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFCBD5E1),
        )
        Text(
            value,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, color = Color(0xFFE2E8F0), fontWeight = FontWeight.Medium)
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
            .background(if (selected) dotColor.copy(alpha = 0.32f) else Color(0xE8060A12))
            .border(
                1.dp,
                if (selected) dotColor else Color.White.copy(alpha = 0.22f),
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
private fun IncidentFeedSheet(
    events: List<MapEvent>,
    onSelectEvent: (MapEvent) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(
            "Live incidenten (${events.size})",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            "Tik op een melding om direct naar die locatie te vliegen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        if (events.isEmpty()) {
            Text("Geen incidenten binnen de huidige filter.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
        } else {
            LazyColumn(
                modifier = Modifier.height(420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(events, key = { it.id }) { event ->
                    val badgeColor = parseEventColor(event.type.hexColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .clickable { onSelectEvent(event) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            Modifier
                                .padding(top = 3.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(badgeColor),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    event.type.labelNl.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "· ${event.placeName} · ${RelativeTime.formatDutch(event.publishedAtMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                event.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                event.source + if (event.corroborationCount > 1) " · ✓${event.corroborationCount} bronnen" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun MapLayersSheet(
    state: MapUiState,
    onStyle: (MapStyleId) -> Unit,
    onToggleTerritory: () -> Unit,
    onToggleAttacks: () -> Unit,
    onToggleUnits: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Kaartlagen & stijl", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MapStyleId.entries.forEach { styleId ->
                GlassPillButton(
                    label = styleId.labelNl,
                    selected = state.style == styleId,
                    modifier = Modifier.weight(1f),
                    onClick = { onStyle(styleId) },
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        LayerToggleRow("Terreinvlakken (bezet / bevrijd / betwist)", state.showTerritory, onToggleTerritory)
        LayerToggleRow("Aanvalsrichtingen (DeepState pijlen)", state.showAttacks, onToggleAttacks)
        LayerToggleRow("Militaire eenheden (DeepState posities)", state.showUnits, onToggleUnits)
        LayerToggleRow("Nieuwsincidenten (tactische iconen)", state.showEvents, onToggleEvents)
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
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun UnitDetailSheet(unit: MapUnit) {
    val context = LocalContext.current
    val coords = remember(unit.lat, unit.lon) {
        String.format(Locale.US, "%.4f, %.4f", unit.lat, unit.lon)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF991B1B).copy(alpha = 0.25f))
                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text("MILITAIRE EENHEID · ${unit.source.uppercase()}", color = Color(0xFFFCA5A5), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Text(unit.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        if (unit.description.isNotBlank()) {
            Text(unit.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Coördinaten", coords))
                    Toast.makeText(context, "Coördinaten gekopieerd", Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(coords, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurface)
            Icon(AppIcons.Copy, contentDescription = "Kopieer", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeColor.copy(alpha = 0.20f))
                    .border(1.dp, badgeColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(event.type.labelNl.uppercase(), color = badgeColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            if (event.corroborationCount > 1) {
                Text("✓ ${event.corroborationCount} bronnen", style = MaterialTheme.typography.labelMedium, color = SignalEmerald, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Text("${event.source} · ${event.placeName} · ${RelativeTime.formatDutch(event.publishedAtMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Coördinaten", coordsText))
                    Toast.makeText(context, "Coördinaten gekopieerd", Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(coordsText, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurface)
            Icon(AppIcons.Copy, contentDescription = "Kopieer coördinaten", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (summary.isNotBlank()) {
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        if (event.translated) {
            TextButton(onClick = onToggleOriginal) {
                Icon(AppIcons.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showOriginal) "Toon Nederlandse vertaling" else "Toon originele tekst")
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Text("Geodesische bereikringen", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(50, 150, 300, 500).forEach { km ->
                GlassPillButton(label = "$km km", selected = km in rangeRingsKm, onClick = { onToggleRing(km) })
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
