package com.example.tools

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.model.BaseMapLayerType
import com.example.model.GeoOsReferenceCatalog
import com.example.model.GeofenceZone
import com.example.model.UserWaypoint
import com.example.network.NasaGibsUrlBuilder
import com.example.network.SharedHttpClient
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class OrientationSensorSample(
  val azimuthDeg: Float = 0f,
  val pitchDeg: Float = 0f,
  val rollDeg: Float = 0f,
  val barometricAltitudeFeet: Int? = null,
  val isLiveSensorActive: Boolean = false,
)

enum class GeofenceAlertState(val label: String) {
  BREACHED("BREACHED"),
  PROXIMITY("PROXIMITY"),
  CLEAR("CLEAR"),
}

data class GeofenceAlertStatus(
  val zone: GeofenceZone,
  val distanceKm: Double,
  val state: GeofenceAlertState,
)

data class OfflineCacheStats(
  val cachedTileCount: Int = 0,
  val estimatedKb: Long = 0L,
  val lastPrefetchNote: String = "No predictive tiles prefetched yet.",
  val isPrefetching: Boolean = false,
)

class DeviceOrientationFusionTracker(context: Context) {
  private val sensorManager =
    context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

  fun observeOrientation(): Flow<OrientationSensorSample> = callbackFlow {
    val manager = sensorManager
    if (manager == null) {
      trySend(OrientationSensorSample(isLiveSensorActive = false))
      close()
      return@callbackFlow
    }

    val rotationSensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
      ?: manager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
    val pressureSensor = manager.getDefaultSensor(Sensor.TYPE_PRESSURE)

    if (rotationSensor == null && pressureSensor == null) {
      trySend(OrientationSensorSample(isLiveSensorActive = false))
      close()
      return@callbackFlow
    }

    val rotMatrix = FloatArray(9)
    val orient = FloatArray(3)
    var latestBaroFeet: Int? = null
    var lastEmitMs = 0L

    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        val now = System.currentTimeMillis()
        when (event.sensor.type) {
          Sensor.TYPE_PRESSURE -> {
            val hpa = event.values.firstOrNull() ?: return
            val altMeters = SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, hpa)
            latestBaroFeet = (altMeters * 3.28084f).toInt()
          }
          Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GAME_ROTATION_VECTOR -> {
            if (now - lastEmitMs < 80L) return
            lastEmitMs = now
            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
            SensorManager.getOrientation(rotMatrix, orient)
            val azimuth = ((Math.toDegrees(orient[0].toDouble()).toFloat() + 360f) % 360f)
            val pitch = Math.toDegrees(orient[1].toDouble()).toFloat()
            val roll = Math.toDegrees(orient[2].toDouble()).toFloat()
            trySend(
              OrientationSensorSample(
                azimuthDeg = azimuth,
                pitchDeg = pitch,
                rollDeg = roll,
                barometricAltitudeFeet = latestBaroFeet,
                isLiveSensorActive = true,
              ),
            )
          }
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    rotationSensor?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
    pressureSensor?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL) }

    awaitClose {
      manager.unregisterListener(listener)
    }
  }
}

object GeofenceEvaluator {
  fun evaluate(
    latitude: Double,
    longitude: Double,
    geofences: List<GeofenceZone> = GeoOsReferenceCatalog.geofences,
    proximityBufferKm: Double = 3.5,
  ): List<GeofenceAlertStatus> {
    return geofences.map { zone ->
      val distKm = haversineKm(latitude, longitude, zone.centerLat, zone.centerLon)
      val state = when {
        distKm <= zone.radiusKm -> GeofenceAlertState.BREACHED
        distKm <= zone.radiusKm + proximityBufferKm -> GeofenceAlertState.PROXIMITY
        else -> GeofenceAlertState.CLEAR
      }
      GeofenceAlertStatus(
        zone = zone,
        distanceKm = distKm,
        state = state,
      )
    }.sortedBy { it.distanceKm }
  }

  fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2.0 * r * asin(sqrt(a).coerceIn(0.0, 1.0))
  }
}

class PredictiveTilePrefetcher(
  private val clientProvider: () -> OkHttpClient = { SharedHttpClient.instance },
) {
  fun buildPredictedUrls(
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Float,
    headingDeg: Float,
    baseLayer: BaseMapLayerType,
    waypoints: List<UserWaypoint>,
    isoDate: String,
  ): List<String> {
    val rad = headingDeg * PI / 180.0
    val stepDeg = 0.08
    val aheadLat = (centerLat + cos(rad) * stepDeg).coerceIn(18.2, 22.8)
    val aheadLon = (centerLon + sin(rad) * stepDeg).coerceIn(-160.8, -154.2)
    val zInt = zoomLevel.toInt().coerceIn(7, 15)

    val targets = buildList {
      add(centerLat to centerLon)
      add(aheadLat to aheadLon)
      waypoints.take(2).forEach { add(it.latitude to it.longitude) }
    }.distinct()

    return targets.map { (lat, lon) ->
      when (baseLayer) {
        BaseMapLayerType.OPEN_STREET_MAP -> GeoOsReferenceCatalog.osmTileUrl(lat, lon, zInt)
        BaseMapLayerType.MARINE_NAV_CHART -> GeoOsReferenceCatalog.openSeaMapOverlayUrl(lat, lon, zInt)
        else -> NasaGibsUrlBuilder.buildWmsSnapshotUrl(
          centerLat = lat,
          centerLon = lon,
          halfSpanDeg = 0.25,
          isoDate = isoDate,
          zoomLevel = zoomLevel,
        )
      }
    }.distinct()
  }

  suspend fun prefetchAlongRoute(
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Float,
    headingDeg: Float,
    baseLayer: BaseMapLayerType,
    waypoints: List<UserWaypoint>,
    isoDate: String,
  ): OfflineCacheStats = withContext(Dispatchers.IO) {
    val urls = buildPredictedUrls(centerLat, centerLon, zoomLevel, headingDeg, baseLayer, waypoints, isoDate)
    var successCount = 0
    var totalBytes = 0L
    val client = clientProvider()
    for (url in urls) {
      runCatching {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
          if (resp.isSuccessful) {
            val bytes = resp.body?.bytes()
            totalBytes += (bytes?.size ?: 0).toLong()
            successCount++
          }
        }
      }
    }
    OfflineCacheStats(
      cachedTileCount = successCount,
      estimatedKb = (totalBytes / 1024L).coerceAtLeast(if (successCount > 0) 1L else 0L),
      lastPrefetchNote = if (successCount > 0) {
        "Cached $successCount/${urls.size} predictive ${baseLayer.shortLabel} tiles along heading ${headingDeg.toInt()}°."
      } else {
        "Offline or upstream unreachable; local vector & DEM layers remain cached."
      },
      isPrefetching = false,
    )
  }
}
