package nl.newsfeed.app.ui.map

import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import nl.newsfeed.app.map.Geodesic
import nl.newsfeed.app.map.MapEvent
import nl.newsfeed.app.map.MapRegion
import nl.newsfeed.app.map.MapStyleId
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

@Composable
fun MapLibreView(
    style: MapStyleId,
    region: MapRegion,
    territoryGeoJson: String?,
    events: List<MapEvent>,
    showTerritory: Boolean,
    showEvents: Boolean,
    selectedEvent: MapEvent?,
    rangeRingsKm: List<Int>,
    onEventClick: (MapEvent) -> Unit,
    onTerritoryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember { MapView(context) }
    val holder = remember { MapHolder() }

    DisposableEffect(lifecycle, mapView) {
        mapView.onCreate(null)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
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

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.getMapAsync { map ->
                holder.map = map
                val applyData = {
                    renderLayers(
                        map = map,
                        territoryGeoJson = territoryGeoJson,
                        events = events,
                        showTerritory = showTerritory,
                        showEvents = showEvents,
                        selectedEvent = selectedEvent,
                        rangeRingsKm = rangeRingsKm,
                    )
                }
                if (holder.styleId != style) {
                    holder.styleId = style
                    map.setStyle(Style.Builder().fromUri(style.styleUri)) {
                        applyData()
                        map.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(LatLng(region.lat, region.lon), region.zoom),
                        )
                    }
                } else {
                    applyData()
                    if (holder.region != region) {
                        holder.region = region
                        map.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(LatLng(region.lat, region.lon), region.zoom),
                        )
                    }
                }
                if (!holder.clickAttached) {
                    holder.clickAttached = true
                    map.addOnMapClickListener { latLng ->
                        val screen = map.projection.toScreenLocation(latLng)
                        val features = map.queryRenderedFeatures(screen, "events-circle", "territory-fill")
                        val eventId = features.firstOrNull { it.hasProperty("eventId") }?.getStringProperty("eventId")
                        if (eventId != null) {
                            holder.events.firstOrNull { it.id == eventId }?.let(holder.onEventClick)
                            true
                        } else {
                            val name = features.firstOrNull { it.hasProperty("name") }?.getStringProperty("name")
                            if (!name.isNullOrBlank()) holder.onTerritoryClick(name)
                            name != null
                        }
                    }
                }
                holder.events = events
                holder.onEventClick = onEventClick
                holder.onTerritoryClick = onTerritoryClick
            }
        },
    )
}

private class MapHolder {
    var map: MapLibreMap? = null
    var styleId: MapStyleId? = null
    var region: MapRegion? = null
    var clickAttached: Boolean = false
    var events: List<MapEvent> = emptyList()
    var onEventClick: (MapEvent) -> Unit = {}
    var onTerritoryClick: (String) -> Unit = {}
    var lastRenderKey: String? = null
}

