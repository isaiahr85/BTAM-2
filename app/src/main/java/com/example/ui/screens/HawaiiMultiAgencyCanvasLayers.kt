package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.model.AirportOperationalStatus
import com.example.model.CameraHealthStatus
import com.example.model.EmergencyOperationalNode
import com.example.model.EmergencyOverlayCategory
import com.example.model.GoAkamaiCameraNode
import com.example.model.GoAkamaiOverlayCategory
import com.example.model.HdotCorridorIncident
import com.example.model.HdotOverlayCategory
import com.example.model.IncidentSeverity
import com.example.model.MapViewportMath
import com.example.model.NwsAlertCategory
import com.example.model.NwsWeatherAlert
import com.example.model.TrafficColorScheme
import com.example.model.TrafficLayerConfig
import com.example.model.WeatherSymbolType
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Hit-tests GoAkamai & Hawaii corridor camera markers on the geospatial canvas.
 */
fun findNearestGoAkamaiCamera(
  tapX: Float,
  tapY: Float,
  cameras: List<GoAkamaiCameraNode>,
  centerLat: Double,
  centerLon: Double,
  zoomLevel: Float,
  rotationDeg: Float,
  widthPx: Float,
  heightPx: Float,
  maxRadiusPx: Float,
): GoAkamaiCameraNode? {
  if (cameras.isEmpty() || widthPx <= 0f || heightPx <= 0f) return null
  val pxPerDeg = MapViewportMath.pxPerDegree(zoomLevel, minOf(widthPx, heightPx)).toFloat()
  val cx = widthPx / 2f
  val cy = heightPx / 2f
  val rad = Math.toRadians(rotationDeg.toDouble())
  val cosR = cos(rad).toFloat()
  val sinR = sin(rad).toFloat()

  var best: GoAkamaiCameraNode? = null
  var bestDist = maxRadiusPx
  cameras.forEach { cam ->
    val dx = ((cam.longitude - centerLon) * cos(centerLat * Math.PI / 180.0) * pxPerDeg).toFloat()
    val dy = -((cam.latitude - centerLat) * pxPerDeg).toFloat()
    val sx = cx + dx * cosR - dy * sinR
    val sy = cy + dx * sinR + dy * cosR
    val dist = hypot(tapX - sx, tapY - sy)
    if (dist <= bestDist) {
      bestDist = dist
      best = cam
    }
  }
  return best
}

private fun trafficColorForSeverity(
  severity: IncidentSeverity,
  scheme: TrafficColorScheme,
): Color = when (scheme) {
  TrafficColorScheme.CLASSIC -> when (severity) {
    IncidentSeverity.LOW -> Color(0xFF22C55E)
    IncidentSeverity.MODERATE -> Color(0xFFF59E0B)
    IncidentSeverity.HIGH -> Color(0xFFEF4444)
    IncidentSeverity.CRITICAL -> Color(0xFFB91C1C)
  }
  TrafficColorScheme.THERMAL -> when (severity) {
    IncidentSeverity.LOW -> Color(0xFF38BDF8)
    IncidentSeverity.MODERATE -> Color(0xFFFACC15)
    IncidentSeverity.HIGH -> Color(0xFFFB923C)
    IncidentSeverity.CRITICAL -> Color(0xFFF43F5E)
  }
  TrafficColorScheme.NIGHT_OPS -> when (severity) {
    IncidentSeverity.LOW -> Color(0xFF2DD4BF)
    IncidentSeverity.MODERATE -> Color(0xFFA78BFA)
    IncidentSeverity.HIGH -> Color(0xFFE879F9)
    IncidentSeverity.CRITICAL -> Color(0xFFFF2E63)
  }
}

private fun nwsAlertColor(category: NwsAlertCategory): Color = when (category) {
  NwsAlertCategory.FLASH_FLOOD_WARNING,
  NwsAlertCategory.HURRICANE_WARNING,
  NwsAlertCategory.TSUNAMI_INFO,
  -> Color(0xFFEF4444)
  NwsAlertCategory.FLOOD_ADVISORY,
  NwsAlertCategory.TROPICAL_STORM_WARNING,
  NwsAlertCategory.SEVERE_THUNDERSTORM,
  -> Color(0xFFF59E0B)
  NwsAlertCategory.HIGH_SURF_WARNING,
  NwsAlertCategory.MARINE_ADVISORY,
  -> Color(0xFF0EA5E9)
  NwsAlertCategory.WIND_ADVISORY -> Color(0xFFA855F7)
  NwsAlertCategory.RED_FLAG_WARNING -> Color(0xFFFF5722)
}

