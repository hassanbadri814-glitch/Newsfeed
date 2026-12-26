package nl.newsfeed.app.map

import org.json.JSONArray
import org.json.JSONObject

data class GeoFeature(
    val id: String,
    val geometryType: String,
    val coordinatesJson: String,
    val name: String,
    val status: String,
    val fill: String,
    val source: String,
    val kind: String,
)

data class GeoCollection(
    val features: List<GeoFeature>,
    val source: String,
    val snapshotId: String?,
    val datetimeLabel: String?,
)

object GeoJsonParser {
    fun parseDeepState(raw: String): GeoCollection {
        val root = JSONObject(raw)
        val map = root.optJSONObject("map") ?: root
        val features = parseFeatures(map.optJSONArray("features") ?: JSONArray(), "DeepStateMap")
        return GeoCollection(
            features = features,
            source = "DeepStateMap",
            snapshotId = root.opt("id")?.toString(),
            datetimeLabel = root.optString("datetime").ifBlank { null },
        )
    }

    fun parseFeatureCollection(raw: String, defaultSource: String): GeoCollection {
        val root = JSONObject(raw)
        val props = root.optJSONObject("properties")
        return GeoCollection(
            features = parseFeatures(root.optJSONArray("features") ?: JSONArray(), defaultSource),
            source = props?.optString("source")?.ifBlank { defaultSource } ?: defaultSource,
            snapshotId = props?.opt("snapshotId")?.toString(),
            datetimeLabel = props?.optString("datetime")?.ifBlank { null },
        )
    }

    fun toFeatureCollection(features: List<GeoFeature>): String {
        val array = JSONArray()
        features.forEach { feature ->
            array.put(
                JSONObject()
                    .put("type", "Feature")
                    .put(
                        "properties",
                        JSONObject()
                            .put("id", feature.id)
                            .put("name", feature.name)
                            .put("status", feature.status)
                            .put("fill", feature.fill)
                            .put("source", feature.source)
                            .put("kind", feature.kind),
                    )
                    .put(
                        "geometry",
                        JSONObject()
                            .put("type", feature.geometryType)
                            .put("coordinates", JSONArray(feature.coordinatesJson)),
                    ),
            )
        }
        return JSONObject().put("type", "FeatureCollection").put("features", array).toString()
    }

    private fun parseFeatures(array: JSONArray, defaultSource: String): List<GeoFeature> {
        val out = mutableListOf<GeoFeature>()
        for (i in 0 until array.length()) {
            val feature = array.optJSONObject(i) ?: continue
            val geometry = feature.optJSONObject("geometry") ?: continue
            val type = geometry.optString("type")
            if (type.isBlank()) continue
            val props = feature.optJSONObject("properties") ?: JSONObject()
            val rawName = props.optString("nameRaw").ifBlank { props.optString("name") }
            val status = props.optString("status").ifBlank { inferStatus(rawName) }
            val coords = geometry.opt("coordinates")?.toString() ?: continue
            val id = props.optString("id").ifBlank {
                "${type}-${rawName.hashCode()}-${coords.hashCode()}"
            }
            out += GeoFeature(
                id = id,
                geometryType = type,
                coordinatesJson = coords,
                name = props.optString("name").ifBlank { rawName },
                status = status,
                fill = props.optString("fill").ifBlank { colorFor(status) },
                source = props.optString("source").ifBlank { defaultSource },
                kind = props.optString("kind").ifBlank { if (type == "Point") "event" else "territory" },
            )
        }
        return out
    }

    fun inferStatus(name: String): String {
        val low = name.lowercase()
        return when {
            "occupied" in low || "окуповано" in low -> "occupied"
            "liberated" in low || "звільнено" in low -> "liberated"
            "unknown" in low || "невідомий" in low -> "unknown"
            "direction of attack" in low || "напрямок" in low -> "attack"
            else -> "territory"
        }
    }

    fun colorFor(status: String): String = when (status) {
        "occupied" -> "#a52714"
        "liberated" -> "#0f9d58"
        "unknown" -> "#bcaaa4"
        "attack" -> "#ff5252"
        "changed" -> "#ffd54f"
        else -> "#5c6bc0"
    }
}
