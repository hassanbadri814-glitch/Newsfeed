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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import nl.newsfeed.app.map.MapTimeWindow
import nl.newsfeed.app.map.MapUnit
import nl.newsfeed.app.map.SplitTerritoryGeoJson
import nl.newsfeed.app.map.TerrainStats
import nl.newsfeed.app.translate.ModelStatus
import nl.newsfeed.app.translate.TranslatorState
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
    km2 >= 100 -> String.format(Locale("nl"), "%,.0f", km2)
    else -> String.format(Locale("nl"), "%.1f", km2)
}

private fun parseColor(hex: String, fallback: Color = SignalCyan): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: MapViewModel,
    isVisible: Boolean,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val translatorState by viewModel.translatorState.collectAsStateWithLifecycle()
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
    val verifiedCount = remember(state.visibleEvents) { state.visibleEvents.count { it.isVerified } }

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
            measureGeoJson = state.measureGeoJson,
            measureRenderKey = state.measureRenderKey,
            measureMode = state.measureMode,
            events = state.visibleEvents,
            showTerritory = state.showTerritory,
            showMeZones = state.showMeZones,
            showCorridors = state.showCorridors,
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
            onAreaClick = viewModel::selectArea,
            onMeasureTap = viewModel::addMeasurePoint,
            onBoundsChanged = viewModel::updateCameraBounds,
            modifier = if (isVisible) Modifier.fillMaxSize() else Modifier.size(0.dp),
        )

        if (!isVisible) return@Box

        // Top Tactical Intelligence HUD
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Row 1: Telemetry + Search + Feed + Layers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlassCard(radius = 999.dp, darkOverlay = true) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (terr?.fromCache == false) SignalEmerald else SignalAmber),
                        )
                        Text(
                            text = "${state.visibleEvents.size} · ✓$verifiedCount",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        if (state.activeFilterCount > 0) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SignalCyan.copy(alpha = 0.25f))
                                    .clickable { viewModel.resetFilters() }
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    "${state.activeFilterCount}×",
                                    color = SignalCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassIconButton(
                        icon = if (state.searchOpen) AppIcons.Close else AppIcons.Search,
                        contentDescription = "Zoek op kaart",
                        darkOverlay = true,
                        highlighted = state.searchOpen || state.mapQuery.isNotBlank(),
                        onClick = viewModel::toggleSearchOpen,
                    )
                    GlassIconButton(
                        icon = AppIcons.ListFeed,
                        contentDescription = "Live incidentenlijst",
                        darkOverlay = true,
                        onClick = viewModel::toggleIncidentFeed,
                    )
                    GlassIconButton(
                        icon = AppIcons.Layers,
                        contentDescription = "Kaartlagen en stijl",
                        darkOverlay = true,
                        onClick = viewModel::toggleLayersSheet,
                    )
                }
            }

            // Collapsible Live Search Bar
            AnimatedVisibility(visible = state.searchOpen) {
                OutlinedTextField(
                    value = state.mapQuery,
                    onValueChange = viewModel::setMapQuery,
                    singleLine = true,
                    placeholder = { Text("Zoek stad, Houthi, Taiz, Gaza, Pokrovsk…", color = Color(0xFF94A3B8), fontSize = 13.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xEB060A12),
                        unfocusedContainerColor = Color(0xE0060A12),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = SignalCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    ),
                )
            }

            // Measure mode active banner
            if (state.measureMode) {
                val msg = when {
                    state.measureDistanceKm != null -> String.format(
                        Locale("nl"),
                        "Afstand: %.0f km · %.0f zeemijl (tik om opnieuw te meten)",
                        state.measureDistanceKm,
                        state.measureDistanceKm!! / 1.852,
                    )
                    state.measurePointCount == 1 -> "Tik op het 2e punt op de kaart…"
                    else -> "Meetmodus: tik op 2 punten (bijv. Sanaa → Rode Zee)"
                }
                Row(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xEE1A1400))
                        .border(1.dp, Color(0xFFFACC15).copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(AppIcons.Ruler, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(14.dp))
                    Text(msg, color = Color(0xFFFEF08A), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
                    Text(
                        "Sluit",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { viewModel.toggleMeasureMode() },
                    )
                }
            } else if (!state.searchOpen && state.breakingAlert != null) {
                // Live breaking alert ticker (1-tap fly to latest strike/maritime event)
                val alert = state.breakingAlert!!
                val alertColor = parseColor(alert.type.hexColor)
                Row(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xEB090508))
                        .border(1.dp, alertColor.copy(alpha = 0.72f), RoundedCornerShape(999.dp))
                        .clickable { viewModel.flyToEvent(alert) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(alertColor))
                    Text(
                        text = if (alert.isXSource) "𝕏 ${alert.placeName.uppercase()}" else alert.placeName.uppercase(),
                        color = alertColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = alert.title,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        RelativeTime.formatDutch(alert.publishedAtMillis),
                        color = Color(0xFFCBD5E1),
                        fontSize = 9.5.sp,
                    )
                }
            }

            // DeepState stats strip when viewing Ukraine/Donbas/Kursk
            val isUkraineView = state.region == MapRegion.UKRAINE || state.region == MapRegion.DONBAS || state.region == MapRegion.KURSK
            if (isUkraineView) {
                terr?.stats?.let { stats ->
                    if (stats.occupiedKm2 > 0 || stats.attackArrowCount > 0) {
                        TerrainStatsStrip(stats = stats)
                    }
                }
            }

            // Row 3: Region Quick-Jumps WITH live incident counts
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(MapRegion.entries, key = { it.name }) { region ->
                    val count = state.regionCounts[region] ?: 0
                    val label = if (count > 0 && region != MapRegion.WORLD) "${region.labelNl} $count" else region.labelNl
                    GlassPillButton(
                        label = label,
                        selected = state.region == region,
                        onClick = { viewModel.setRegion(region) },
                        darkOverlay = true,
                    )
                }
            }

            // Row 4: Perfected tactical filter bar (Time Window + Quality/X + Event Types)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                items(MapTimeWindow.entries, key = { "tw-${it.name}" }) { tw ->
                    CompactToggleChip(
                        label = tw.labelNl,
                        selected = state.timeWindow == tw,
                        accent = SignalCyan,
                        onClick = { viewModel.setTimeWindow(tw) },
                    )
                }
                item(key = "kinetic") {
                    CompactToggleChip(
                        label = "Kinetisch",
                        selected = state.kineticOnly,
                        accent = SignalRed,
                        onClick = viewModel::toggleKineticOnly,
                    )
                }
                item(key = "verified") {
                    CompactToggleChip(
                        label = "✓ Bevestigd",
                        selected = state.verifiedOnly,
                        accent = SignalEmerald,
                        onClick = viewModel::toggleVerifiedOnly,
                    )
                }
                item(key = "x-only") {
                    CompactToggleChip(
                        label = "𝕏 Arab. Zenders",
                        selected = state.xSourcesOnly,
                        accent = SignalAmber,
                        onClick = viewModel::toggleXSourcesOnly,
                    )
                }
                item(key = "new-only") {
                    CompactToggleChip(
                        label = "Nieuw",
                        selected = state.newOnly,
                        accent = SignalCyan,
                        onClick = viewModel::toggleNewOnly,
                    )
                }
                items(
                    EventType.entries.filter { it != EventType.NEWS },
                    key = { it.name },
                ) { type ->
                    MapFilterChip(
                        label = type.labelNl,
                        dotColor = parseColor(type.hexColor),
                        selected = type in state.selectedEventTypes,
                        onClick = { viewModel.toggleEventType(type) },
                    )
                }
                if (state.activeFilterCount > 0) {
                    item(key = "reset") {
                        CompactToggleChip(
                            label = "Reset",
                            selected = true,
                            accent = Color(0xFF94A3B8),
                            onClick = viewModel::resetFilters,
                        )
                    }
                }
            }
        }

        // Right-side compact tactical rail
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            GlassIconButton(
                icon = AppIcons.Target,
                contentDescription = "Centreer regio",
                darkOverlay = true,
                onClick = viewModel::resetCamera,
            )
            GlassIconButton(
                icon = AppIcons.Ruler,
                contentDescription = "Meet afstand (km & zeemijl)",
                darkOverlay = true,
                highlighted = state.measureMode,
                highlightColor = Color(0xFFFACC15),
                onClick = viewModel::toggleMeasureMode,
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
            Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item { LegendDot(Color(0xFFEF4444), "Bezet/Conflict") }
                    item { LegendDot(Color(0xFF10B981), "Bevrijd/✓") }
                    item { LegendDot(Color(0xFFFB923C), "Frontboog") }
                    item { LegendDot(Color(0xFF22D3EE), "Corridor") }
                    item { LegendDot(Color(0xFFFACC15), "Aanval") }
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
                                "${terr?.source ?: "DeepStateMap"} + Arab. X/RSS · ${terr?.datetimeLabel ?: "Laden…"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if ((terr?.fetchedAtMillis ?: 0L) > 0L) {
                            Text(
                                "Laatste update ${formatTimestamp(terr!!.fetchedAtMillis)}",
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
                            contentDescription = "Ververs kaart & live feeds",
                            darkOverlay = true,
                            onClick = { viewModel.refresh(forceNews = true) },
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

    // Liveuamap-style Chronological Incident Feed Sheet (viewport-synced!)
    if (isVisible && state.incidentFeedOpen) {
        ModalBottomSheet(
            onDismissRequest = viewModel::toggleIncidentFeed,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            IncidentFeedSheet(
                events = state.feedEvents,
                totalCount = state.visibleEvents.size,
                inViewportOnly = state.feedInViewportOnly,
                verifiedOnly = state.verifiedOnly,
                xSourcesOnly = state.xSourcesOnly,
                onToggleViewport = viewModel::toggleFeedInViewport,
                onToggleVerified = viewModel::toggleVerifiedOnly,
                onToggleXOnly = viewModel::toggleXSourcesOnly,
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
                onToggleMeZones = viewModel::toggleMeZones,
                onToggleCorridors = viewModel::toggleCorridors,
                onToggleAttacks = viewModel::toggleAttacks,
                onToggleUnits = viewModel::toggleUnits,
                onToggleEvents = viewModel::toggleEvents,
                onToggleHideGeneric = viewModel::toggleHideGenericNews,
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
    val area = state.selectedArea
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
                translatorState = translatorState,
                onToggleOriginal = { showOriginal = !showOriginal },
                onDownloadArabic = viewModel::downloadArabicAndTranslateSelected,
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
    } else if (isVisible && area != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectArea(null) },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(area.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                if (area.description.isNotBlank()) {
                    Text(area.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                Text("Bron: ${area.source}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        item { StatBadge("Bevrijd", "${formatKm2(stats.liberatedKm2)} km²", SignalEmerald) }
        if (stats.contestedKm2 > 0.5) {
            item { StatBadge("Betwist", "${formatKm2(stats.contestedKm2)} km²", SignalAmber) }
        }
        if (stats.attackArrowCount > 0) {
            item { StatBadge("Aanvalspijlen", "${stats.attackArrowCount}", Color(0xFFFACC15)) }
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
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Text("$label: ", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = Color.White, fontWeight = FontWeight.Bold)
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
private fun CompactToggleChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) accent.copy(alpha = 0.30f) else Color(0xE8060A12))
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else Color(0xFFE2E8F0),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun MapFilterChip(label: String, dotColor: Color, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) dotColor.copy(alpha = 0.32f) else Color(0xE8060A12))
            .border(1.dp, if (selected) dotColor else Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun IncidentFeedSheet(
    events: List<MapEvent>,
    totalCount: Int,
    inViewportOnly: Boolean,
    verifiedOnly: Boolean,
    xSourcesOnly: Boolean,
    onToggleViewport: () -> Unit,
    onToggleVerified: () -> Unit,
    onToggleXOnly: () -> Unit,
    onSelectEvent: (MapEvent) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Live incidenten (${events.size}${if (inViewportOnly) "/$totalCount" else ""})",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            item {
                GlassPillButton(label = "In beeld", selected = inViewportOnly, onClick = onToggleViewport)
            }
            item {
                GlassPillButton(label = "✓ Bevestigd", selected = verifiedOnly, onClick = onToggleVerified)
            }
            item {
                GlassPillButton(label = "𝕏 Arab. Zenders", selected = xSourcesOnly, onClick = onToggleXOnly)
            }
        }
        if (events.isEmpty()) {
            Text(
                if (inViewportOnly) "Geen meldingen in het huidige kaartbeeld." else "Geen incidenten binnen de huidige filter.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        } else {
            LazyColumn(
                modifier = Modifier.height(440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(events, key = { it.id }) { event ->
                    val badgeColor = parseColor(event.type.hexColor)
                    val relColor = parseColor(event.reliabilityLevel.hexColor)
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
                                .padding(top = 4.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(badgeColor),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(event.type.labelNl.uppercase(), style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                                if (event.isXSource) {
                                    SmallTag("𝕏", SignalAmber)
                                }
                                if (event.isVerified) {
                                    SmallTag("✓ ${event.reliabilityScore}%", relColor)
                                } else {
                                    SmallTag("${event.reliabilityScore}%", relColor)
                                }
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
                                "${event.placeName} (${event.precision.labelNl}) · ${RelativeTime.formatDutch(event.publishedAtMillis)} · ${event.source}" +
                                    if (event.sourceLanguage == "ar" && !event.translated) " · AR" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
private fun SmallTag(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.2f))
            .padding(horizontal = 4.dp, vertical = 1.dp),
    ) {
        Text(text, color = color, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MapLayersSheet(
    state: MapUiState,
    onStyle: (MapStyleId) -> Unit,
    onToggleTerritory: () -> Unit,
    onToggleMeZones: () -> Unit,
    onToggleCorridors: () -> Unit,
    onToggleAttacks: () -> Unit,
    onToggleUnits: () -> Unit,
    onToggleEvents: () -> Unit,
    onToggleHideGeneric: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
        Text("MIDDEN-OOSTEN & RODE ZEE", style = MaterialTheme.typography.labelSmall, color = SignalCyan, fontWeight = FontWeight.Bold)
        LayerToggleRow("Conflictzones & frontbogen (indicatief)", state.showMeZones, onToggleMeZones)
        LayerToggleRow("Scheepvaartcorridors (Bab al-Mandab / Hormuz)", state.showCorridors, onToggleCorridors)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Text("OEKRAÏNE (DEEPSTATEMAP LIVE)", style = MaterialTheme.typography.labelSmall, color = SignalCyan, fontWeight = FontWeight.Bold)
        LayerToggleRow("Terreinvlakken (bezet / bevrijd / betwist)", state.showTerritory, onToggleTerritory)
        LayerToggleRow("Aanvalsrichtingen (pijlen)", state.showAttacks, onToggleAttacks)
        LayerToggleRow("Militaire eenheden", state.showUnits, onToggleUnits)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Text("INCIDENTEN & FILTER", style = MaterialTheme.typography.labelSmall, color = SignalCyan, fontWeight = FontWeight.Bold)
        LayerToggleRow("Nieuwsincidenten (tactische iconen)", state.showEvents, onToggleEvents)
        LayerToggleRow("Verberg algemene niet-oorlogsberichten", state.hideGenericNews, onToggleHideGeneric)
        LayerToggleRow("GPU-clustering op uitzoomniveau", state.clusterEnabled, onToggleClustering)
        LayerToggleRow("Intensiteits-heatmap", state.showHeatmap, onToggleHeatmap)
        LayerToggleRow("3D tactische perspectiefhoek", state.tilt3d, onToggleTilt3d)
        LayerToggleRow("Live auto-verversen (elke 3 min)", state.autoRefresh, onToggleAutoRefresh)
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
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun UnitDetailSheet(unit: MapUnit) {
    val context = LocalContext.current
    val coords = remember(unit.lat, unit.lon) { String.format(Locale.US, "%.4f, %.4f", unit.lat, unit.lon) }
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
    translatorState: TranslatorState,
    onToggleOriginal: () -> Unit,
    onDownloadArabic: () -> Unit,
    onToggleRing: (Int) -> Unit,
) {
    val context = LocalContext.current
    val title = if (showOriginal) event.originalTitle else event.title
    val summary = if (showOriginal) event.originalSummary else event.summary
    val badgeColor = parseColor(event.type.hexColor)
    val relColor = parseColor(event.reliabilityLevel.hexColor)
    val coordsText = remember(event.lat, event.lon) { String.format(Locale.US, "%.4f, %.4f", event.lat, event.lon) }
    val hasArabicModel = "ar" in translatorState.downloadedLanguages

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeColor.copy(alpha = 0.20f))
                    .border(1.dp, badgeColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(event.type.labelNl.uppercase(), color = badgeColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            if (event.isXSource) {
                SmallTag("𝕏 BREAKING", SignalAmber)
            }
            if (event.corroborationCount > 1) {
                SmallTag("✓ ${event.corroborationCount} bronnen", SignalEmerald)
            }
        }

        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(
            "${event.source} · ${event.placeName} · ${RelativeTime.formatDutch(event.publishedAtMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Reliability & Precision Card
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.ShieldCheck, contentDescription = null, tint = relColor, modifier = Modifier.size(15.dp))
                    Text(
                        "${event.reliabilityLevel.labelNl} · ${event.sourceTier.labelNl}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    "${event.reliabilityScore}/100",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = relColor,
                    fontWeight = FontWeight.Bold,
                )
            }
            LinearProgressIndicator(
                progress = { (event.reliabilityScore / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                color = relColor,
                trackColor = Color.White.copy(alpha = 0.14f),
            )
            Text(
                "Locatieprecisie: ${event.precision.labelNl} (±${event.precision.uncertaintyRadiusKm.toInt()} km cirkel op kaart)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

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

        if (event.sourceLanguage == "ar" && !event.translated && !hasArabicModel) {
            GlassPillButton(
                label = if (translatorState.status == ModelStatus.DOWNLOADING) {
                    "Arabisch model downloaden…"
                } else {
                    "Download Arabisch → NL vertaling"
                },
                selected = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = onDownloadArabic,
            )
        }

        if (event.translated) {
            TextButton(onClick = onToggleOriginal) {
                Icon(AppIcons.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showOriginal) "Toon Nederlandse vertaling" else "Toon originele tekst")
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Text("Geodesische bereikringen (o.a. raketbereik)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(listOf(50, 150, 300, 500, 1000, 2000)) { km ->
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
