package nl.newsfeed.app.ui.map

import android.graphics.Color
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
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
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
    cameraResetToken: Int,
    tilt3d: Boolean,
    territoryKey: String,
    territoryGeoJson: String,
    eventsGeoJson: String,
    eventsRenderKey: Int,
    ringsGeoJson: String,
    ringsRenderKey: Int,
    events: List<MapEvent>,
    showTerritory: Boolean,
    showEvents: Boolean,
    showHeatmap: Boolean,
    clusterEnabled: Boolean,
    onEventClick: (MapEvent) -> Unit,
    onTerritoryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // Lazy-init native MapLibre library only when the Map tab is actually rendered.
    val mapView = remember {
        (context.applicationContext as? NewsApp)?.ensureMapLibreInitialized()
        MapView(context)
    }
    val holder = remember { MapHolder() }

    // Keep MapView alive across tab switches while pausing/resuming GL rendering cleanly.
    LaunchedEffect(isVisible) {
        if (isVisible) {
            mapView.onStart()
            mapView.onResume()
        } else {
            mapView.onPause()
            mapView.onStop()
        }
    }

    DisposableEffect(lifecycle, mapView) {
        mapView.onCreate(null)
        val observer = LifecycleEventObserver { _, event ->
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
            mapView.onDestroy()
        }
    }

    holder.visible = isVisible
    holder.events = events
    holder.onEventClick = onEventClick
    holder.onTerritoryClick = onTerritoryClick

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.getMapAsync { map ->
                holder.map = map
                map.uiSettings.apply {
                    isAttributionEnabled = true
                    isLogoEnabled = false
                    isCompassEnabled = true
                    isRotateGesturesEnabled = true
                    isTiltGesturesEnabled = true
                }

                val targetTilt = if (tilt3d) 48.0 else 0.0

                val syncAllLayers = { loadedStyle: Style, forceRebind: Boolean ->
                    ensureLayers(loadedStyle, clusterEnabled)

                    if (forceRebind || holder.territoryKey != territoryKey) {
                        holder.territoryKey = territoryKey
                        upsertPlainSource(loadedStyle, SOURCE_TERRITORY, territoryGeoJson)
                    }
                    if (forceRebind || holder.eventsKey != eventsRenderKey) {
                        holder.eventsKey = eventsRenderKey
                        upsertEventsSource(loadedStyle, eventsGeoJson, clusterEnabled)
                        upsertPlainSource(loadedStyle, SOURCE_HEATMAP, eventsGeoJson)
                    }
                    if (forceRebind || holder.ringsKey != ringsRenderKey) {
                        holder.ringsKey = ringsRenderKey
                        upsertPlainSource(loadedStyle, SOURCE_RINGS, ringsGeoJson)
                    }

                    val visKey = Triple(showTerritory, showEvents, showHeatmap)
                    if (forceRebind || holder.visibilityKey != visKey) {
                        holder.visibilityKey = visKey
                        applyVisibility(loadedStyle, showTerritory, showEvents, showHeatmap, clusterEnabled)
                    }
                }

                val styleChanged = holder.styleId != style
                val clusterChanged = holder.clusterEnabled != clusterEnabled

                if (styleChanged) {
                    holder.styleId = style
                    holder.clusterEnabled = clusterEnabled
                    holder.region = region
                    holder.resetToken = cameraResetToken
                    holder.tilt3d = tilt3d
                    map.setStyle(Style.Builder().fromUri(style.styleUri)) { loadedStyle ->
                        syncAllLayers(loadedStyle, true)
                        map.animateCamera(
                            CameraUpdateFactory.newCameraPosition(
                                CameraPosition.Builder()
                                    .target(LatLng(region.lat, region.lon))
                                    .zoom(region.zoom)
                                    .tilt(targetTilt)
                                    .bearing(0.0)
                                    .build(),
                            ),
                            650,
                        )
                    }
                } else {
                    val loadedStyle = map.style
                    if (loadedStyle != null) {
                        if (clusterChanged) {
                            holder.clusterEnabled = clusterEnabled
                            recreateEventsSource(loadedStyle, eventsGeoJson, clusterEnabled)
                            applyVisibility(loadedStyle, showTerritory, showEvents, showHeatmap, clusterEnabled)
                        } else {
                            syncAllLayers(loadedStyle, false)
                        }
                    }

                    if (holder.region != region || holder.resetToken != cameraResetToken || holder.tilt3d != tilt3d) {
                        val isOnlyTilt = holder.region == region && holder.resetToken == cameraResetToken
                        holder.region = region
                        holder.resetToken = cameraResetToken
                        holder.tilt3d = tilt3d
                        val builder = if (isOnlyTilt) {
                            CameraPosition.Builder(map.cameraPosition).tilt(targetTilt)
                        } else {
                            CameraPosition.Builder()
                                .target(LatLng(region.lat, region.lon))
                                .zoom(region.zoom)
                                .tilt(targetTilt)
                                .bearing(0.0)
                        }
                        map.animateCamera(CameraUpdateFactory.newCameraPosition(builder.build()), if (isOnlyTilt) 400 else 650)
                    }
                }

                if (!holder.clickAttached) {
                    holder.clickAttached = true
                    map.addOnMapClickListener { latLng ->
                        val screen = map.projection.toScreenLocation(latLng)
                        // 1. Cluster tap → smooth zoom into cluster expansion level
                        val clusterFeatures = map.queryRenderedFeatures(screen, LAYER_CLUSTER_CIRCLE)
                        val clusterFeature = clusterFeatures.firstOrNull()
                        if (clusterFeature != null) {
                            val source = map.style?.getSourceAs<GeoJsonSource>(SOURCE_EVENTS)
                            val expansion = source?.getClusterExpansionZoom(clusterFeature)?.toDouble()
                                ?: (map.cameraPosition.zoom + 2.0)
                            map.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(latLng, expansion.coerceAtMost(14.0)),
                                450,
                            )
                            return@addOnMapClickListener true
                        }
                        // 2. Event marker tap
                        val eventFeatures = map.queryRenderedFeatures(screen, LAYER_EVENTS_CIRCLE)
                        val eventId = eventFeatures.firstOrNull { it.hasProperty("eventId") }?.getStringProperty("eventId")
                        if (eventId != null) {
                            holder.events.firstOrNull { it.id == eventId }?.let(holder.onEventClick)
                            return@addOnMapClickListener true
                        }
                        // 3. Territory polygon tap
                        val terrFeatures = map.queryRenderedFeatures(screen, LAYER_TERRITORY_FILL)
                        val name = terrFeatures.firstOrNull { it.hasProperty("name") }?.getStringProperty("name")
                        if (!name.isNullOrBlank()) {
                            holder.onTerritoryClick(name)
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
    var map: MapLibreMap? = null
    var visible: Boolean = false
    var styleId: MapStyleId? = null
    var region: MapRegion? = null
    var resetToken: Int = -1
    var tilt3d: Boolean = false
    var clusterEnabled: Boolean = true
    var territoryKey: String? = null
    var eventsKey: Int = Int.MIN_VALUE
    var ringsKey: Int = Int.MIN_VALUE
    var visibilityKey: Triple<Boolean, Boolean, Boolean>? = null
    var clickAttached: Boolean = false
    var events: List<MapEvent> = emptyList()
    var onEventClick: (MapEvent) -> Unit = {}
    var onTerritoryClick: (String) -> Unit = {}
}

private const val SOURCE_TERRITORY = "territory"
private const val SOURCE_EVENTS = "events"
private const val SOURCE_HEATMAP = "events-heat"
private const val SOURCE_RINGS = "rings"

private const val LAYER_TERRITORY_FILL = "territory-fill"
private const val LAYER_TERRITORY_LINE = "territory-line"
private const val LAYER_TERRITORY_DIFF = "territory-diff-outline"
private const val LAYER_HEATMAP = "events-heatmap"
private const val LAYER_EVENTS_HALO = "events-halo"
private const val LAYER_EVENTS_CIRCLE = "events-circle"
private const val LAYER_EVENTS_BADGE = "events-badge"
private const val LAYER_CLUSTER_HALO = "clusters-halo"
private const val LAYER_CLUSTER_CIRCLE = "clusters-circle"
private const val LAYER_CLUSTER_COUNT = "clusters-count"
private const val LAYER_RINGS_LINE = "rings-line"
private const val LAYER_RINGS_LABEL = "rings-label"

private fun ensureLayers(style: Style, clusterEnabled: Boolean) {
    if (style.getSource(SOURCE_TERRITORY) == null) {
        style.addSource(GeoJsonSource(SOURCE_TERRITORY, MapRepository.EMPTY_COLLECTION))
    }
    if (style.getSource(SOURCE_HEATMAP) == null) {
        style.addSource(GeoJsonSource(SOURCE_HEATMAP, MapRepository.EMPTY_COLLECTION))
    }
    if (style.getSource(SOURCE_EVENTS) == null) {
        val opts = GeoJsonOptions()
            .withCluster(clusterEnabled)
            .withClusterRadius(48)
            .withClusterMaxZoom(9)
        style.addSource(GeoJsonSource(SOURCE_EVENTS, MapRepository.EMPTY_COLLECTION, opts))
    }
    if (style.getSource(SOURCE_RINGS) == null) {
        style.addSource(GeoJsonSource(SOURCE_RINGS, MapRepository.EMPTY_COLLECTION))
    }

    if (style.getLayer(LAYER_TERRITORY_FILL) != null) return

    // 1. Territory polygons + luminous diff outline for newly changed areas
    style.addLayer(
        FillLayer(LAYER_TERRITORY_FILL, SOURCE_TERRITORY).withProperties(
            PropertyFactory.fillColor(Expression.toColor(Expression.get("fill"))),
            PropertyFactory.fillOpacity(
                Expression.match(
                    Expression.get("status"),
                    Expression.literal(0.32f),
                    Expression.stop("changed", 0.48f),
                ),
            ),
        ),
    )
    style.addLayer(
        LineLayer(LAYER_TERRITORY_LINE, SOURCE_TERRITORY).withProperties(
            PropertyFactory.lineColor(Color.parseColor("#64748B")),
            PropertyFactory.lineOpacity(0.75f),
            PropertyFactory.lineWidth(1.1f),
        ),
    )
    style.addLayer(
        LineLayer(LAYER_TERRITORY_DIFF, SOURCE_TERRITORY)
            .withFilter(Expression.eq(Expression.get("status"), Expression.literal("changed")))
            .withProperties(
                PropertyFactory.lineColor(Color.parseColor("#F59E0B")),
                PropertyFactory.lineWidth(2.4f),
            ),
    )

    // 2. Heatmap intensity layer
    style.addLayer(
        HeatmapLayer(LAYER_HEATMAP, SOURCE_HEATMAP).withProperties(
            PropertyFactory.heatmapWeight(
                Expression.coalesce(Expression.get("weight"), Expression.literal(0.5)),
            ),
            PropertyFactory.heatmapIntensity(
                Expression.interpolate(
                    Expression.linear(), Expression.zoom(),
                    Expression.stop(1, 0.8f),
                    Expression.stop(8, 2.2f),
                ),
            ),
            PropertyFactory.heatmapColor(
                Expression.interpolate(
                    Expression.linear(), Expression.heatmapDensity(),
                    Expression.stop(0.0, Expression.rgba(56, 189, 248, 0.0)),
                    Expression.stop(0.25, Expression.rgba(56, 189, 248, 0.45)),
                    Expression.stop(0.55, Expression.rgba(245, 158, 11, 0.70)),
                    Expression.stop(0.85, Expression.rgba(251, 113, 133, 0.86)),
                    Expression.stop(1.0, Expression.rgba(255, 82, 82, 0.96)),
                ),
            ),
            PropertyFactory.heatmapRadius(
                Expression.interpolate(
                    Expression.linear(), Expression.zoom(),
                    Expression.stop(1, 18f),
                    Expression.stop(8, 36f),
                ),
            ),
            PropertyFactory.heatmapOpacity(0.72f),
            PropertyFactory.visibility(Property.NONE),
        ),
    )

    // 3. Geodesic range rings + distance labels
    style.addLayer(
        LineLayer(LAYER_RINGS_LINE, SOURCE_RINGS)
            .withFilter(Expression.has("label"))
            .withProperties(
                PropertyFactory.lineColor(Color.parseColor("#38BDF8")),
                PropertyFactory.lineWidth(1.8f),
                PropertyFactory.lineOpacity(0.9f),
                PropertyFactory.lineDasharray(arrayOf(3f, 2f)),
            ),
    )
    style.addLayer(
        SymbolLayer(LAYER_RINGS_LABEL, SOURCE_RINGS)
            .withFilter(Expression.has("ringLabel"))
            .withProperties(
                PropertyFactory.textField(Expression.get("ringLabel")),
                PropertyFactory.textSize(10f),
                PropertyFactory.textColor(Color.parseColor("#E0F2FE")),
                PropertyFactory.textHaloColor(Color.parseColor("#060B16")),
                PropertyFactory.textHaloWidth(1.4f),
                PropertyFactory.textOffset(arrayOf(0f, -0.9f)),
            ),
    )

    // 4. Native GPU cluster bubbles
    style.addLayer(
        CircleLayer(LAYER_CLUSTER_HALO, SOURCE_EVENTS)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.circleRadius(
                    Expression.step(
                        Expression.get("point_count"),
                        Expression.literal(21f),
                        Expression.stop(5, 25f),
                        Expression.stop(15, 30f),
                    ),
                ),
                PropertyFactory.circleColor(
                    Expression.step(
                        Expression.get("point_count"),
                        Expression.literal("#38BDF8"),
                        Expression.stop(5, "#F59E0B"),
                        Expression.stop(15, "#FB7185"),
                    ),
                ),
                PropertyFactory.circleOpacity(0.26f),
            ),
    )
    style.addLayer(
        CircleLayer(LAYER_CLUSTER_CIRCLE, SOURCE_EVENTS)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.circleRadius(
                    Expression.step(
                        Expression.get("point_count"),
                        Expression.literal(15f),
                        Expression.stop(5, 18f),
                        Expression.stop(15, 22f),
                    ),
                ),
                PropertyFactory.circleColor(
                    Expression.step(
                        Expression.get("point_count"),
                        Expression.literal("#0284C7"),
                        Expression.stop(5, "#D97706"),
                        Expression.stop(15, "#E11D48"),
                    ),
                ),
                PropertyFactory.circleStrokeColor(Color.WHITE),
                PropertyFactory.circleStrokeWidth(1.8f),
            ),
    )
    style.addLayer(
        SymbolLayer(LAYER_CLUSTER_COUNT, SOURCE_EVENTS)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.textField(Expression.toString(Expression.get("point_count_abbreviated"))),
                PropertyFactory.textSize(11f),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true),
            ),
    )

    // 5. Unclustered individual event markers + halo for fresh reports (<2h)
    style.addLayer(
        CircleLayer(LAYER_EVENTS_HALO, SOURCE_EVENTS)
            .withFilter(
                Expression.all(
                    Expression.not(Expression.has("point_count")),
                    Expression.eq(Expression.get("fresh"), Expression.literal(1)),
                ),
            )
            .withProperties(
                PropertyFactory.circleRadius(14f),
                PropertyFactory.circleColor(Expression.toColor(Expression.get("color"))),
                PropertyFactory.circleOpacity(0.28f),
            ),
    )
    style.addLayer(
        CircleLayer(LAYER_EVENTS_CIRCLE, SOURCE_EVENTS)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.circleRadius(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.get("fresh"),
                        Expression.stop(0, 6.5f),
                        Expression.stop(1, 8.5f),
                    ),
                ),
                PropertyFactory.circleColor(Expression.toColor(Expression.get("color"))),
                PropertyFactory.circleStrokeColor(Color.WHITE),
                PropertyFactory.circleStrokeWidth(1.5f),
            ),
    )
    style.addLayer(
        SymbolLayer(LAYER_EVENTS_BADGE, SOURCE_EVENTS)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.textField(Expression.get("badge")),
                PropertyFactory.textSize(9.5f),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textHaloColor(Color.parseColor("#060B16")),
                PropertyFactory.textHaloWidth(1.2f),
                PropertyFactory.textOffset(arrayOf(0f, 1.45f)),
            ),
    )
}

