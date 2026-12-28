package nl.newsfeed.app.map

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToLong

data class GeoFeature(
    val id: String,
    val geometryType: String,
    val coordinatesJson: String,
    val name: String,
    val status: String,
    val fill: String,
    val source: String,
    val kind: String,
    val description: String = "",
    val areaKm2: Double = 0.0,
    val lat: Double? = null,
    val lon: Double? = null,
)

data class GeoCollection(
    val features: List<GeoFeature>,
    val source: String,
    val snapshotId: String?,
    val datetimeLabel: String?,
)

object GeoJsonParser {
    private const val EARTH_RADIUS_KM = 6371.0
    private val htmlTagRegex = Regex("<[^>]+>")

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
        if (features.isEmpty()) return """{"type":"FeatureCollection","features":[]}"""
        val sb = StringBuilder(features.size * 256)
        sb.append("""{"type":"FeatureCollection","features":[""")
        features.forEachIndexed { index, feature ->
            if (index > 0) sb.append(',')
            sb.append("""{"type":"Feature","properties":{""")
            sb.append("\"id\":").append(JSONObject.quote(feature.id))
            sb.append(",\"name\":").append(JSONObject.quote(feature.name))
            sb.append(",\"status\":").append(JSONObject.quote(feature.status))
            sb.append(",\"fill\":").append(JSONObject.quote(feature.fill))
            sb.append(",\"source\":").append(JSONObject.quote(feature.source))
            sb.append(",\"kind\":").append(JSONObject.quote(feature.kind))
            if (feature.kind == "corridor-label") {
                sb.append(",\"label\":").append(JSONObject.quote(feature.name))
            }
            if (feature.description.isNotBlank()) {
                sb.append(",\"description\":").append(JSONObject.quote(feature.description))
            }
            sb.append("},\"geometry\":{\"type\":").append(JSONObject.quote(feature.geometryType))
            sb.append(",\"coordinates\":").append(feature.coordinatesJson).append("}}")
        }
        sb.append("]}")
        return sb.toString()
    }

    private fun parseFeatures(array: JSONArray, defaultSource: String): List<GeoFeature> {
        val out = ArrayList<GeoFeature>(array.length())
        for (i in 0 until array.length()) {
            val feature = array.optJSONObject(i) ?: continue
            val geometry = feature.optJSONObject("geometry") ?: continue
            val type = geometry.optString("type")
            if (type.isBlank()) continue
            val rawCoords = geometry.optJSONArray("coordinates") ?: continue
            val props = feature.optJSONObject("properties") ?: JSONObject()

            val rawName = props.optString("nameRaw").ifBlank { props.optString("name") }
            val cleanName = cleanDeepStateLabel(rawName)
            val source = props.optString("source").ifBlank { defaultSource }
            val kind = props.optString("kind").ifBlank {
                when {
                    type == "Point" -> "unit"
                    else -> "territory"
                }
            }
            val status = props.optString("status").ifBlank {
                if (kind == "theater-boundary") "theater" else inferStatus(rawName, type)
            }

            // Strip redundant 3D z-coordinate and round to 5 decimals (~1.1m) for fast GPU uploads.
            val strippedCoords = stripZAndRound(rawCoords)
            val coordsJson = strippedCoords.toString()
            val areaKm2 = if (kind != "theater-boundary") estimateAreaKm2(type, strippedCoords) else 0.0
            val pointLat = if (type == "Point" && strippedCoords.length() >= 2) strippedCoords.optDouble(1) else null
            val pointLon = if (type == "Point" && strippedCoords.length() >= 2) strippedCoords.optDouble(0) else null

            val id = props.optString("id").ifBlank {
                "${type}-${status}-${cleanName.hashCode()}-${coordsJson.hashCode()}"
            }
            val rawDesc = props.optString("description")
            val cleanDesc = cleanDeepStateDescription(rawDesc)

            out += GeoFeature(
                id = id,
                geometryType = type,
                coordinatesJson = coordsJson,
                name = cleanName.ifBlank { props.optString("name") },
                status = status,
                fill = colorFor(status),
                source = source,
                kind = kind,
                description = cleanDesc,
                areaKm2 = areaKm2,
                lat = pointLat,
                lon = pointLon,
            )
        }
        return out
    }

    /** Extracts the readable English/Dutch portion from DeepStateMap "UK /// EN /// geoJSON.key" labels. */
    fun cleanDeepStateLabel(raw: String): String {
        if (raw.isBlank()) return ""
        val parts = raw.replace('\u00A0', ' ').split("///").map { it.trim() }.filter { it.isNotBlank() }
        val chosen = when {
            parts.size >= 2 && !parts[1].startsWith("geoJSON.") -> parts[1]
            parts.isNotEmpty() -> parts[0]
            else -> raw
        }
        return when {
            chosen.equals("Occupied", ignoreCase = true) -> "Bezet gebied"
            chosen.equals("Liberated", ignoreCase = true) -> "Bevrijd gebied"
            chosen.startsWith("Liberated ", ignoreCase = true) -> "Bevrijd " + chosen.removePrefix("Liberated ").trim()
            chosen.equals("Unknown status", ignoreCase = true) -> "Betwiste zone"
            chosen.equals("Direction of attack", ignoreCase = true) -> "Aanvalsrichting"
            chosen.equals("Occupied Crimea", ignoreCase = true) -> "Bezette Krim"
            chosen.equals("CADR and CALR", ignoreCase = true) -> "ORDLO (bezet sinds 2014)"
            chosen.equals("Transnistria", ignoreCase = true) -> "Transnistrië (separatistisch)"
            else -> chosen.replace(htmlTagRegex, " ").trim()
        }
    }

    private fun cleanDeepStateDescription(raw: String): String {
        if (raw.isBlank()) return ""
        val noBr = raw.replace("<br>", "\n", ignoreCase = true)
        val sections = noBr.split("///").map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("geoJSON.") }
        val chosen = if (sections.size >= 2) sections[1] else sections.firstOrNull().orEmpty()
        return chosen
            .replace(htmlTagRegex, " ")
            .replace(Regex("\\{[^}]*\\}"), "")
            .replace(Regex("[ \\t]+"), " ")
            .trim()
            .take(400)
    }

    fun inferStatus(name: String, geometryType: String = "Polygon"): String {
        if (geometryType == "Point") return "unit"
        val low = name.lowercase()
        return when {
            "direction of attack" in low || "напрямок" in low || "attack_direction" in low -> "attack"
            "liberated" in low || "звільнено" in low || "dismissed" in low -> "liberated"
            "unknown" in low || "невідомий" in low || "contested" in low -> "unknown"
            "occupied" in low || "окуповано" in low || "окупований" in low ||
                "ordlo" in low || "ордло" in low || "cadr" in low || "calr" in low ||
                "crimea" in low || "крим" in low || "transnistria" in low || "придністров" in low ||
                "tskhinvali" in low || "цхінваль" in low || "tuzla" in low || "тузла" in low -> "occupied"
            else -> "occupied"
        }
    }

    fun colorFor(status: String): String = when (status) {
        "occupied" -> "#DC2626"
        "liberated" -> "#10B981"
        "unknown" -> "#94A3B8"
        "attack" -> "#FF3B30"
        "changed" -> "#FACC15"
        "unit" -> "#F97316"
        else -> "#64748B"
    }

    private fun stripZAndRound(array: JSONArray): JSONArray {
        val len = array.length()
        if (len == 0) return array
        val first = array.opt(0)
        if (first is Number && len >= 2) {
            val out = JSONArray()
            val lon = ((array.optDouble(0) * 100_000.0).roundToLong()) / 100_000.0
            val lat = ((array.optDouble(1) * 100_000.0).roundToLong()) / 100_000.0
            out.put(lon)
            out.put(lat)
            return out
        }
        val out = JSONArray()
        for (i in 0 until len) {
            val child = array.optJSONArray(i) ?: continue
            out.put(stripZAndRound(child))
        }
        return out
    }

    /** Fast equirectangular spherical shoelace area approximation in km². */
    private fun estimateAreaKm2(type: String, coords: JSONArray): Double {
        return try {
            when (type) {
                "Polygon" -> polygonAreaKm2(coords)
                "MultiPolygon" -> {
                    var total = 0.0
                    for (i in 0 until coords.length()) {
                        coords.optJSONArray(i)?.let { total += polygonAreaKm2(it) }
                    }
                    total
                }
                else -> 0.0
            }
        } catch (_: Exception) {
            0.0
        }
    }

    private fun polygonAreaKm2(rings: JSONArray): Double {
        if (rings.length() == 0) return 0.0
        val outer = ringAreaKm2(rings.optJSONArray(0) ?: return 0.0)
        var holes = 0.0
        for (i in 1 until rings.length()) {
            rings.optJSONArray(i)?.let { holes += ringAreaKm2(it) }
        }
        return (outer - holes).coerceAtLeast(0.0)
    }

    private fun ringAreaKm2(ring: JSONArray): Double {
        val n = ring.length()
        if (n < 3) return 0.0
        var latSum = 0.0
        for (i in 0 until n) {
            latSum += ring.optJSONArray(i)?.optDouble(1) ?: 0.0
        }
        val avgLatRad = Math.toRadians(latSum / n)
        val kx = EARTH_RADIUS_KM * cos(avgLatRad) * (Math.PI / 180.0)
        val ky = EARTH_RADIUS_KM * (Math.PI / 180.0)

        var area = 0.0
        for (i in 0 until n - 1) {
            val p1 = ring.optJSONArray(i) ?: continue
            val p2 = ring.optJSONArray(i + 1) ?: continue
            val x1 = p1.optDouble(0) * kx
            val y1 = p1.optDouble(1) * ky
            val x2 = p2.optDouble(0) * kx
            val y2 = p2.optDouble(1) * ky
            area += (x1 * y2) - (x2 * y1)
        }
        return abs(area) * 0.5
    }
}
