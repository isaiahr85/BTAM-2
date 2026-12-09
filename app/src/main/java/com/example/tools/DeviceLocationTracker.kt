package com.example.tools

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class DeviceFix(
  val latitude: Double,
  val longitude: Double,
  val accuracyMeters: Float,
  val bearingDeg: Float,
  val speedKnots: Double,
  val timestampMs: Long,
)

class DeviceLocationTracker(context: Context) {
  private val fusedClient =
    LocationServices.getFusedLocationProviderClient(context.applicationContext)

  @SuppressLint("MissingPermission")
  fun observeLocationFixes(): Flow<DeviceFix> = callbackFlow {
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
      .setMinUpdateIntervalMillis(2000L)
      .build()

    val callback = object : LocationCallback() {
      override fun onLocationResult(result: LocationResult) {
        val loc = result.lastLocation ?: return
        trySend(
          DeviceFix(
            latitude = loc.latitude,
            longitude = loc.longitude,
            accuracyMeters = loc.accuracy,
            bearingDeg = loc.bearing,
            speedKnots = loc.speed * 1.94384,
            timestampMs = loc.time,
          ),
        )
      }
    }

    runCatching {
      fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }.onFailure { err ->
      close(err)
    }

    awaitClose {
      runCatching { fusedClient.removeLocationUpdates(callback) }
    }
  }
}