private fun recreateEventsSource(style: Style, geojson: String, clusterEnabled: Boolean) {
    val eventLayers = listOf(
        LAYER_CLUSTER_HALO, LAYER_CLUSTER_CIRCLE, LAYER_CLUSTER_COUNT,
        LAYER_EVENTS_HALO, LAYER_EVENTS_CIRCLE, LAYER_EVENTS_BADGE,
    )
    val savedLayers = eventLayers.mapNotNull { style.getLayer(it) }
    savedLayers.forEach { style.removeLayer(it) }
    style.removeSource(SOURCE_EVENTS)
    val opts = GeoJsonOptions()
        .withCluster(clusterEnabled)
        .withClusterRadius(48)
        .withClusterMaxZoom(9)
    style.addSource(GeoJsonSource(SOURCE_EVENTS, geojson, opts))
    savedLayers.forEach { style.addLayer(it) }
}

private fun upsertPlainSource(style: Style, id: String, geojson: String) {
    val existing = style.getSourceAs<GeoJsonSource>(id)
    if (existing == null) {
        style.addSource(GeoJsonSource(id, geojson))
    } else {
        existing.setGeoJson(geojson)
    }
}

private fun upsertEventsSource(style: Style, geojson: String, clusterEnabled: Boolean) {
    val existing = style.getSourceAs<GeoJsonSource>(SOURCE_EVENTS)
    if (existing == null) {
        val opts = GeoJsonOptions()
            .withCluster(clusterEnabled)
            .withClusterRadius(48)
            .withClusterMaxZoom(9)
        style.addSource(GeoJsonSource(SOURCE_EVENTS, geojson, opts))
    } else {
        existing.setGeoJson(geojson)
    }
}

