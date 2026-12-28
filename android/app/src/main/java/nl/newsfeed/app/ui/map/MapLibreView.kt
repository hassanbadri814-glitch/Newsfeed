package nl.newsfeed.app.ui.map

import android.graphics.Color
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import nl.newsfeed.app.NewsApp
import nl.newsfeed.app.map.MapEvent
import nl.newsfeed.app.map.MapRegion
import nl.newsfeed.app.map.MapRepository
import nl.newsfeed.app.map.MapStyleId
import nl.newsfeed.app.map.MapUnit
import nl.newsfeed.app.map.SplitTerritoryGeoJson
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.HeatmapLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource

@Composable
fun MapLibreView(
    isVisible: Boolean,
    style: MapStyleId,
    region: MapRegion,
    cameraTarget: MapCameraTarget?,
    tilt3d: Boolean,
    territoryKey: String,
    splitTerritory: SplitTerritoryGeoJson,
    units: List<MapUnit>,
    eventsGeoJson: String,
    eventsRenderKey: Int,
    ringsGeoJson: String,
    ringsRenderKey: Int,
    events: List<MapEvent>,
    showTerritory: Boolean,
    showUnits: Boolean,
    showAttacks: Boolean,
    showEvents: Boolean,
    showHeatmap: Boolean,
    clusterEnabled: Boolean,
    onEventClick: (MapEvent) -> Unit,
    onUnitClick: (MapUnit) -> Unit,
    onTerritoryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val holder = remember { MapHolder() }

    // CRITICAL FREEZE FIX:
    // 1. Use TextureView (textureMode = true) so MapLibre plays flawlessly with Compose tabs & overlays.
    // 2. Call onCreate(null) BEFORE any onStart()/onResume() can ever execute.
    val mapView = remember {
        (context.applicationContext as? NewsApp)?.ensureMapLibreInitialized()
        val options = MapLibreMapOptions.createFromAttributes(context)
            .textureMode(true)
            .compassEnabled(true)
            .logoEnabled(false)
            .attributionEnabled(true)
            .rotateGesturesEnabled(true)
            .tiltGesturesEnabled(true)
        MapView(context, options).also { mv ->
            mv.onCreate(null)
            holder.created = true
        }
    }

    LaunchedEffect(isVisible) {
        if (!holder.created || holder.destroyed) return@LaunchedEffect
        if (isVisible) {
            mapView.visibility = View.VISIBLE
            mapView.onStart()
            mapView.onResume()
        } else {
            mapView.onPause()
            mapView.onStop()
            mapView.visibility = View.GONE
        }
    }

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            if (!holder.created || holder.destroyed) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> if (holder.visible) mapView.onStart()
                Lifecycle.Event.ON_RESUME -> if (holder.visible) mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (!holder.destroyed) {
                holder.destroyed = true
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    holder.visible = isVisible
    holder.events = events
    holder.units = units
    holder.onEventClick = onEventClick
    holder.onUnitClick = onUnitClick
    holder.onTerritoryClick = onTerritoryClick

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            if (!holder.created || holder.destroyed) return@AndroidView
            view.getMapAsync { map ->
                holder.map = map
                val targetTilt = if (tilt3d) 48.0 else 0.0

                val syncAll = { loadedStyle: Style, forceRebind: Boolean ->
                    MapTacticalIcons.registerAll(loadedStyle)
                    ensureLayers(loadedStyle, clusterEnabled)

                    if (forceRebind || holder.territoryKey != territoryKey) {
                        holder.territoryKey = territoryKey
                        upsertPlainSource(loadedStyle, SRC_THEATERS, splitTerritory.theaters)
                        upsertPlainSource(loadedStyle, SRC_OCCUPIED, splitTerritory.occupied)
                        upsertPlainSource(loadedStyle, SRC_LIBERATED, splitTerritory.liberated)
                        upsertPlainSource(loadedStyle, SRC_CONTESTED, splitTerritory.contested)
                        upsertPlainSource(loadedStyle, SRC_ATTACKS, splitTerritory.attacks)
                        upsertPlainSource(loadedStyle, SRC_CHANGED, splitTerritory.changed)
                        upsertPlainSource(loadedStyle, SRC_UNITS, splitTerritory.units)
                    }
                    if (forceRebind || holder.eventsKey != eventsRenderKey) {
                        holder.eventsKey = eventsRenderKey
                        upsertEventsSource(loadedStyle, eventsGeoJson, clusterEnabled)
                        upsertPlainSource(loadedStyle, SRC_HEATMAP, eventsGeoJson)
                    }
                    if (forceRebind || holder.ringsKey != ringsRenderKey) {
                        holder.ringsKey = ringsRenderKey
                        upsertPlainSource(loadedStyle, SRC_RINGS, ringsGeoJson)
                    }

                    val visKey = listOf(showTerritory, showUnits, showAttacks, showEvents, showHeatmap, clusterEnabled)
                    if (forceRebind || holder.visibilityKey != visKey) {
                        holder.visibilityKey = visKey
                        applyVisibility(loadedStyle, showTerritory, showUnits, showAttacks, showEvents, showHeatmap, clusterEnabled)
                    }
                }

                if (holder.styleId != style) {
                    holder.styleId = style
                    holder.clusterEnabled = clusterEnabled
                    holder.tilt3d = tilt3d
                    holder.cameraToken = cameraTarget?.token ?: -1
                    map.setStyle(Style.Builder().fromUri(style.styleUri)) { loadedStyle ->
                        syncAll(loadedStyle, true)
                        val lat = cameraTarget?.lat ?: region.lat
                        val lon = cameraTarget?.lon ?: region.lon
                        val zoom = cameraTarget?.zoom ?: region.zoom
                        map.moveCamera(
                            CameraUpdateFactory.newCameraPosition(
                                CameraPosition.Builder()
                                    .target(LatLng(lat, lon))
                                    .zoom(zoom)
                                    .tilt(targetTilt)
                                    .bearing(0.0)
                                    .build(),
                            ),
                        )
                    }
                } else {
                    val loadedStyle = map.style
                    if (loadedStyle != null) {
                        if (holder.clusterEnabled != clusterEnabled) {
                            holder.clusterEnabled = clusterEnabled
                            recreateEventsSource(loadedStyle, eventsGeoJson, clusterEnabled)
                            applyVisibility(loadedStyle, showTerritory, showUnits, showAttacks, showEvents, showHeatmap, clusterEnabled)
                        } else {
                            syncAll(loadedStyle, false)
                        }
                    }

                    val newToken = cameraTarget?.token ?: -1
                    if (cameraTarget != null && newToken != holder.cameraToken) {
                        holder.cameraToken = newToken
                        holder.tilt3d = tilt3d
                        map.animateCamera(
                            CameraUpdateFactory.newCameraPosition(
                                CameraPosition.Builder()
                                    .target(LatLng(cameraTarget.lat, cameraTarget.lon))
                                    .zoom(cameraTarget.zoom)
                                    .tilt(targetTilt)
                                    .bearing(0.0)
                                    .build(),
                            ),
                            600,
                        )
                    } else if (holder.tilt3d != tilt3d) {
                        holder.tilt3d = tilt3d
                        map.animateCamera(
                            CameraUpdateFactory.newCameraPosition(
                                CameraPosition.Builder(map.cameraPosition).tilt(targetTilt).build(),
                            ),
                            380,
                        )
                    }
                }

                if (!holder.clickAttached) {
                    holder.clickAttached = true
                    map.addOnMapClickListener { latLng ->
                        val screen = map.projection.toScreenLocation(latLng)

                        // 1. Cluster tap → smooth zoom into cluster expansion level
                        val clusterHit = map.queryRenderedFeatures(screen, LYR_CLUSTER_CIRCLE).firstOrNull()
                        if (clusterHit != null) {
                            val src = map.style?.getSourceAs<GeoJsonSource>(SRC_EVENTS)
                            val zoom = src?.getClusterExpansionZoom(clusterHit)?.toDouble()
                                ?: (map.cameraPosition.zoom + 2.0)
                            map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, zoom.coerceAtMost(14.0)), 420)
                            return@addOnMapClickListener true
                        }

                        // 2. Tactical news event marker tap
                        val eventId = map.queryRenderedFeatures(screen, LYR_EVENTS_SYMBOL)
                            .firstOrNull { it.hasProperty("eventId") }
                            ?.getStringProperty("eventId")
                        if (eventId != null) {
                            holder.events.firstOrNull { it.id == eventId }?.let(holder.onEventClick)
                            return@addOnMapClickListener true
                        }

                        // 3. DeepStateMap military unit tap
                        val unitId = map.queryRenderedFeatures(screen, LYR_UNITS_SYMBOL)
                            .firstOrNull { it.hasProperty("id") }
                            ?.getStringProperty("id")
                        if (unitId != null) {
                            holder.units.firstOrNull { it.id == unitId }?.let(holder.onUnitClick)
                            return@addOnMapClickListener true
                        }

                        // 4. Frontline terrain polygon tap
                        val terrName = map.queryRenderedFeatures(
                            screen,
                            LYR_ATTACKS_FILL, LYR_LIBERATED_FILL, LYR_OCCUPIED_FILL, LYR_CONTESTED_FILL,
                        ).firstOrNull { it.hasProperty("name") }?.getStringProperty("name")
                        if (!terrName.isNullOrBlank()) {
                            holder.onTerritoryClick(terrName)
                            return@addOnMapClickListener true
                        }
                        false
                    }
                }
            }
        },
    )
}