private fun renderLayers(
    map: MapLibreMap,
    territoryGeoJson: String?,
    events: List<MapEvent>,
    showTerritory: Boolean,
    showEvents: Boolean,
    selectedEvent: MapEvent?,
    rangeRingsKm: List<Int>,
) {
    val style = map.style ?: return
    upsertSource(style, "territory", territoryGeoJson ?: emptyCollection())
    upsertSource(style, "events", eventsToGeoJson(events))
    upsertSource(style, "rings", ringsToGeoJson(selectedEvent, rangeRingsKm))

    if (style.getLayer("territory-fill") == null) {
        style.addLayer(
            FillLayer("territory-fill", "territory").withProperties(
                PropertyFactory.fillColor(Expression.toColor(Expression.get("fill"))),
                PropertyFactory.fillOpacity(0.35f),
            ),
        )
        style.addLayer(
            LineLayer("territory-line", "territory").withProperties(
                PropertyFactory.lineColor(Color.parseColor("#F4C15D")),
                PropertyFactory.lineWidth(1.4f),
            ),
        )
        style.addLayer(
            CircleLayer("events-circle", "events").withProperties(
                PropertyFactory.circleRadius(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.get("fresh"),
                        Expression.stop(0, 6f),
                        Expression.stop(1, 9f),
                    ),
                ),
                PropertyFactory.circleColor(Expression.toColor(Expression.get("color"))),
                PropertyFactory.circleStrokeColor(Color.WHITE),
                PropertyFactory.circleStrokeWidth(1.2f),
            ),
        )
        style.addLayer(
            SymbolLayer("events-count", "events").withProperties(
                PropertyFactory.textField(Expression.get("badge")),
                PropertyFactory.textSize(10f),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textOffset(arrayOf(0f, 1.2f)),
            ),
        )
        style.addLayer(
            LineLayer("rings-line", "rings").withProperties(
                PropertyFactory.lineColor(Color.parseColor("#80DEEA")),
                PropertyFactory.lineWidth(1.6f),
                PropertyFactory.lineDasharray(arrayOf(2f, 2f)),
            ),
        )
    }
    style.getLayer("territory-fill")?.setProperties(PropertyFactory.visibility(if (showTerritory) "visible" else "none"))
    style.getLayer("territory-line")?.setProperties(PropertyFactory.visibility(if (showTerritory) "visible" else "none"))
    style.getLayer("events-circle")?.setProperties(PropertyFactory.visibility(if (showEvents) "visible" else "none"))
    style.getLayer("events-count")?.setProperties(PropertyFactory.visibility(if (showEvents) "visible" else "none"))
}

private fun upsertSource(style: Style, id: String, geojson: String) {
    val existing = style.getSourceAs<GeoJsonSource>(id)
    if (existing == null) {
        style.addSource(GeoJsonSource(id, geojson))
    } else {
        existing.setGeoJson(geojson)
    }
}

private fun eventsToGeoJson(events: List<MapEvent>): String {
    val now = System.currentTimeMillis()
    val features = JSONArray()
    events.forEach { event ->
        val fresh = if ((event.publishedAtMillis ?: 0L) > now - 2 * 60 * 60 * 1000L) 1 else 0
        features.put(
            JSONObject()
                .put("type", "Feature")
                .put(
                    "properties",
                    JSONObject()
                        .put("eventId", event.id)
                        .put("name", event.title)
                        .put("badge", if (event.corroborationCount > 1) "✓${event.corroborationCount}" else "")
                        .put("fresh", fresh)
                        .put("color", colorFor(event)),
                )
                .put(
                    "geometry",
                    JSONObject()
                        .put("type", "Point")
                        .put("coordinates", JSONArray().put(event.lon).put(event.lat)),
                ),
        )
    }
    return JSONObject().put("type", "FeatureCollection").put("features", features).toString()
}

private fun ringsToGeoJson(event: MapEvent?, rings: List<Int>): String {
    if (event == null || rings.isEmpty()) return emptyCollection()
    val features = JSONArray()
    rings.forEach { km ->
        val coords = JSONArray()
        Geodesic.circlePolygon(event.lat, event.lon, km.toDouble()).forEach { (lat, lon) ->
            coords.put(JSONArray().put(lon).put(lat))
        }
        features.put(
            JSONObject()
                .put("type", "Feature")
                .put("properties", JSONObject().put("km", km))
                .put("geometry", JSONObject().put("type", "LineString").put("coordinates", coords)),
        )
    }
    return JSONObject().put("type", "FeatureCollection").put("features", features).toString()
}

private fun colorFor(event: MapEvent): String = when (event.type.name) {
    "AIRSTRIKE" -> "#FF5252"
    "SHELLING" -> "#FF8A65"
    "FRONTLINE" -> "#FFD54F"
    "MARITIME" -> "#4FC3F7"
    "DIPLOMACY" -> "#81C784"
    "HUMANITARIAN" -> "#CE93D8"
    else -> "#90CAF9"
}

private fun emptyCollection() = """{"type":"FeatureCollection","features":[]}"""