/**
 * Draws HDOT + Commercial Traffic Intelligence corridors (speed, delay, congestion, replay).
 */
fun DrawScope.drawHdotAndTrafficCorridors(
  corridors: List<HdotCorridorIncident>,
  trafficConfig: TrafficLayerConfig,
  activeHdotCategories: Set<HdotOverlayCategory>,
  activeGoAkamaiCategories: Set<GoAkamaiOverlayCategory>,
  rotationDeg: Float,
  labelPaint: Paint,
  labelBgPaint: Paint,
  project: (Double, Double) -> Offset,
  isInFrustum: (Offset, Float) -> Boolean,
) {
  if (!trafficConfig.enabled) return
  val replayAlphaScale = if (trafficConfig.historicalReplayMinutesAgo > 0) 0.78f else 1f
  val baseAlpha = (trafficConfig.opacity * replayAlphaScale).coerceIn(0.2f, 1f)

  corridors.forEach { incident ->
    val categoryMatch = incident.hdotCategory in activeHdotCategories ||
      incident.goAkamaiCategory in activeGoAkamaiCategories
    if (!categoryMatch) return@forEach
    if (incident.severity.rank < trafficConfig.severityThreshold.minRank) return@forEach

    val strokeColor = trafficColorForSeverity(incident.severity, trafficConfig.colorScheme)
    val pts = incident.corridorPath.map { (lat, lon) -> project(lat, lon) }
    if (pts.size >= 2) {
      val path = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        for (i in 1 until pts.size) {
          lineTo(pts[i].x, pts[i].y)
        }
      }
      if (trafficConfig.showSpeedHeatmaps) {
        drawPath(
          path = path,
          color = strokeColor.copy(alpha = (baseAlpha * 0.34f).coerceIn(0.12f, 0.45f)),
          style = Stroke(width = 16f, cap = StrokeCap.Round),
        )
      }
      if (trafficConfig.showLiveTrafficFlow || trafficConfig.showCongestionMapping) {
        drawPath(
          path = path,
          color = strokeColor.copy(alpha = baseAlpha),
          style = Stroke(width = if (incident.severity.rank >= 2) 6.5f else 4.5f, cap = StrokeCap.Round),
        )
      }
    }

    val centerPt = project(incident.centerLat, incident.centerLon)
    if (isInFrustum(centerPt, 140f)) {
      if (trafficConfig.showAccidentIndicators && incident.severity.rank >= 1) {
        drawCircle(strokeColor.copy(alpha = 0.25f * baseAlpha), radius = 15f, center = centerPt)
        drawCircle(strokeColor.copy(alpha = baseAlpha), radius = 6.5f, center = centerPt)
        drawCircle(Color.White.copy(alpha = 0.9f), radius = 2.5f, center = centerPt)
      }
      if (trafficConfig.showRouteDelayEstimation || trafficConfig.showTravelTimeAnalysis) {
        val delaySuffix = if (incident.delayMinutes > 0) " +${incident.delayMinutes}m" else ""
        val tag = "${incident.highway.substringBefore(" (")} · ${incident.currentSpeedMph}mph$delaySuffix"
        drawCanvasTag(
          text = tag,
          anchor = centerPt,
          dx = 11f,
          dy = -10f,
          rotationDeg = rotationDeg,
          labelPaint = labelPaint,
          labelBgPaint = labelBgPaint,
        )
      }
    }
  }
}

/**
 * Draws NWS Weather Warning Polygons & Dynamic Schematic Symbols (LTG, STM, RAIN, FLD, SURF, TSUN).
 */