private class MapHolder {
    var created = false
    var destroyed = false
    var visible = false
    var map: MapLibreMap? = null
    var styleId: MapStyleId? = null
    var cameraToken = -1
    var tilt3d = false
    var clusterEnabled = true
    var territoryKey: String? = null
    var eventsKey = Int.MIN_VALUE
    var ringsKey = Int.MIN_VALUE
    var visibilityKey: List<Boolean>? = null
    var clickAttached = false
    var events: List<MapEvent> = emptyList()
    var units: List<MapUnit> = emptyList()
    var onEventClick: (MapEvent) -> Unit = {}
    var onUnitClick: (MapUnit) -> Unit = {}
    var onTerritoryClick: (String) -> Unit = {}
}

private const val SRC_THEATERS = "ds-theaters"
private const val SRC_OCCUPIED = "ds-occupied"
private const val SRC_LIBERATED = "ds-liberated"
private const val SRC_CONTESTED = "ds-contested"
private const val SRC_ATTACKS = "ds-attacks"
private const val SRC_CHANGED = "ds-changed"
private const val SRC_UNITS = "ds-units"
private const val SRC_EVENTS = "ds-events"
private const val SRC_HEATMAP = "ds-heatmap"
private const val SRC_RINGS = "ds-rings"

private const val LYR_THEATERS_LINE = "lyr-theaters-line"
private const val LYR_OCCUPIED_FILL = "lyr-occupied-fill"
private const val LYR_OCCUPIED_LINE = "lyr-occupied-line"
private const val LYR_LIBERATED_FILL = "lyr-liberated-fill"
private const val LYR_LIBERATED_LINE = "lyr-liberated-line"
private const val LYR_CONTESTED_FILL = "lyr-contested-fill"
private const val LYR_CONTESTED_LINE = "lyr-contested-line"
private const val LYR_ATTACKS_FILL = "lyr-attacks-fill"
private const val LYR_ATTACKS_LINE = "lyr-attacks-line"
private const val LYR_CHANGED_LINE = "lyr-changed-line"
private const val LYR_HEATMAP = "lyr-heatmap"
private const val LYR_RINGS_LINE = "lyr-rings-line"
private const val LYR_RINGS_LABEL = "lyr-rings-label"
private const val LYR_UNITS_SYMBOL = "lyr-units-symbol"
private const val LYR_CLUSTER_HALO = "lyr-cluster-halo"
private const val LYR_CLUSTER_CIRCLE = "lyr-cluster-circle"
private const val LYR_CLUSTER_COUNT = "lyr-cluster-count"
private const val LYR_EVENTS_HALO = "lyr-events-halo"
private const val LYR_EVENTS_SYMBOL = "lyr-events-symbol"
private const val LYR_EVENTS_BADGE = "lyr-events-badge"

