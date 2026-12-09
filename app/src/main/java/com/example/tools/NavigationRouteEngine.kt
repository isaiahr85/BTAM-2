package com.example.tools

import com.example.model.RouteLeg
import com.example.model.UserWaypoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object NavigationRouteEngine {
  private const val EARTH_RADIUS_NM = 3440.065

  fun haversineDistanceNm(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double,
  ): Double {
    val dLat = (lat2 - lat1) * PI / 180.0
    val dLon = (lon2 - lon1) * PI / 180.0
    val rLat1 = lat1 * PI / 180.0
    val rLat2 = lat2 * PI / 180.0

    val a = sin(dLat / 2) * sin(dLat / 2) +
      cos(rLat1) * cos(rLat2) * sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
    return EARTH_RADIUS_NM * c
  }

  fun initialBearingDeg(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double,
  ): Double {
    val rLat1 = lat1 * PI / 180.0
    val rLat2 = lat2 * PI / 180.0
    val dLon = (lon2 - lon1) * PI / 180.0
    val y = sin(dLon) * cos(rLat2)
    val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLon)
    return ((atan2(y, x) * 180.0 / PI) + 360.0) % 360.0
  }

  fun computeLegs(
    waypoints: List<UserWaypoint>,
    cruiseSpeedKnots: Double = 90.0,
  ): List<RouteLeg> {
    if (waypoints.size < 2) return emptyList()
    val speed = cruiseSpeedKnots.coerceAtLeast(10.0)
    return waypoints.zipWithNext { a, b ->
      val dist = haversineDistanceNm(a.latitude, a.longitude, b.latitude, b.longitude)
      val bearing = initialBearingDeg(a.latitude, a.longitude, b.latitude, b.longitude)
      val eteMinutes = (dist / speed) * 60.0
      RouteLeg(
        fromLabel = a.label,
        toLabel = b.label,
        distanceNm = dist,
        bearingDeg = bearing,
        estimatedMinutes = eteMinutes,
      )
    }
  }
}