fun DrawScope.drawNwsWeatherSchematic(
  alerts: List<NwsWeatherAlert>,
  rotationDeg: Float,
  labelPaint: Paint,
  labelBgPaint: Paint,
  project: (Double, Double) -> Offset,
  isInFrustum: (Offset, Float) -> Boolean,
) {
  alerts.forEach { alert ->
    val color = nwsAlertColor(alert.category)
    if (alert.polygon.size >= 3) {
      val polyPath = Path()
      alert.polygon.forEachIndexed { idx, (lat, lon) ->
        val pt = project(lat, lon)
        if (idx == 0) polyPath.moveTo(pt.x, pt.y) else polyPath.lineTo(pt.x, pt.y)
      }
      polyPath.close()
      drawPath(polyPath, color = color.copy(alpha = 0.18f))
      drawPath(polyPath, color = color.copy(alpha = 0.88f), style = Stroke(width = 3.0f))
    }

    val centerPt = project(alert.centerLat, alert.centerLon)
    if (isInFrustum(centerPt, 180f)) {
      // Dynamic symbol medallion
      drawCircle(color.copy(alpha = 0.28f), radius = 20f, center = centerPt)
      drawCircle(color, radius = 12f, center = centerPt)
      drawCircle(Color.White, radius = 12f, center = centerPt, style = Stroke(width = 1.8f))
      val symbolLabel = when (alert.symbolType) {
        WeatherSymbolType.LIGHTNING -> "⚡ LTG"
        WeatherSymbolType.SEVERE_STORM_CELL -> "⛈ STM"
        WeatherSymbolType.HEAVY_RAIN -> "🌧 RAIN"
        WeatherSymbolType.FLOODED_ROAD -> "🌊 FLD"
        WeatherSymbolType.COASTAL_HAZARD -> "🌊 SURF"
        WeatherSymbolType.TSUNAMI_WATCH -> "⚠ TSUN"
      }
      val tag = "$symbolLabel · ${alert.category.shortLabel}"
      drawCanvasTag(
        text = tag,
        anchor = centerPt,
        dx = 16f,
        dy = 6f,
        rotationDeg = rotationDeg,
        labelPaint = labelPaint,
        labelBgPaint = labelBgPaint,
      )
    }
  }
}

/**
 * Draws HI-EMA / County Emergency Management zones, shelters, fire stations & infrastructure.
 */
fun DrawScope.drawEmergencyManagementLayer(
  nodes: List<EmergencyOperationalNode>,
  activeCategories: Set<EmergencyOverlayCategory>,
  pxPerDeg: Float,
  rotationDeg: Float,
  labelPaint: Paint,
  labelBgPaint: Paint,
  project: (Double, Double) -> Offset,
  isInFrustum: (Offset, Float) -> Boolean,
) {
  nodes.forEach { node ->
    if (node.category !in activeCategories) return@forEach
    val pt = project(node.latitude, node.longitude)
    if (!isInFrustum(pt, 220f)) return@forEach

    val color = when (node.category) {
      EmergencyOverlayCategory.EVACUATION_ZONES,
      EmergencyOverlayCategory.EMERGENCY_ROAD_CLOSURES,
      -> Color(0xFFEF4444)
      EmergencyOverlayCategory.SHELTER_LOCATIONS -> Color(0xFF10B981)
      EmergencyOverlayCategory.FIRE_INCIDENTS -> Color(0xFFF97316)
      EmergencyOverlayCategory.INFRASTRUCTURE_FAILURES -> Color(0xFFEAB308)
      else -> Color(0xFF38BDF8)
    }

    val radiusPx = ((node.radiusKm / 111.0) * pxPerDeg).toFloat().coerceIn(14f, 70f)
    if (node.category == EmergencyOverlayCategory.EVACUATION_ZONES ||
      node.category == EmergencyOverlayCategory.CIVIL_DEFENSE
    ) {
      drawCircle(color.copy(alpha = 0.14f), radius = radiusPx, center = pt)
      drawCircle(color.copy(alpha = 0.72f), radius = radiusPx, center = pt, style = Stroke(width = 2.0f))
    }

    // Distinct diamond marker for emergency operations nodes
    val d = 8.5f
    val diamond = Path().apply {
      moveTo(pt.x, pt.y - d)
      lineTo(pt.x + d, pt.y)
      lineTo(pt.x, pt.y + d)
      lineTo(pt.x - d, pt.y)
      close()
    }
    drawPath(diamond, color = color)
    drawPath(diamond, color = Color.White, style = Stroke(width = 1.6f))

    val shortTag = when (node.category) {
      EmergencyOverlayCategory.SHELTER_LOCATIONS -> "SHELTER · ${node.district.shortLabel}"
      EmergencyOverlayCategory.EVACUATION_ZONES -> "EVAC · ${node.district.shortLabel}"
      EmergencyOverlayCategory.FIRE_INCIDENTS -> "HFD · ${node.district.shortLabel}"
      else -> "${node.category.shortLabel} · ${node.district.shortLabel}"
    }
    drawCanvasTag(
      text = shortTag,
      anchor = pt,
      dx = 12f,
      dy = 14f,
      rotationDeg = rotationDeg,
      labelPaint = labelPaint,
      labelBgPaint = labelBgPaint,
    )
  }
}