private fun ensureLayers(style: Style, clusterEnabled: Boolean) {
    listOf(SRC_THEATERS, SRC_OCCUPIED, SRC_LIBERATED, SRC_CONTESTED, SRC_ATTACKS, SRC_CHANGED, SRC_UNITS, SRC_HEATMAP, SRC_RINGS)
        .forEach { id ->
            if (style.getSource(id) == null) {
                style.addSource(GeoJsonSource(id, MapRepository.EMPTY_COLLECTION))
            }
        }
    if (style.getSource(SRC_EVENTS) == null) {
        val opts = GeoJsonOptions().withCluster(clusterEnabled).withClusterRadius(46).withClusterMaxZoom(8)
        style.addSource(GeoJsonSource(SRC_EVENTS, MapRepository.EMPTY_COLLECTION, opts))
    }

    if (style.getLayer(LYR_THEATERS_LINE) != null) return

    // 1. Subtle dashed country borders (explicitly NOT live frontlines)
    style.addLayer(
        LineLayer(LYR_THEATERS_LINE, SRC_THEATERS).withProperties(
            PropertyFactory.lineColor(Color.parseColor("#64748B")),
            PropertyFactory.lineOpacity(0.45f),
            PropertyFactory.lineWidth(1.0f),
            PropertyFactory.lineDasharray(arrayOf(3f, 3f)),
        ),
    )

    // 2. Occupied territory (Liveuamap/DeepState crimson)
    style.addLayer(
        FillLayer(LYR_OCCUPIED_FILL, SRC_OCCUPIED).withProperties(
            PropertyFactory.fillColor(Color.parseColor("#DC2626")),
            PropertyFactory.fillOpacity(0.32f),
        ),
    )
    style.addLayer(
        LineLayer(LYR_OCCUPIED_LINE, SRC_OCCUPIED).withProperties(
            PropertyFactory.lineColor(Color.parseColor("#EF4444")),
            PropertyFactory.lineWidth(1.3f),
        ),
    )

    // 3. Liberated territory / Ukraine gains (bright emerald)
    style.addLayer(
        FillLayer(LYR_LIBERATED_FILL, SRC_LIBERATED).withProperties(
            PropertyFactory.fillColor(Color.parseColor("#10B981")),
            PropertyFactory.fillOpacity(0.30f),
        ),
    )
    style.addLayer(
        LineLayer(LYR_LIBERATED_LINE, SRC_LIBERATED).withProperties(
            PropertyFactory.lineColor(Color.parseColor("#34D399")),
            PropertyFactory.lineWidth(1.3f),
        ),
    )

    // 4. Contested / gray zone (slate-amber dashed)
    style.addLayer(
        FillLayer(LYR_CONTESTED_FILL, SRC_CONTESTED).withProperties(
            PropertyFactory.fillColor(Color.parseColor("#94A3B8")),
            PropertyFactory.fillOpacity(0.28f),
        ),
    )
    style.addLayer(
        LineLayer(LYR_CONTESTED_LINE, SRC_CONTESTED).withProperties(
            PropertyFactory.lineColor(Color.parseColor("#FBBF24")),
            PropertyFactory.lineWidth(1.2f),
            PropertyFactory.lineDasharray(arrayOf(2f, 2f)),
        ),
    )

    // 5. Offensive directions / attack arrows
    style.addLayer(
        FillLayer(LYR_ATTACKS_FILL, SRC_ATTACKS).withProperties(
            PropertyFactory.fillColor(Color.parseColor("#FF3B30")),
            PropertyFactory.fillOpacity(0.55f),
        ),
    )
    style.addLayer(
        LineLayer(LYR_ATTACKS_LINE, SRC_ATTACKS).withProperties(
            PropertyFactory.lineColor(Color.parseColor("#FACC15")),
            PropertyFactory.lineWidth(1.8f),
        ),
    )

    // 6. Newly shifted polygons between snapshots
    style.addLayer(
        LineLayer(LYR_CHANGED_LINE, SRC_CHANGED).withProperties(
            PropertyFactory.lineColor(Color.parseColor("#FDE047")),
            PropertyFactory.lineWidth(2.8f),
        ),
    )

    // 7. Activity Heatmap
    style.addLayer(
        HeatmapLayer(LYR_HEATMAP, SRC_HEATMAP).withProperties(
            PropertyFactory.heatmapWeight(Expression.coalesce(Expression.get("weight"), Expression.literal(0.5))),
            PropertyFactory.heatmapIntensity(
                Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(1, 0.8f), Expression.stop(8, 2.2f)),
            ),
            PropertyFactory.heatmapColor(
                Expression.interpolate(
                    Expression.linear(), Expression.heatmapDensity(),
                    Expression.stop(0.0, Expression.rgba(56, 189, 248, 0.0)),
                    Expression.stop(0.25, Expression.rgba(56, 189, 248, 0.45)),
                    Expression.stop(0.55, Expression.rgba(245, 158, 11, 0.72)),
                    Expression.stop(0.85, Expression.rgba(251, 113, 133, 0.88)),
                    Expression.stop(1.0, Expression.rgba(255, 59, 48, 0.96)),
                ),
            ),
            PropertyFactory.heatmapRadius(
                Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(1, 18f), Expression.stop(8, 36f)),
            ),
            PropertyFactory.heatmapOpacity(0.75f),
            PropertyFactory.visibility(Property.NONE),
        ),
    )

    // 8. Geodesic range rings + labels
    style.addLayer(
        LineLayer(LYR_RINGS_LINE, SRC_RINGS)
            .withFilter(Expression.has("label"))
            .withProperties(
                PropertyFactory.lineColor(Color.parseColor("#38BDF8")),
                PropertyFactory.lineWidth(1.9f),
                PropertyFactory.lineDasharray(arrayOf(3f, 2f)),
            ),
    )
    style.addLayer(
        SymbolLayer(LYR_RINGS_LABEL, SRC_RINGS)
            .withFilter(Expression.has("ringLabel"))
            .withProperties(
                PropertyFactory.textField(Expression.get("ringLabel")),
                PropertyFactory.textSize(10.5f),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textHaloColor(Color.parseColor("#000000")),
                PropertyFactory.textHaloWidth(1.6f),
                PropertyFactory.textOffset(arrayOf(0f, -0.9f)),
            ),
    )

    // 9. DeepStateMap military unit positions (diamond tactical markers)
    style.addLayer(
        SymbolLayer(LYR_UNITS_SYMBOL, SRC_UNITS).withProperties(
            PropertyFactory.iconImage("icon-unit"),
            PropertyFactory.iconSize(
                Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(4, 0.42f), Expression.stop(9, 0.72f)),
            ),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(false),
        ),
    )

    // 10. GPU cluster bubbles for news incidents
    style.addLayer(
        CircleLayer(LYR_CLUSTER_HALO, SRC_EVENTS)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.circleRadius(
                    Expression.step(Expression.get("point_count"), Expression.literal(22f), Expression.stop(5, 26f), Expression.stop(15, 31f)),
                ),
                PropertyFactory.circleColor(
                    Expression.step(Expression.get("point_count"), Expression.literal("#38BDF8"), Expression.stop(5, "#F59E0B"), Expression.stop(15, "#EF4444")),
                ),
                PropertyFactory.circleOpacity(0.28f),
            ),
    )
    style.addLayer(
        CircleLayer(LYR_CLUSTER_CIRCLE, SRC_EVENTS)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.circleRadius(
                    Expression.step(Expression.get("point_count"), Expression.literal(15f), Expression.stop(5, 19f), Expression.stop(15, 23f)),
                ),
                PropertyFactory.circleColor(
                    Expression.step(Expression.get("point_count"), Expression.literal("#0284C7"), Expression.stop(5, "#D97706"), Expression.stop(15, "#DC2626")),
                ),
                PropertyFactory.circleStrokeColor(Color.WHITE),
                PropertyFactory.circleStrokeWidth(2.0f),
            ),
    )
    style.addLayer(
        SymbolLayer(LYR_CLUSTER_COUNT, SRC_EVENTS)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.textField(Expression.toString(Expression.get("point_count_abbreviated"))),
                PropertyFactory.textSize(11.5f),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true),
            ),
    )

    // 11. Unclustered Liveuamap-style tactical incident icons
    style.addLayer(
        CircleLayer(LYR_EVENTS_HALO, SRC_EVENTS)
            .withFilter(Expression.all(Expression.not(Expression.has("point_count")), Expression.eq(Expression.get("fresh"), Expression.literal(1))))
            .withProperties(
                PropertyFactory.circleRadius(18f),
                PropertyFactory.circleColor(Expression.toColor(Expression.get("color"))),
                PropertyFactory.circleOpacity(0.32f),
            ),
    )
    style.addLayer(
        SymbolLayer(LYR_EVENTS_SYMBOL, SRC_EVENTS)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.iconImage(Expression.get("icon")),
                PropertyFactory.iconSize(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(3, 0.42f), Expression.stop(8, 0.62f)),
                ),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
            ),
    )
    style.addLayer(
        SymbolLayer(LYR_EVENTS_BADGE, SRC_EVENTS)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.textField(Expression.get("badge")),
                PropertyFactory.textSize(9.5f),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textHaloColor(Color.parseColor("#000000")),
                PropertyFactory.textHaloWidth(1.4f),
                PropertyFactory.textOffset(arrayOf(0f, 1.9f)),
            ),
    )
}

