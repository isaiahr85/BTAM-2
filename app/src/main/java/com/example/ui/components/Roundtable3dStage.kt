package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.PlanetaryOrbitalMode
import com.example.model.Roundtable3dCatalog
import com.example.model.Roundtable3dProjector
import com.example.model.RoundtableCameraState
import com.example.model.RoundtableLayer
import com.example.model.RoundtableNode
import com.example.model.SatelliteIconType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val AMBIENT_RESUME_IDLE_MS = 2_800L

/**
 * AlohaIsaiah (AI) Interactive 3D Planetary Navigation Stage:
 * - Central 3D sphere modeled after the community roundtable shield emblem with volumetric rim light
 * - Compact glowing orbiting satellite icon orbs (zero overlapping floating text boxes)
 * - Switchable between App Modules (8 mission-control tools) and Community Network (stewards/programs/regions)
 * - Touch drag/pinch-zoom + mouse/trackpad scroll-zoom & hover glow/scale highlight
 * - Hardware-accelerated 60fps graphicsLayer rendering with automatic reduced-motion detection
 */
@Composable
fun Roundtable3dStage(
  visibleLayers: Set<RoundtableLayer>,
  focusedNodeId: String?,
  cameraTarget: RoundtableCameraState,
  ambientMotionEnabled: Boolean,
  onSelectNode: (RoundtableNode?) -> Unit,
  onUserCameraGesture: (RoundtableCameraState) -> Unit,
  onAmbientStatusChanged: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
  orbitalMode: PlanetaryOrbitalMode = PlanetaryOrbitalMode.COMMUNITY_NETWORK,
  hoveredNodeId: String? = null,
  onHoverNode: (RoundtableNode?) -> Unit = {},
  reducedMotionEnabled: Boolean = false,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val colorScheme = MaterialTheme.colorScheme
  val isDarkSurface = colorScheme.background.red < 0.25f

  // Detect system reduced-motion setting automatically alongside manual override
  val systemReducedMotion = remember(context) {
    runCatching {
      Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
      ) == 0f
    }.getOrDefault(false)
  }
  val effectiveReducedMotion = reducedMotionEnabled || systemReducedMotion
  val effectiveAmbientEnabled = ambientMotionEnabled && !effectiveReducedMotion

  val cameraSpring = if (effectiveReducedMotion) {
    snap<Float>()
  } else {
    spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessLow)
  }

  val animatedYaw by animateFloatAsState(
    targetValue = cameraTarget.yawDeg,
    animationSpec = cameraSpring,
    label = "planetary_yaw",
  )
  val animatedPitch by animateFloatAsState(
    targetValue = cameraTarget.pitchDeg,
    animationSpec = cameraSpring,
    label = "planetary_pitch",
  )
  val animatedPanX by animateFloatAsState(
    targetValue = cameraTarget.panX,
    animationSpec = cameraSpring,
    label = "planetary_pan_x",
  )
  val animatedPanY by animateFloatAsState(
    targetValue = cameraTarget.panY,
    animationSpec = cameraSpring,
    label = "planetary_pan_y",
  )
  val animatedZoom by animateFloatAsState(
    targetValue = cameraTarget.zoom,
    animationSpec = cameraSpring,
    label = "planetary_zoom",
  )

  var isUserDragging by remember { mutableStateOf(false) }
  var lastInteractionTimeMs by remember { mutableLongStateOf(0L) }
  var ambientOrbitDeg by remember { mutableFloatStateOf(0f) }
  var ambientPhaseRad by remember { mutableFloatStateOf(0f) }
  var pulseProgress by remember { mutableFloatStateOf(0f) }
  var ambientEaseFactor by remember { mutableFloatStateOf(if (effectiveAmbientEnabled) 1f else 0f) }
  var isAmbientEffectivelyActive by remember { mutableStateOf(effectiveAmbientEnabled) }

  val latestAmbientEnabled by rememberUpdatedState(effectiveAmbientEnabled)
  val latestCameraTarget by rememberUpdatedState(cameraTarget)
  val latestOnUserCameraGesture by rememberUpdatedState(onUserCameraGesture)
  val latestOnSelectNode by rememberUpdatedState(onSelectNode)
  val latestOnAmbientStatusChanged by rememberUpdatedState(onAmbientStatusChanged)
  val activeHighlightId = hoveredNodeId ?: focusedNodeId

  LaunchedEffect(focusedNodeId, hoveredNodeId, orbitalMode) {
    if (focusedNodeId != null || hoveredNodeId != null) {
      lastInteractionTimeMs = System.currentTimeMillis()
    }
  }

  LaunchedEffect(effectiveAmbientEnabled) {
    if (!effectiveAmbientEnabled) {
      isAmbientEffectivelyActive = false
      ambientEaseFactor = 0f
      latestOnAmbientStatusChanged(false)
      return@LaunchedEffect
    }
    var prevNanos = 0L
    while (true) {
      withFrameNanos { frameNanos ->
        val dtSec = if (prevNanos == 0L) 0.016f else ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
        prevNanos = frameNanos

        val nowMs = System.currentTimeMillis()
        val idleEnough = (nowMs - lastInteractionTimeMs) >= AMBIENT_RESUME_IDLE_MS
        val shouldDrift = latestAmbientEnabled && !isUserDragging && idleEnough && hoveredNodeId == null

        if (shouldDrift != isAmbientEffectivelyActive) {
          isAmbientEffectivelyActive = shouldDrift
          latestOnAmbientStatusChanged(shouldDrift)
        }

        val targetEase = if (shouldDrift) 1f else 0f
        val rampSpeed = if (shouldDrift) 0.9f else 6.0f
        ambientEaseFactor += (targetEase - ambientEaseFactor) * (dtSec * rampSpeed).coerceIn(0f, 1f)

        ambientOrbitDeg = (ambientOrbitDeg + dtSec * 4.2f * ambientEaseFactor) % 360f
        ambientPhaseRad = (ambientPhaseRad + dtSec * 1.1f * (0.25f + 0.75f * ambientEaseFactor)) % (2f * PI.toFloat())
        pulseProgress = (pulseProgress + dtSec * 0.42f) % 1f
      }
    }
  }

  val visibleNodes = remember(orbitalMode, visibleLayers) {
    val allForMode = Roundtable3dCatalog.nodesForMode(orbitalMode)
    if (orbitalMode == PlanetaryOrbitalMode.APP_MODULES) {
      allForMode
    } else {
      allForMode.filter { it.layer in visibleLayers }
    }
  }
  val visibleNodeIds = remember(visibleNodes) { visibleNodes.map { it.id }.toSet() }
  val visibleEdges = remember(orbitalMode, visibleNodeIds) {
    Roundtable3dCatalog.edgesForMode(orbitalMode)
      .filter { it.fromId in visibleNodeIds && it.toId in visibleNodeIds }
  }
  val connectedIds = remember(activeHighlightId) {
    Roundtable3dCatalog.connectedNodeIds(activeHighlightId)
  }

  val effectiveYaw = animatedYaw + ambientOrbitDeg
  val effectivePitch = (animatedPitch + sin(ambientPhaseRad.toDouble()).toFloat() * 0.9f * ambientEaseFactor)
    .coerceIn(Roundtable3dProjector.MIN_PITCH_DEG, Roundtable3dProjector.MAX_PITCH_DEG)

  // Dual-Theme Orbital Atmosphere Tokens (Warm Mālama Light vs. Obsidian Space Dark)
  val coreGlowColor = if (isDarkSurface) Color(0xFF154252) else Color(0xFFE8DFC9)
  val midHaloColor = if (isDarkSurface) Color(0xFF0A141E) else Color(0xFFF5EFE2)
  val orbitGoldAccent = if (isDarkSurface) Color(0xFFF0BE6B) else Color(0xFFB57C2D)
  val orbitEmeraldAccent = if (isDarkSurface) Color(0xFF4CE0B3) else Color(0xFF2B6B52)
  val orbitCyanAccent = if (isDarkSurface) Color(0xFF5AC8FA) else Color(0xFF1D6687)
  val orbitCoralAccent = if (isDarkSurface) Color(0xFFF28B72) else Color(0xFFC44936)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.radialGradient(
          colors = listOf(
            coreGlowColor.copy(alpha = if (isDarkSurface) 0.85f else 0.72f),
            midHaloColor,
            colorScheme.background,
          ),
          radius = 1280f,
        ),
      )
      .testTag("roundtable_3d_stage"),
  ) {
    val stageMaxWidth = maxWidth
    val stageMaxHeight = maxHeight
    val widthPx = with(density) { stageMaxWidth.toPx() }.coerceAtLeast(1f)
    val heightPx = with(density) { stageMaxHeight.toPx() }.coerceAtLeast(1f)

    val projectedNodes = remember(
      visibleNodes,
      effectiveYaw,
      effectivePitch,
      animatedPanX,
      animatedPanY,
      animatedZoom,
      widthPx,
      heightPx,
      ambientPhaseRad,
      ambientEaseFactor,
      effectiveReducedMotion,
    ) {
      Roundtable3dProjector.projectNodesSorted(
        nodes = visibleNodes,
        yawDeg = effectiveYaw,
        pitchDeg = effectivePitch,
        panX = animatedPanX,
        panY = animatedPanY,
        zoom = animatedZoom,
        viewportWidth = widthPx,
        viewportHeight = heightPx,
        ambientPhaseRad = if (effectiveReducedMotion) 0f else ambientPhaseRad,
        ambientAmplitude = if (effectiveReducedMotion) 0f else (0.35f + 0.65f * ambientEaseFactor),
      )
    }

    val projectedById = remember(projectedNodes) {
      projectedNodes.associateBy { it.node.id }
    }
    val latestProjectedNodes by rememberUpdatedState(projectedNodes)

    val centerPoint = remember(effectiveYaw, effectivePitch, animatedPanX, animatedPanY, animatedZoom, widthPx, heightPx) {
      Roundtable3dProjector.projectPoint(
        worldX = 0f,
        worldY = 0f,
        worldZ = 0.05f,
        yawDeg = effectiveYaw,
        pitchDeg = effectivePitch,
        panX = animatedPanX,
        panY = animatedPanY,
        zoom = animatedZoom,
        viewportWidth = widthPx,
        viewportHeight = heightPx,
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        // Drag-to-orbit/tilt + pinch-to-zoom
        .pointerInput(Unit) {
          detectTransformGestures { _, pan, zoomChange, _ ->
            isUserDragging = true
            lastInteractionTimeMs = System.currentTimeMillis()
            val current = latestCameraTarget
            val nextYaw = current.yawDeg + pan.x * 0.28f
            val nextPitch = (current.pitchDeg - pan.y * 0.16f)
              .coerceIn(Roundtable3dProjector.MIN_PITCH_DEG, Roundtable3dProjector.MAX_PITCH_DEG)
            val nextZoom = (current.zoom * zoomChange)
              .coerceIn(Roundtable3dProjector.MIN_ZOOM, Roundtable3dProjector.MAX_ZOOM)
            latestOnUserCameraGesture(
              current.copy(
                yawDeg = nextYaw,
                pitchDeg = nextPitch,
                zoom = nextZoom,
              ),
            )
          }
        }
        // Trackpad/mouse scroll-wheel zoom + press release tracking
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              if (event.type == PointerEventType.Scroll) {
                val deltaY = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                if (deltaY != 0f) {
                  lastInteractionTimeMs = System.currentTimeMillis()
                  val current = latestCameraTarget
                  val zoomStep = if (deltaY < 0f) 1.07f else 0.93f
                  val nextZoom = (current.zoom * zoomStep)
                    .coerceIn(Roundtable3dProjector.MIN_ZOOM, Roundtable3dProjector.MAX_ZOOM)
                  latestOnUserCameraGesture(current.copy(zoom = nextZoom))
                }
              }
              val anyPressed = event.changes.any { it.pressed }
              if (anyPressed) {
                isUserDragging = true
                lastInteractionTimeMs = System.currentTimeMillis()
              } else if (isUserDragging) {
                isUserDragging = false
                lastInteractionTimeMs = System.currentTimeMillis()
              }
            }
          }
        }
        .pointerInput(Unit) {
          detectTapGestures(
            onTap = { tapOffset ->
              lastInteractionTimeMs = System.currentTimeMillis()
              val hit = Roundtable3dProjector.hitTestNode(
                projectedBackToFront = latestProjectedNodes,
                tapX = tapOffset.x,
                tapY = tapOffset.y,
                hitRadiusPx = with(density) { 36.dp.toPx() },
              )
              if (hit != null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latestOnSelectNode(hit)
              } else {
                latestOnSelectNode(null)
              }
            },
            onDoubleTap = {
              lastInteractionTimeMs = System.currentTimeMillis()
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              latestOnSelectNode(null)
              latestOnUserCameraGesture(RoundtableCameraState())
            },
          )
        },
    ) {
      // Layer 1 (Canvas): Atmospheric cosmos/sunlight, 3D orbital rings, planetary corona, tethers & glowing connection paths
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)

        // Subtle starfield / ambient luminous motes
        val moteCount = if (isDarkSurface) 28 else 14
        for (i in 0 until moteCount) {
          val seedAngle = i * (360f / moteCount) + ambientOrbitDeg * (0.28f + (i % 3) * 0.12f)
          val rad = seedAngle * (PI / 180.0)
          val dist = 0.68f + (i % 5) * 0.18f
          val motePt = Roundtable3dProjector.projectPoint(
            worldX = (dist * cos(rad)).toFloat(),
            worldY = (dist * sin(rad)).toFloat(),
            worldZ = 0.08f + (i % 5) * 0.13f,
            yawDeg = effectiveYaw * 0.35f,
            pitchDeg = effectivePitch,
            panX = animatedPanX,
            panY = animatedPanY,
            zoom = animatedZoom,
            viewportWidth = w,
            viewportHeight = h,
          )
          val moteColor = when (i % 3) {
            0 -> orbitCyanAccent
            1 -> orbitEmeraldAccent
            else -> orbitGoldAccent
          }
          drawCircle(
            color = moteColor.copy(alpha = if (isDarkSurface) 0.34f else 0.22f),
            radius = (1.6f + (i % 3) * 1.1f) * motePt.perspectiveScale,
            center = Offset(motePt.screenX, motePt.screenY),
          )
        }

        // Central Planet Atmospheric Corona Aura
        val coronaRadius = minDim * 0.29f * animatedZoom
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              orbitEmeraldAccent.copy(alpha = if (isDarkSurface) 0.30f else 0.18f),
              orbitCyanAccent.copy(alpha = if (isDarkSurface) 0.16f else 0.09f),
              Color.Transparent,
            ),
            center = Offset(centerPoint.screenX, centerPoint.screenY),
            radius = coronaRadius,
          ),
          radius = coronaRadius,
          center = Offset(centerPoint.screenX, centerPoint.screenY),
        )

        // Concentric 3D Orbital Rings
        val activeRings = if (orbitalMode == PlanetaryOrbitalMode.APP_MODULES) {
          listOf(
            Triple(RoundtableLayer.PARTICIPANTS, orbitCyanAccent, if (isDarkSurface) 0.48f else 0.38f),
            Triple(RoundtableLayer.INITIATIVES, orbitEmeraldAccent, if (isDarkSurface) 0.42f else 0.34f),
          )
        } else {
          listOf(
            Triple(RoundtableLayer.PARTICIPANTS, orbitGoldAccent, 0.40f),
            Triple(RoundtableLayer.INITIATIVES, orbitEmeraldAccent, 0.36f),
            Triple(RoundtableLayer.REGIONS, orbitCyanAccent, 0.32f),
          ).filter { it.first in visibleLayers }
        }

        activeRings.forEach { (layer, ringColor, ringAlpha) ->
          val segments = 60
          val ringPath = Path()
          for (s in 0..segments) {
            val theta = (s.toFloat() / segments) * 2.0 * PI
            val pt = Roundtable3dProjector.projectPoint(
              worldX = (layer.baseRadius * cos(theta)).toFloat(),
              worldY = (layer.baseRadius * sin(theta)).toFloat(),
              worldZ = layer.elevationZ * 0.22f,
              yawDeg = effectiveYaw,
              pitchDeg = effectivePitch,
              panX = animatedPanX,
              panY = animatedPanY,
              zoom = animatedZoom,
              viewportWidth = w,
              viewportHeight = h,
            )
            if (s == 0) ringPath.moveTo(pt.screenX, pt.screenY)
            else ringPath.lineTo(pt.screenX, pt.screenY)
          }
          ringPath.close()
          drawPath(
            path = ringPath,
            color = ringColor.copy(alpha = ringAlpha * 0.30f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
          )
          drawPath(
            path = ringPath,
            color = ringColor.copy(alpha = ringAlpha),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
          )
        }

        // Ground-plane halos & vertical orbital tethers beneath each satellite
        projectedNodes.forEach { item ->
          val isHighlighted = item.node.id == activeHighlightId
          val isConnected = item.node.id in connectedIds
          val accent = satelliteAccentColor(item.node, isDarkSurface)
          val haloAlpha = when {
            isHighlighted -> 0.42f
            activeHighlightId == null -> 0.16f
            isConnected -> 0.26f
            else -> 0.06f
          }
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(accent.copy(alpha = haloAlpha), Color.Transparent),
              center = Offset(item.point.groundShadowX, item.point.groundShadowY),
              radius = 18.dp.toPx() * item.point.perspectiveScale,
            ),
            radius = 18.dp.toPx() * item.point.perspectiveScale,
            center = Offset(item.point.groundShadowX, item.point.groundShadowY),
          )
          drawLine(
            brush = Brush.verticalGradient(
              colors = listOf(
                accent.copy(alpha = if (isHighlighted) 0.78f else 0.25f),
                accent.copy(alpha = 0.03f),
              ),
              startY = item.point.screenY,
              endY = item.point.groundShadowY,
            ),
            start = Offset(item.point.screenX, item.point.screenY),
            end = Offset(item.point.groundShadowX, item.point.groundShadowY),
            strokeWidth = if (isHighlighted) 2.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }

        // Glowing 3D orbital connection arcs between satellites
        visibleEdges.forEachIndexed { idx, edge ->
          val from = projectedById[edge.fromId] ?: return@forEachIndexed
          val to = projectedById[edge.toId] ?: return@forEachIndexed
          val touchesFocus = activeHighlightId != null && (edge.fromId == activeHighlightId || edge.toId == activeHighlightId)
          val hasFocus = activeHighlightId != null

          val edgeColor = when {
            touchesFocus -> satelliteAccentColor(from.node, isDarkSurface)
            orbitalMode == PlanetaryOrbitalMode.APP_MODULES -> orbitCyanAccent
            edge.fromId.startsWith("part_") && edge.toId.startsWith("init_") -> orbitGoldAccent
            edge.fromId.startsWith("init_") && edge.toId.startsWith("reg_") -> orbitCyanAccent
            else -> orbitEmeraldAccent
          }

          val coreAlpha = when {
            touchesFocus -> 0.90f
            !hasFocus -> if (isDarkSurface) 0.32f else 0.28f
            else -> 0.08f
          }

          val start = Offset(from.point.screenX, from.point.screenY)
          val end = Offset(to.point.screenX, to.point.screenY)
          val mid = Offset((start.x + end.x) * 0.5f, (start.y + end.y) * 0.5f)
          val archLift = (22.dp.toPx() + edge.strength * 12.dp.toPx()) *
            ((from.point.perspectiveScale + to.point.perspectiveScale) * 0.5f)
          val control = Offset(mid.x, mid.y - archLift)

          val arcPath = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(control.x, control.y, end.x, end.y)
          }

          if (touchesFocus) {
            drawPath(
              path = arcPath,
              color = edgeColor.copy(alpha = 0.26f),
              style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
          }
          drawPath(
            path = arcPath,
            color = edgeColor.copy(alpha = coreAlpha),
            style = Stroke(width = if (touchesFocus) 2.2.dp.toPx() else 1.1.dp.toPx(), cap = StrokeCap.Round),
          )

          // Traveling telemetry light pulse along active orbital links
          if (!effectiveReducedMotion && (touchesFocus || (!hasFocus && idx % 2 == 0))) {
            val t = (pulseProgress + idx * 0.19f) % 1f
            val invT = 1f - t
            val px = invT * invT * start.x + 2f * invT * t * control.x + t * t * end.x
            val py = invT * invT * start.y + 2f * invT * t * control.y + t * t * end.y
            drawCircle(
              color = edgeColor.copy(alpha = if (touchesFocus) 0.45f else 0.20f),
              radius = if (touchesFocus) 6.5.dp.toPx() else 4.dp.toPx(),
              center = Offset(px, py),
            )
            drawCircle(
              color = Color.White.copy(alpha = if (touchesFocus) 0.95f else 0.65f),
              radius = if (touchesFocus) 2.4.dp.toPx() else 1.5.dp.toPx(),
              center = Offset(px, py),
            )
          }
        }

        // Luminous planetary beam from central sphere core to the active/inner satellites
        projectedNodes
          .filter { it.node.layer == RoundtableLayer.PARTICIPANTS || it.node.id == activeHighlightId }
          .forEach { item ->
            val isHighlighted = item.node.id == activeHighlightId
            val active = activeHighlightId == null || isHighlighted || item.node.id in connectedIds
            val beamColor = if (isHighlighted) satelliteAccentColor(item.node, isDarkSurface) else orbitGoldAccent
            drawLine(
              color = beamColor.copy(alpha = if (isHighlighted) 0.72f else if (active) 0.26f else 0.06f),
              start = Offset(centerPoint.screenX, centerPoint.screenY),
              end = Offset(item.point.screenX, item.point.screenY),
              strokeWidth = if (isHighlighted) 2.2.dp.toPx() else 1.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }
      }

      // Layer 2: Central 3D Planet Sphere modeled after the uploaded AlohaIsaiah community shield emblem
      val planetSizeDp = (minOf(stageMaxWidth, stageMaxHeight) * 0.34f * animatedZoom).coerceIn(110.dp, 210.dp)
      val planetSizePx = with(density) { planetSizeDp.toPx() }
      Box(
        modifier = Modifier
          .offset {
            IntOffset(
              x = (centerPoint.screenX - planetSizePx * 0.5f).roundToInt(),
              y = (centerPoint.screenY - planetSizePx * 0.5f).roundToInt(),
            )
          }
          .size(planetSizeDp)
          .zIndex(0.3f)
          .graphicsLayer {
            rotationX = (effectivePitch - 22f) * 0.42f
            rotationY = sin(effectiveYaw * PI / 180.0).toFloat() * 9f
            cameraDistance = 18f * density.density
          }
          .shadow(
            elevation = if (isDarkSurface) 22.dp else 16.dp,
            shape = CircleShape,
            ambientColor = orbitCyanAccent,
            spotColor = orbitEmeraldAccent,
          )
          .clip(CircleShape)
          .background(if (isDarkSurface) Color(0xFF0E1D28) else Color(0xFFFAF6EE))
          .clickable {
            lastInteractionTimeMs = System.currentTimeMillis()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectNode(null)
            onUserCameraGesture(RoundtableCameraState())
          }
          .semantics {
            contentDescription = "AlohaIsaiah (AI) central 3D planetary hub. Tap to reset camera to full orbital overview."
          }
          .testTag("roundtable_center_emblem"),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.veriscope_malama_emblem),
          contentDescription = "AlohaIsaiah (AI) Community Planet Emblem",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(CircleShape),
        )
        // Spherical 3D volumetric shading: top-left specular highlight + curved bottom-right limb shadow
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.radialGradient(
                colorStops = arrayOf(
                  0.0f to Color.White.copy(alpha = if (isDarkSurface) 0.22f else 0.28f),
                  0.45f to Color.Transparent,
                  0.82f to Color.Black.copy(alpha = if (isDarkSurface) 0.28f else 0.08f),
                  1.0f to orbitCyanAccent.copy(alpha = if (isDarkSurface) 0.34f else 0.16f),
                ),
                center = Offset(planetSizePx * 0.32f, planetSizePx * 0.28f),
                radius = planetSizePx * 0.72f,
              ),
            ),
        )
        // Crisp luminous equatorial atmosphere rim
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawCircle(
            brush = Brush.sweepGradient(
              colors = listOf(
                orbitEmeraldAccent.copy(alpha = 0.75f),
                orbitCyanAccent.copy(alpha = 0.85f),
                orbitGoldAccent.copy(alpha = 0.70f),
                orbitEmeraldAccent.copy(alpha = 0.75f),
              ),
            ),
            radius = size.minDimension * 0.49f,
            style = Stroke(width = 2.4.dp.toPx()),
          )
        }
      }

      // Layer 3: Compact Glowing Orbiting Satellite Icon Orbs (NO overlapping rotating text boxes!)
      projectedNodes.forEachIndexed { sortIndex, projected ->
        val node = projected.node
        val interactionSource = remember(node.id) { MutableInteractionSource() }
        val isHovered by interactionSource.collectIsHoveredAsState()

        LaunchedEffect(isHovered) {
          if (isHovered) {
            onHoverNode(node)
          } else if (hoveredNodeId == node.id) {
            onHoverNode(null)
          }
        }

        val isFocused = node.id == focusedNodeId
        val isActive = isFocused || isHovered || node.id == activeHighlightId
        val isConnected = node.id in connectedIds
        val hasFocus = activeHighlightId != null
        val accent = satelliteAccentColor(node, isDarkSurface)

        val targetScale = (
          projected.point.perspectiveScale * when {
            isActive -> 1.24f
            isConnected -> 1.07f
            else -> 0.98f
          }
          ).coerceIn(0.76f, 1.38f)

        val animatedScale by animateFloatAsState(
          targetValue = targetScale,
          animationSpec = if (effectiveReducedMotion) snap() else spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
          label = "sat_scale_${node.id}",
        )

        val targetAlpha = when {
          isActive -> 1f
          !hasFocus -> (0.82f + 0.18f * ((projected.point.perspectiveScale - 0.72f) / 0.72f)).coerceIn(0.78f, 1f)
          isConnected -> 0.96f
          else -> 0.46f
        }
        val animatedAlpha by animateFloatAsState(
          targetValue = targetAlpha,
          animationSpec = if (effectiveReducedMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
          label = "sat_alpha_${node.id}",
        )

        val orbSizeDp = if (orbitalMode == PlanetaryOrbitalMode.APP_MODULES) 54.dp else 48.dp
        val orbSizePx = with(density) { orbSizeDp.toPx() }
        val glowContainerDp = orbSizeDp + 14.dp
        val glowContainerPx = with(density) { glowContainerDp.toPx() }

        Box(
          modifier = Modifier
            .offset {
              IntOffset(
                x = (projected.point.screenX - glowContainerPx * 0.5f).roundToInt(),
                y = (projected.point.screenY - glowContainerPx * 0.5f).roundToInt(),
              )
            }
            .size(glowContainerDp)
            .zIndex(if (isActive) 60f else 1f + sortIndex * 0.1f)
            .graphicsLayer {
              scaleX = animatedScale
              scaleY = animatedScale
              alpha = animatedAlpha
            },
          contentAlignment = Alignment.Center,
        ) {
          // Outer luminous glow ring on hover/focus/connection
          if (isActive || isConnected) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.radialGradient(
                    colors = listOf(
                      accent.copy(alpha = if (isActive) 0.45f else 0.22f),
                      Color.Transparent,
                    ),
                  ),
                  shape = CircleShape,
                ),
            )
          }

          Surface(
            shape = CircleShape,
            color = when {
              isActive -> accent
              isDarkSurface -> colorScheme.surface.copy(alpha = 0.92f)
              else -> colorScheme.surface.copy(alpha = 0.96f)
            },
            border = BorderStroke(
              width = if (isActive) 2.2.dp else if (isConnected) 1.6.dp else 1.2.dp,
              color = when {
                isActive -> Color.White.copy(alpha = 0.92f)
                isConnected -> accent
                else -> accent.copy(alpha = if (isDarkSurface) 0.65f else 0.50f)
              },
            ),
            shadowElevation = if (isActive) 12.dp else if (isConnected) 6.dp else 3.dp,
            modifier = Modifier
              .size(orbSizeDp)
              .clip(CircleShape)
              .hoverable(interactionSource = interactionSource)
              .clickable(
                interactionSource = interactionSource,
                indication = null,
              ) {
                lastInteractionTimeMs = System.currentTimeMillis()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectNode(node)
              }
              .semantics {
                contentDescription = "${node.title}, ${node.statusBadge}. ${node.subtitle}. Tap to inspect details and actions."
              }
              .testTag("roundtable_node_${node.id}"),
          ) {
            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = satelliteIcon(node.iconType),
                contentDescription = null,
                tint = if (isActive) {
                  if (isDarkSurface) Color(0xFF06161C) else Color.White
                } else {
                  accent
                },
                modifier = Modifier.size(if (orbitalMode == PlanetaryOrbitalMode.APP_MODULES) 24.dp else 21.dp),
              )
              // Live orbital telemetry status pip at upper-right rim
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .padding(top = 7.dp, end = 7.dp)
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(
                    if (isActive) Color.White else accent,
                  ),
              )
            }
          }
        }
      }
    }
  }
}

