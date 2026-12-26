package nl.newsfeed.app.map

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object Geodesic {
    private const val EARTH_RADIUS_KM = 6371.0

    fun destination(lat: Double, lon: Double, bearingDeg: Double, distanceKm: Double): Pair<Double, Double> {
        val angular = distanceKm / EARTH_RADIUS_KM
        val bearing = Math.toRadians(bearingDeg)
        val lat1 = Math.toRadians(lat)
        val lon1 = Math.toRadians(lon)
        val lat2 = asin(sin(lat1) * cos(angular) + cos(lat1) * sin(angular) * cos(bearing))
        val lon2 = lon1 + atan2(
            sin(bearing) * sin(angular) * cos(lat1),
            cos(angular) - sin(lat1) * sin(lat2),
        )
        return Math.toDegrees(lat2) to ((Math.toDegrees(lon2) + 540) % 360) - 180
    }

    fun circlePolygon(lat: Double, lon: Double, radiusKm: Double, steps: Int = 72): List<Pair<Double, Double>> {
        val points = (0 until steps).map { i ->
            destination(lat, lon, i * (360.0 / steps), radiusKm)
        }
        return points + points.first()
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_KM * atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    }
}