private fun recreateEventsSource(style: Style, geojson: String, clusterEnabled: Boolean) {
    val ids = listOf(LYR_CLUSTER_HALO, LYR_CLUSTER_CIRCLE, LYR_CLUSTER_COUNT, LYR_EVENTS_HALO, LYR_EVENTS_SYMBOL, LYR_EVENTS_BADGE)
    val saved = ids.mapNotNull { style.getLayer(it) }
    saved.forEach { style.removeLayer(it) }
    style.removeSource(SRC_EVENTS)
    val opts = GeoJsonOptions().withCluster(clusterEnabled).withClusterRadius(46).withClusterMaxZoom(8)
    style.addSource(GeoJsonSource(SRC_EVENTS, geojson, opts))
    saved.forEach { style.addLayer(it) }
}

private fun upsertPlainSource(style: Style, id: String, geojson: String) {
    val existing = style.getSourceAs<GeoJsonSource>(id)
    if (existing == null) style.addSource(GeoJsonSource(id, geojson)) else existing.setGeoJson(geojson)
}

private fun upsertEventsSource(style: Style, geojson: String, clusterEnabled: Boolean) {
    val existing = style.getSourceAs<GeoJsonSource>(SRC_EVENTS)
    if (existing == null) {
        val opts = GeoJsonOptions().withCluster(clusterEnabled).withClusterRadius(46).withClusterMaxZoom(8)
        style.addSource(GeoJsonSource(SRC_EVENTS, geojson, opts))
    } else {
        existing.setGeoJson(geojson)
    }
}

