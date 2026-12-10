package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.Roundtable3dCatalog
import com.example.model.Roundtable3dProjector
import com.example.model.RoundtableCameraState
import com.example.model.RoundtableLayer
import com.example.model.RoundtableNode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val AMBIENT_RESUME_IDLE_MS = 2_800L

/**
 * Interactive near-3D collaborative community roundtable stage with:
 * - Central elevated stewardship emblem medallion (from the attached community roundtable art)
 * - Three concentric elevated 3D layers: Participants, Initiatives, and Geographic Impact Areas
 * - Depth-sorted floating nodes, ground-plane shadows, vertical light tethers, and glowing Bezier paths
 * - Drag-to-explore 3D orbit/tilt + pinch-to-zoom + click-to-focus smooth spring camera glides
 * - Gentle ambient orbital/breathing motion that pauses during interaction and resumes gracefully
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
) {
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val colorScheme = MaterialTheme.colorScheme
  val isDarkSurface = colorScheme.background.red < 0.25f

  // Live animated spring camera state for seamless click-to-focus and reset transitions
  val animatedYaw by animateFloatAsState(
    targetValue = cameraTarget.yawDeg,
    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessLow),
    label = "roundtable_yaw",
  )
  val animatedPitch by animateFloatAsState(
    targetValue = cameraTarget.pitchDeg,
    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessLow),
    label = "roundtable_pitch",
  )
  val animatedPanX by animateFloatAsState(
    targetValue = cameraTarget.panX,
    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
    label = "roundtable_pan_x",
  )
  val animatedPanY by animateFloatAsState(
    targetValue = cameraTarget.panY,
    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
    label = "roundtable_pan_y",
  )
  val animatedZoom by animateFloatAsState(
    targetValue = cameraTarget.zoom,
    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
    label = "roundtable_zoom",
  )

  // Gentle ambient orbital drift & organic breathing phase that pauses during interaction
  var isUserDragging by remember { mutableStateOf(false) }
  var lastInteractionTimeMs by remember { mutableLongStateOf(0L) }
  var ambientOrbitDeg by remember { mutableFloatStateOf(0f) }
  var ambientPhaseRad by remember { mutableFloatStateOf(0f) }
  var pulseProgress by remember { mutableFloatStateOf(0f) }
  var ambientEaseFactor by remember { mutableFloatStateOf(1f) }
  var isAmbientEffectivelyActive by remember { mutableStateOf(ambientMotionEnabled) }

  val latestAmbientEnabled by rememberUpdatedState(ambientMotionEnabled)
  val latestCameraTarget by rememberUpdatedState(cameraTarget)
  val latestOnUserCameraGesture by rememberUpdatedState(onUserCameraGesture)
  val latestOnSelectNode by rememberUpdatedState(onSelectNode)
  val latestOnAmbientStatusChanged by rememberUpdatedState(onAmbientStatusChanged)

  // Pause ambient motion briefly whenever focus changes so camera transitions feel serene & deliberate
  LaunchedEffect(focusedNodeId) {
    if (focusedNodeId != null) {
      lastInteractionTimeMs = System.currentTimeMillis()
    }
  }

  LaunchedEffect(ambientMotionEnabled) {
    if (!ambientMotionEnabled) {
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
        val shouldDrift = latestAmbientEnabled && !isUserDragging && idleEnough

        if (shouldDrift != isAmbientEffectivelyActive) {
          isAmbientEffectivelyActive = shouldDrift
          latestOnAmbientStatusChanged(shouldDrift)
        }

        // Smooth ease-in/ease-out multiplier so ambient motion pauses immediately & resumes gracefully
        val targetEase = if (shouldDrift) 1f else 0f
        val rampSpeed = if (shouldDrift) 0.85f else 5.5f
        ambientEaseFactor += (targetEase - ambientEaseFactor) * (dtSec * rampSpeed).coerceIn(0f, 1f)

        ambientOrbitDeg = (ambientOrbitDeg + dtSec * 3.8f * ambientEaseFactor) % 360f
        ambientPhaseRad = (ambientPhaseRad + dtSec * 1.15f * (0.35f + 0.65f * ambientEaseFactor)) % (2f * PI.toFloat())
        pulseProgress = (pulseProgress + dtSec * 0.38f) % 1f
      }
    }
  }

  val visibleNodes = remember(visibleLayers) {
    Roundtable3dCatalog.nodes.filter { it.layer in visibleLayers }
  }
  val visibleNodeIds = remember(visibleNodes) { visibleNodes.map { it.id }.toSet() }
  val visibleEdges = remember(visibleNodeIds) {
    Roundtable3dCatalog.edges.filter { it.fromId in visibleNodeIds && it.toId in visibleNodeIds }
  }
  val connectedIds = remember(focusedNodeId) {
    Roundtable3dCatalog.connectedNodeIds(focusedNodeId)
  }

  val effectiveYaw = animatedYaw + ambientOrbitDeg
  val effectivePitch = (animatedPitch + sin(ambientPhaseRad.toDouble()).toFloat() * 1.1f * ambientEaseFactor)
    .coerceIn(Roundtable3dProjector.MIN_PITCH_DEG, Roundtable3dProjector.MAX_PITCH_DEG)

  val ambientWarmGlow = if (isDarkSurface) Color(0xFF214A3B) else Color(0xFFE7DFC7)
  val ambientHaloEdge = if (isDarkSurface) Color(0xFF0E1716) else Color(0xFFF6EFE0)
  val organicGoldAccent = if (isDarkSurface) Color(0xFFE8B968) else Color(0xFFB57C2D)
  val organicSageAccent = if (isDarkSurface) Color(0xFF7AD1AA) else Color(0xFF2D6A4F)
  val organicPacificAccent = if (isDarkSurface) Color(0xFF72C6E5) else Color(0xFF216787)
  val organicLehuaAccent = if (isDarkSurface) Color(0xFFF28B72) else Color(0xFFC44936)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.radialGradient(
          colors = listOf(
            ambientWarmGlow.copy(alpha = 0.72f),
            ambientHaloEdge,
            colorScheme.background,
          ),
          radius = 1200f,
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
        ambientPhaseRad = ambientPhaseRad,
        ambientAmplitude = 0.45f + 0.55f * ambientEaseFactor,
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
        worldZ = 0.04f,
        yawDeg = effectiveYaw,
        pitchDeg = effectivePitch,
        panX = animatedPanX,
        panY = animatedPanY,
        zoom = animatedZoom,
        viewportWidth = widthPx,
        viewportHeight = heightPx,
      )
    }

    // Gesture overlay: drag-to-explore 3D orbit/tilt + pinch-to-zoom + double-tap reset
    Box(
      modifier = Modifier
        .fillMaxSize()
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
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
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
                hitRadiusPx = with(density) { 42.dp.toPx() },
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
      // Layer 1 (Canvas): Ambient atmosphere, 3D orbital rings, botanical arcs, ground shadows, & glowing connection paths
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Soft ambient top-left sunlit beam & floating organic light motes
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              organicGoldAccent.copy(alpha = if (isDarkSurface) 0.16f else 0.18f),
              Color.Transparent,
            ),
            center = Offset(w * 0.25f, h * 0.20f),
            radius = minOf(w, h) * 0.65f,
          ),
          radius = minOf(w, h) * 0.65f,
          center = Offset(w * 0.25f, h * 0.20f),
        )

        // Subtle drifting golden-sage botanical light motes
        for (i in 0 until 16) {
          val seedAngle = i * 22.5f + ambientOrbitDeg * (0.4f + (i % 3) * 0.15f)
          val rad = seedAngle * (PI / 180.0)
          val dist = 0.72f + (i % 4) * 0.20f
          val motePt = Roundtable3dProjector.projectPoint(
            worldX = (dist * cos(rad)).toFloat(),
            worldY = (dist * sin(rad)).toFloat(),
            worldZ = 0.12f + (i % 5) * 0.12f + sin(ambientPhaseRad.toDouble() + i).toFloat() * 0.04f,
            yawDeg = effectiveYaw * 0.5f,
            pitchDeg = effectivePitch,
            panX = animatedPanX,
            panY = animatedPanY,
            zoom = animatedZoom,
            viewportWidth = w,
            viewportHeight = h,
          )
          val moteColor = when (i % 3) {
            0 -> organicGoldAccent
            1 -> organicSageAccent
            else -> organicLehuaAccent
          }
          drawCircle(
            color = moteColor.copy(alpha = 0.24f),
            radius = (2.2f + (i % 3) * 1.4f) * motePt.perspectiveScale,
            center = Offset(motePt.screenX, motePt.screenY),
          )
        }

        // Elevated 3D concentric tabletop orbital rings + subtle organic botanical segments
        val rings = listOf(
          Triple(RoundtableLayer.PARTICIPANTS, organicGoldAccent, 0.38f),
          Triple(RoundtableLayer.INITIATIVES, organicSageAccent, 0.34f),
          Triple(RoundtableLayer.REGIONS, organicPacificAccent, 0.30f),
        )
        rings.forEach { (layer, ringColor, ringAlpha) ->
          if (layer in visibleLayers) {
            val segments = 56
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
            // Soft outer halo ring
            drawPath(
              path = ringPath,
              color = ringColor.copy(alpha = ringAlpha * 0.35f),
              style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )
            // Crisp orbital guide line
            drawPath(
              path = ringPath,
              color = ringColor.copy(alpha = ringAlpha),
              style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )
          }
        }

        // Ground shadows & vertical light-tethers beneath each elevated node
        projectedNodes.forEach { item ->
          val isFocused = item.node.id == focusedNodeId
          val isConnected = item.node.id in connectedIds
          val shadowAlpha = when {
            isFocused -> 0.32f
            focusedNodeId == null -> 0.16f
            isConnected -> 0.24f
            else -> 0.08f
          }
          val accent = item.node.tone.badgeTint
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                accent.copy(alpha = shadowAlpha),
                Color.Transparent,
              ),
              center = Offset(item.point.groundShadowX, item.point.groundShadowY),
              radius = 22.dp.toPx() * item.point.perspectiveScale,
            ),
            radius = 22.dp.toPx() * item.point.perspectiveScale,
            center = Offset(item.point.groundShadowX, item.point.groundShadowY),
          )
          // Delicate vertical altitude filament from tabletop plane to floating node
          drawLine(
            brush = Brush.verticalGradient(
              colors = listOf(
                accent.copy(alpha = if (isFocused) 0.72f else 0.26f),
                accent.copy(alpha = 0.04f),
              ),
              startY = item.point.screenY,
              endY = item.point.groundShadowY,
            ),
            start = Offset(item.point.screenX, item.point.screenY),
            end = Offset(item.point.groundShadowX, item.point.groundShadowY),
            strokeWidth = if (isFocused) 2.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }

        // Glowing curved 3D relationship paths between participants, initiatives, and geographic regions
        visibleEdges.forEachIndexed { idx, edge ->
          val from = projectedById[edge.fromId] ?: return@forEachIndexed
          val to = projectedById[edge.toId] ?: return@forEachIndexed
          val touchesFocus = focusedNodeId != null && (edge.fromId == focusedNodeId || edge.toId == focusedNodeId)
          val hasFocus = focusedNodeId != null

          val edgeColor = when {
            touchesFocus -> from.node.tone.badgeTint
            edge.fromId.startsWith("part_") && edge.toId.startsWith("init_") -> organicGoldAccent
            edge.fromId.startsWith("init_") && edge.toId.startsWith("reg_") -> organicPacificAccent
            else -> organicSageAccent
          }

          val coreAlpha = when {
            touchesFocus -> 0.92f
            !hasFocus -> 0.44f
            else -> 0.11f
          }

          val start = Offset(from.point.screenX, from.point.screenY)
          val end = Offset(to.point.screenX, to.point.screenY)
          val mid = Offset((start.x + end.x) * 0.5f, (start.y + end.y) * 0.5f)
          // Lift control point gently upward to form an elevated 3D glowing arch
          val archLift = (26.dp.toPx() + edge.strength * 14.dp.toPx()) * ((from.point.perspectiveScale + to.point.perspectiveScale) * 0.5f)
          val control = Offset(mid.x, mid.y - archLift)

          val arcPath = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(control.x, control.y, end.x, end.y)
          }

          if (touchesFocus || !hasFocus) {
            drawPath(
              path = arcPath,
              color = edgeColor.copy(alpha = if (touchesFocus) 0.28f else 0.10f),
              style = Stroke(width = if (touchesFocus) 8.dp.toPx() else 4.dp.toPx(), cap = StrokeCap.Round),
            )
          }
          drawPath(
            path = arcPath,
            color = edgeColor.copy(alpha = coreAlpha),
            style = Stroke(width = if (touchesFocus) 2.4.dp.toPx() else 1.25.dp.toPx(), cap = StrokeCap.Round),
          )

          // Animated luminous energy bead traveling along active connection paths
          if (touchesFocus || (!hasFocus && idx % 3 == 0)) {
            val t = (pulseProgress + idx * 0.17f) % 1f
            val invT = 1f - t
            val px = invT * invT * start.x + 2f * invT * t * control.x + t * t * end.x
            val py = invT * invT * start.y + 2f * invT * t * control.y + t * t * end.y
            drawCircle(
              color = edgeColor.copy(alpha = if (touchesFocus) 0.45f else 0.22f),
              radius = if (touchesFocus) 7.dp.toPx() else 4.5.dp.toPx(),
              center = Offset(px, py),
            )
            drawCircle(
              color = Color.White.copy(alpha = if (touchesFocus) 0.95f else 0.65f),
              radius = if (touchesFocus) 2.8.dp.toPx() else 1.8.dp.toPx(),
              center = Offset(px, py),
            )
          }
        }

        // Soft glowing links from central emblem core to inner participant stewards
        projectedNodes
          .filter { it.node.layer == RoundtableLayer.PARTICIPANTS }
          .forEach { item ->
            val active = focusedNodeId == null || focusedNodeId == item.node.id || item.node.id in connectedIds
            drawLine(
              color = organicGoldAccent.copy(alpha = if (active) 0.36f else 0.08f),
              start = Offset(centerPoint.screenX, centerPoint.screenY),
              end = Offset(item.point.screenX, item.point.screenY),
              strokeWidth = if (focusedNodeId == item.node.id) 2.2.dp.toPx() else 1.1.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }
      }

      // Layer 2: Central Elevated Collaborative Community Roundtable Emblem Medallion
      val medallionSizeDp = (minOf(stageMaxWidth, stageMaxHeight) * 0.36f * animatedZoom).coerceIn(112.dp, 224.dp)
      val medallionSizePx = with(density) { medallionSizeDp.toPx() }
      Box(
        modifier = Modifier
          .offset {
            IntOffset(
              x = (centerPoint.screenX - medallionSizePx * 0.5f).roundToInt(),
              y = (centerPoint.screenY - medallionSizePx * 0.5f).roundToInt(),
            )
          }
          .size(medallionSizeDp)
          .zIndex(0.2f)
          .graphicsLayer {
            rotationX = effectivePitch * 0.52f
            rotationZ = (effectiveYaw * 0.12f) % 360f
            cameraDistance = 16f * density.density
          }
          .shadow(
            elevation = 16.dp,
            shape = CircleShape,
            ambientColor = organicGoldAccent,
            spotColor = organicSageAccent,
          )
          .clip(CircleShape)
          .background(colorScheme.surface)
          .clickable {
            lastInteractionTimeMs = System.currentTimeMillis()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectNode(null)
            onUserCameraGesture(RoundtableCameraState())
          }
          .semantics {
            contentDescription = "Central collaborative community roundtable emblem. Tap to reset camera to full roundtable overview."
          }
          .testTag("roundtable_center_emblem"),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.veriscope_malama_emblem),
          contentDescription = "Mālama Hawaiʻi Collaborative Community Roundtable Emblem",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(CircleShape),
        )
        // Refined golden-sage rim highlight + soft directional light reflection
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.linearGradient(
                colors = listOf(
                  Color.White.copy(alpha = if (isDarkSurface) 0.14f else 0.24f),
                  Color.Transparent,
                  organicGoldAccent.copy(alpha = 0.12f),
                ),
              ),
            ),
        )
      }

      // Layer 3: Elevated Depth-Sorted Interactive Nodes (Participants, Initiatives, Geographic Impact Areas)
      projectedNodes.forEachIndexed { sortIndex, projected ->
        val node = projected.node
        val isFocused = node.id == focusedNodeId
        val isConnected = node.id in connectedIds
        val hasFocus = focusedNodeId != null

        val nodeAlpha = when {
          isFocused -> 1f
          !hasFocus -> (0.76f + 0.24f * ((projected.point.perspectiveScale - 0.72f) / 0.72f)).coerceIn(0.74f, 1f)
          isConnected -> 0.96f
          else -> 0.42f
        }
        val focusBoost = if (isFocused) 1.14f else if (isConnected) 1.04f else 1.0f
        val nodeScale = (projected.point.perspectiveScale * focusBoost).coerceIn(0.72f, 1.32f)

        val chipWidthDp = when (node.layer) {
          RoundtableLayer.PARTICIPANTS -> 112.dp
          RoundtableLayer.INITIATIVES -> 118.dp
          RoundtableLayer.REGIONS -> 122.dp
        }
        val chipHeightDp = 48.dp
        val chipWidthPx = with(density) { chipWidthDp.toPx() }
        val chipHeightPx = with(density) { chipHeightDp.toPx() }

        Surface(
          shape = RoundedCornerShape(if (node.layer == RoundtableLayer.PARTICIPANTS) 24.dp else 14.dp),
          color = if (isFocused) {
            node.tone.badgeTint
          } else {
            colorScheme.surface.copy(alpha = 0.94f)
          },
          border = BorderStroke(
            width = if (isFocused) 2.dp else if (isConnected) 1.5.dp else 1.dp,
            color = if (isFocused) {
              Color.White.copy(alpha = 0.85f)
            } else if (isConnected) {
              node.tone.badgeTint
            } else {
              node.tone.badgeTint.copy(alpha = 0.45f)
            },
          ),
          shadowElevation = if (isFocused) 12.dp else if (isConnected) 6.dp else 3.dp,
          modifier = Modifier
            .offset {
              IntOffset(
                x = (projected.point.screenX - chipWidthPx * 0.5f).roundToInt(),
                y = (projected.point.screenY - chipHeightPx * 0.5f).roundToInt(),
              )
            }
            .zIndex(if (isFocused) 50f else 1f + sortIndex * 0.1f)
            .graphicsLayer {
              scaleX = nodeScale
              scaleY = nodeScale
            }
            .alpha(nodeAlpha)
            .widthIn(min = 96.dp, max = chipWidthDp)
            .heightIn(min = chipHeightDp)
            .clip(RoundedCornerShape(if (node.layer == RoundtableLayer.PARTICIPANTS) 24.dp else 14.dp))
            .clickable {
              lastInteractionTimeMs = System.currentTimeMillis()
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelectNode(node)
            }
            .semantics {
              contentDescription = "${node.layer.label}: ${node.title}, ${node.metricValue}. Tap to focus camera and view insights."
            }
            .testTag("roundtable_node_${node.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                  if (isFocused) Color.White.copy(alpha = 0.24f) else node.tone.softContainer,
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = layerIcon(node.layer),
                contentDescription = null,
                tint = if (isFocused) Color.White else node.tone.badgeTint,
                modifier = Modifier.size(14.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = node.shortTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isFocused) Color.White else colorScheme.onSurface,
              )
              Text(
                text = node.layer.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isFocused) Color.White.copy(alpha = 0.85f) else node.tone.badgeTint,
              )
            }
          }
        }
      }
    }
  }
}

internal fun layerIcon(layer: RoundtableLayer) = when (layer) {
  RoundtableLayer.PARTICIPANTS -> Icons.Filled.Groups
  RoundtableLayer.INITIATIVES -> Icons.Filled.AutoAwesome
  RoundtableLayer.REGIONS -> Icons.Filled.Place
}