private fun applyVisibility(
    style: Style,
    showTerritory: Boolean,
    showEvents: Boolean,
    showHeatmap: Boolean,
    clusterEnabled: Boolean,
) {
    val terrVis = if (showTerritory) Property.VISIBLE else Property.NONE
    val evVis = if (showEvents) Property.VISIBLE else Property.NONE
    val clVis = if (showEvents && clusterEnabled) Property.VISIBLE else Property.NONE
    val heatVis = if (showHeatmap) Property.VISIBLE else Property.NONE

    style.getLayer(LAYER_TERRITORY_FILL)?.setProperties(PropertyFactory.visibility(terrVis))
    style.getLayer(LAYER_TERRITORY_LINE)?.setProperties(PropertyFactory.visibility(terrVis))
    style.getLayer(LAYER_TERRITORY_DIFF)?.setProperties(PropertyFactory.visibility(terrVis))
    style.getLayer(LAYER_HEATMAP)?.setProperties(PropertyFactory.visibility(heatVis))
    style.getLayer(LAYER_CLUSTER_HALO)?.setProperties(PropertyFactory.visibility(clVis))
    style.getLayer(LAYER_CLUSTER_CIRCLE)?.setProperties(PropertyFactory.visibility(clVis))
    style.getLayer(LAYER_CLUSTER_COUNT)?.setProperties(PropertyFactory.visibility(clVis))
    style.getLayer(LAYER_EVENTS_HALO)?.setProperties(PropertyFactory.visibility(evVis))
    style.getLayer(LAYER_EVENTS_CIRCLE)?.setProperties(PropertyFactory.visibility(evVis))
    style.getLayer(LAYER_EVENTS_BADGE)?.setProperties(PropertyFactory.visibility(evVis))
}