private fun applyVisibility(
    style: Style,
    showTerritory: Boolean,
    showUnits: Boolean,
    showAttacks: Boolean,
    showEvents: Boolean,
    showHeatmap: Boolean,
    clusterEnabled: Boolean,
) {
    val terr = if (showTerritory) Property.VISIBLE else Property.NONE
    val atk = if (showTerritory && showAttacks) Property.VISIBLE else Property.NONE
    val unit = if (showUnits) Property.VISIBLE else Property.NONE
    val ev = if (showEvents) Property.VISIBLE else Property.NONE
    val cl = if (showEvents && clusterEnabled) Property.VISIBLE else Property.NONE
    val hm = if (showHeatmap) Property.VISIBLE else Property.NONE

    listOf(LYR_THEATERS_LINE, LYR_OCCUPIED_FILL, LYR_OCCUPIED_LINE, LYR_LIBERATED_FILL, LYR_LIBERATED_LINE, LYR_CONTESTED_FILL, LYR_CONTESTED_LINE, LYR_CHANGED_LINE)
        .forEach { style.getLayer(it)?.setProperties(PropertyFactory.visibility(terr)) }
    listOf(LYR_ATTACKS_FILL, LYR_ATTACKS_LINE).forEach { style.getLayer(it)?.setProperties(PropertyFactory.visibility(atk)) }
    style.getLayer(LYR_UNITS_SYMBOL)?.setProperties(PropertyFactory.visibility(unit))
    listOf(LYR_CLUSTER_HALO, LYR_CLUSTER_CIRCLE, LYR_CLUSTER_COUNT).forEach { style.getLayer(it)?.setProperties(PropertyFactory.visibility(cl)) }
    listOf(LYR_EVENTS_HALO, LYR_EVENTS_SYMBOL, LYR_EVENTS_BADGE).forEach { style.getLayer(it)?.setProperties(PropertyFactory.visibility(ev)) }
    style.getLayer(LYR_HEATMAP)?.setProperties(PropertyFactory.visibility(hm))
}