internal fun satelliteAccentColor(node: RoundtableNode, isDarkSurface: Boolean): Color = when (node.tone) {
  IslandTone.SAGE -> if (isDarkSurface) Color(0xFF4CE0B3) else Color(0xFF2D6A4F)
  IslandTone.PACIFIC -> if (isDarkSurface) Color(0xFF5AC8FA) else Color(0xFF1F5D7E)
  IslandTone.KOA -> if (isDarkSurface) Color(0xFFF0BE6B) else Color(0xFFB57728)
  IslandTone.LEHUA -> if (isDarkSurface) Color(0xFFF28B72) else Color(0xFFC44936)
}

internal fun satelliteIcon(type: SatelliteIconType): ImageVector = when (type) {
  SatelliteIconType.MAP -> Icons.Filled.Map
  SatelliteIconType.SATELLITE -> Icons.Filled.SatelliteAlt
  SatelliteIconType.RADAR -> Icons.Filled.Radar
  SatelliteIconType.THREATS -> Icons.Filled.Shield
  SatelliteIconType.FORENSIC_LAB -> Icons.Filled.Science
  SatelliteIconType.INTEL_HUB -> Icons.Filled.FolderSpecial
  SatelliteIconType.SECRET_VAULT -> Icons.Filled.Key
  SatelliteIconType.SAFETY_REPORT -> Icons.Filled.PrivacyTip
  SatelliteIconType.COMMUNITY_PEOPLE -> Icons.Filled.Groups
  SatelliteIconType.COMMUNITY_PROJECT -> Icons.Filled.AutoAwesome
  SatelliteIconType.COMMUNITY_REGION -> Icons.Filled.Place
}

internal fun layerIcon(layer: RoundtableLayer): ImageVector = when (layer) {
  RoundtableLayer.PARTICIPANTS -> Icons.Filled.Groups
  RoundtableLayer.INITIATIVES -> Icons.Filled.AutoAwesome
  RoundtableLayer.REGIONS -> Icons.Filled.Place
}
