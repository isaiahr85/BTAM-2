package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.GeoOsReferenceCatalog
import com.example.model.UserWaypoint
import com.example.tools.GeofenceEvaluator
import com.example.tools.OrientationSensorSample
import com.example.ui.theme.AlertCritical
import com.example.ui.theme.AlertInfo
import com.example.ui.theme.AlertNormal
import com.example.ui.theme.AlertWarning
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArNavigationOverlay(
  centerLat: Double,
  centerLon: Double,
  waypoints: List<UserWaypoint>,
  sensorSample: OrientationSensorSample,
  onExitAr: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onExitAr() }

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
    )
  }
  var cameraBindError by remember { mutableStateOf<String?>(null) }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val headingDeg = if (sensorSample.isLiveSensorActive) sensorSample.azimuthDeg else 0f
  val pitchDeg = sensorSample.pitchDeg.coerceIn(-45f, 45f)
  val rollDeg = sensorSample.rollDeg.coerceIn(-45f, 45f)

  val nearestWaypoints = remember(centerLat, centerLon, waypoints) {
    waypoints.map { wp ->
      val distKm = GeofenceEvaluator.haversineKm(centerLat, centerLon, wp.latitude, wp.longitude)
      val bearing = computeBearingDeg(centerLat, centerLon, wp.latitude, wp.longitude)
      Triple(wp, distKm * 0.539957, bearing)
    }
  }

  val nearbyObstacles = remember(centerLat, centerLon) {
    GeoOsReferenceCatalog.obstacles.map { obs ->
      val distKm = GeofenceEvaluator.haversineKm(centerLat, centerLon, obs.latitude, obs.longitude)
      val bearing = computeBearingDeg(centerLat, centerLon, obs.latitude, obs.longitude)
      Triple(obs, distKm * 0.539957, bearing)
    }.sortedBy { it.second }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF040B12))
      .testTag("ar_navigation_overlay"),
  ) {
    if (hasCameraPermission && cameraBindError == null) {
      CameraPreviewSurface(
        lifecycleOwner = lifecycleOwner,
        onError = { cameraBindError = it },
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      // Synthetic Tactical Horizon Fallback when camera is denied or unavailable
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0xFF081B2C), Color(0xFF102A3E), Color(0xFF0A1412)),
            ),
          ),
      )
    }

    // AR Tactical HUD Canvas: Horizon, Pitch Ladder, Compass Tape, Waypoints & Obstacles
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width / 2f
      val cy = size.height / 2f
      val fovDeg = 72f
      val pxPerDegX = size.width / fovDeg
      val pxPerDegY = size.height / 60f
      val horizonY = cy + pitchDeg * pxPerDegY

      // Artificial Horizon & Pitch Ladder
      rotate(degrees = -rollDeg, pivot = Offset(cx, cy)) {
        drawLine(
          color = AlertNormal.copy(alpha = 0.85f),
          start = Offset(cx - size.width * 0.36f, horizonY),
          end = Offset(cx - 28f, horizonY),
          strokeWidth = 2.5f,
        )
        drawLine(
          color = AlertNormal.copy(alpha = 0.85f),
          start = Offset(cx + 28f, horizonY),
          end = Offset(cx + size.width * 0.36f, horizonY),
          strokeWidth = 2.5f,
        )
        for (p in listOf(-20, -10, 10, 20)) {
          val y = horizonY - p * pxPerDegY
          val halfW = if (p % 20 == 0) 64f else 42f
          drawLine(
            color = AlertNormal.copy(alpha = 0.55f),
            start = Offset(cx - halfW, y),
            end = Offset(cx + halfW, y),
            strokeWidth = 1.6f,
          )
        }
      }

      // Runway / Approach Centerline Guide
      val runwayPath = Path().apply {
        moveTo(cx - 18f, horizonY + 12f)
        lineTo(cx - size.width * 0.24f, size.height)
        moveTo(cx + 18f, horizonY + 12f)
        lineTo(cx + size.width * 0.24f, size.height)
      }
      drawPath(runwayPath, color = AlertInfo.copy(alpha = 0.45f), style = Stroke(width = 2f))

      // Waypoint Bearing Markers
      val wpMaxY = (size.height - 140f).coerceAtLeast(110f)
      nearestWaypoints.forEach { (_, _, bearing) ->
        val delta = shortestAngleDelta(headingDeg, bearing)
        if (kotlin.math.abs(delta) <= fovDeg / 2f) {
          val x = cx + delta * pxPerDegX
          val y = (horizonY - 26f).coerceIn(110f, wpMaxY)
          val diamond = Path().apply {
            moveTo(x, y - 16f)
            lineTo(x + 14f, y)
            lineTo(x, y + 16f)
            lineTo(x - 14f, y)
            close()
          }
          drawPath(diamond, color = AlertInfo.copy(alpha = 0.28f))
          drawPath(diamond, color = AlertInfo, style = Stroke(width = 2.5f))
        }
      }

      // Vertical Terrain Obstacle Markers
      val obsMaxY = (size.height - 150f).coerceAtLeast(120f)
      nearbyObstacles.forEach { (obs, _, bearing) ->
        val delta = shortestAngleDelta(headingDeg, bearing)
        if (kotlin.math.abs(delta) <= fovDeg / 2f) {
          val x = cx + delta * pxPerDegX
          val elevBias = (obs.elevationFeetMsl / 14000f) * 60f
          val y = (horizonY - elevBias).coerceIn(120f, obsMaxY)
          val tri = Path().apply {
            moveTo(x, y - 14f)
            lineTo(x + 13f, y + 10f)
            lineTo(x - 13f, y + 10f)
            close()
          }
          val color = if (obs.elevationFeetMsl >= 5000) AlertCritical else AlertWarning
          drawPath(tri, color = color.copy(alpha = 0.30f))
          drawPath(tri, color = color, style = Stroke(width = 2.2f))
        }
      }

      // Center Boresight Reticle
      drawCircle(AlertNormal, radius = 8f, center = Offset(cx, cy), style = Stroke(width = 2f))
      drawLine(AlertNormal, Offset(cx - 20f, cy), Offset(cx - 10f, cy), strokeWidth = 2f)
      drawLine(AlertNormal, Offset(cx + 10f, cy), Offset(cx + 20f, cy), strokeWidth = 2f)
    }

    // Top AR Telemetry Bar
    Surface(
      color = Color(0xCC07131E),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, AlertInfo.copy(alpha = 0.6f)),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .fillMaxWidth()
        .padding(10.dp),
    ) {
      Row(
        modifier = Modifier.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          IconButton(
            onClick = onExitAr,
            modifier = Modifier.testTag("exit_ar_mode_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Exit AR Navigation",
              tint = Color.White,
            )
          }
          Column {
            Text(
              text = String.format(
                Locale.US,
                "AR HUD · HDG %03d° · PITCH %+.0f° · ROLL %+.0f°",
                headingDeg.toInt(),
                pitchDeg,
                rollDeg,
              ),
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
            val sensorMode = if (sensorSample.isLiveSensorActive) "IMU Fusion Active" else "Synthetic Horizon Mode"
            val baroText = sensorSample.barometricAltitudeFeet?.let { " · Baro $it ft" } ?: ""
            Text(
              text = "$sensorMode$baroText · ${if (hasCameraPermission && cameraBindError == null) "Live CameraX" else "HUD Fallback"}",
              style = MaterialTheme.typography.labelSmall,
              color = AlertInfo,
            )
          }
        }
        if (!hasCameraPermission) {
          Button(
            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
            modifier = Modifier.testTag("ar_grant_camera_button"),
          ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Camera")
          }
        }
      }
    }

    // Bottom AR Bearing Readout Strip (Nearest Waypoint + Nearest Obstacle)
    Surface(
      color = Color(0xCC07131E),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, AlertNormal.copy(alpha = 0.5f)),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .fillMaxWidth()
        .padding(12.dp),
    ) {
      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val wpText = nearestWaypoints.firstOrNull()?.let { (wp, nm, brg) ->
          String.format(Locale.US, "Next WP: %s · %.1f NM @ %03d°", wp.label, nm, brg.toInt())
        } ?: "No active waypoints — drop waypoints on the tactical map."
        val obsText = nearbyObstacles.firstOrNull()?.let { (obs, nm, brg) ->
          String.format(
            Locale.US,
            "Nearest Obstacle: %s (%d ft MSL) · %.1f NM @ %03d°",
            obs.label,
            obs.elevationFeetMsl,
            nm,
            brg.toInt(),
          )
        } ?: ""
        Text(wpText, style = MaterialTheme.typography.labelMedium, color = AlertInfo)
        if (obsText.isNotEmpty()) {
          Text(obsText, style = MaterialTheme.typography.labelSmall, color = AlertWarning)
        }
      }
    }
  }
}