/**
 * Draws Hawaii Island Airport Operational Status markers (PHTO, PHKO, PHMU).
 */
fun DrawScope.drawAirportOpsMarkers(
  airports: List<AirportOperationalStatus>,
  rotationDeg: Float,
  labelPaint: Paint,
  labelBgPaint: Paint,
  project: (Double, Double) -> Offset,
  isInFrustum: (Offset, Float) -> Boolean,
) {
  airports.forEach { ap ->
    val pt = project(ap.latitude, ap.longitude)
    if (!isInFrustum(pt, 140f)) return@forEach
    val color = if (ap.delayMinutes > 0) Color(0xFFF59E0B) else Color(0xFF0EA5E9)
    drawCircle(color.copy(alpha = 0.22f), radius = 16f, center = pt)
    drawCircle(color, radius = 7f, center = pt)
    drawCircle(Color.White, radius = 7f, center = pt, style = Stroke(width = 1.8f))
    drawCanvasTag(
      text = "${ap.iata} · ${ap.windSummary}",
      anchor = pt,
      dx = 12f,
      dy = -8f,
      rotationDeg = rotationDeg,
      labelPaint = labelPaint,
      labelBgPaint = labelBgPaint,
    )
  }
}

/**
 * Draws map-linked GoAkamai & Hawaii Corridor Camera markers with health indicator halo.
 */
fun DrawScope.drawGoAkamaiCameraMarkers(
  cameras: List<GoAkamaiCameraNode>,
  selectedCameraId: String?,
  rotationDeg: Float,
  labelPaint: Paint,
  labelBgPaint: Paint,
  project: (Double, Double) -> Offset,
  isInFrustum: (Offset, Float) -> Boolean,
) {
  cameras.forEach { cam ->
    val pt = project(cam.latitude, cam.longitude)
    if (!isInFrustum(pt, 140f)) return@forEach
    val isSelected = cam.id == selectedCameraId
    val statusColor = when (cam.healthStatus) {
      CameraHealthStatus.HEALTHY -> Color(0xFF10B981)
      CameraHealthStatus.STALE -> Color(0xFFF59E0B)
      CameraHealthStatus.OFFLINE -> Color(0xFFEF4444)
    }

    if (isSelected) {
      drawCircle(Color(0xFFFFD60A).copy(alpha = 0.30f), radius = 22f, center = pt)
      drawCircle(Color(0xFFFFD60A), radius = 22f, center = pt, style = Stroke(width = 2.4f))
    }

    // Compact rounded camera housing icon
    val w = if (isSelected) 18f else 14f
    val h = if (isSelected) 13f else 10f
    drawRect(
      color = Color(0xFF0F172A),
      topLeft = Offset(pt.x - w / 2f, pt.y - h / 2f),
      size = Size(w, h),
    )
    drawRect(
      color = statusColor,
      topLeft = Offset(pt.x - w / 2f, pt.y - h / 2f),
      size = Size(w, h),
      style = Stroke(width = 2.2f),
    )
    drawCircle(statusColor, radius = 3.0f, center = pt)

    if (isSelected) {
      drawCanvasTag(
        text = "CAM · ${cam.district.shortLabel}",
        anchor = pt,
        dx = 14f,
        dy = 6f,
        rotationDeg = rotationDeg,
        labelPaint = labelPaint,
        labelBgPaint = labelBgPaint,
      )
    }
  }
}

private fun DrawScope.drawCanvasTag(
  text: String,
  anchor: Offset,
  dx: Float,
  dy: Float,
  rotationDeg: Float,
  labelPaint: Paint,
  labelBgPaint: Paint,
) {
  val smallPaint = Paint(labelPaint).apply {
    textSize = 21f
    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
  }
  val textWidth = smallPaint.measureText(text)
  val tx = anchor.x + dx
  val ty = anchor.y + dy
  drawContext.canvas.nativeCanvas.apply {
    save()
    rotate(-rotationDeg, anchor.x, anchor.y)
    drawRoundRect(
      tx - 4f,
      ty - 18f,
      tx + textWidth + 6f,
      ty + 5f,
      5f,
      5f,
      labelBgPaint,
    )
    drawText(text, tx, ty, smallPaint)
    restore()
  }
}