@Composable
private fun CameraPreviewSurface(
  lifecycleOwner: androidx.lifecycle.LifecycleOwner,
  onError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val previewView = remember { PreviewView(context) }

  DisposableEffect(lifecycleOwner) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    var boundProvider: ProcessCameraProvider? = null
    var isDisposed = false
    val executor = ContextCompat.getMainExecutor(context)

    providerFuture.addListener(
      {
        if (isDisposed) return@addListener
        runCatching {
          val provider = providerFuture.get()
          if (isDisposed) return@addListener
          boundProvider = provider
          val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
          }
          provider.unbindAll()
          provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
        }.onFailure { err ->
          if (!isDisposed) {
            onError(err.message ?: "Camera unavailable")
          }
        }
      },
      executor,
    )

    onDispose {
      isDisposed = true
      runCatching { boundProvider?.unbindAll() }
    }
  }

  AndroidView(
    factory = { previewView },
    modifier = modifier,
  )
}

private fun computeBearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
  val phi1 = lat1 * PI / 180.0
  val phi2 = lat2 * PI / 180.0
  val dLon = (lon2 - lon1) * PI / 180.0
  val y = sin(dLon) * cos(phi2)
  val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
  return (((atan2(y, x) * 180.0 / PI) + 360.0) % 360.0).toFloat()
}

private fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
  var diff = (toDeg - fromDeg + 540f) % 360f - 180f
  if (diff < -180f) diff += 360f
  return diff
}
