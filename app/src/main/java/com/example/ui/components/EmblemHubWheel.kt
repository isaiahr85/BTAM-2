package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.model.EmblemSitemapSpoke
import com.example.model.EmblemWheelMode
import com.example.model.IslandRole
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal val WHEEL_SECTOR_ANGLES = listOf(-120f, -60f, 0f, 60f, 120f, 180f)

/**
 * Pure polar-coordinate resolver mapping a pointer/finger location inside the circular hub
 * to the closest of the 6 roundtable rim buttons (0..5), or null when resting inside the
 * unobstructed central mountain-and-wave shield core.
 */
internal fun resolveWheelSectorIndex(
  x: Float,
  y: Float,
  centerX: Float,
  centerY: Float,
  minRimRadiusPx: Float,
  sectorAngles: List<Float> = WHEEL_SECTOR_ANGLES,
): Int? {
  val dx = x - centerX
  val dy = y - centerY
  val dist = hypot(dx, dy)
  if (dist < minRimRadiusPx) return null

  val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
  var bestIndex = 0
  var bestDelta = Float.MAX_VALUE
  sectorAngles.forEachIndexed { idx, targetDeg ->
    val wrapped = (((angleDeg - targetDeg) % 360f) + 540f) % 360f - 180f
    val delta = abs(wrapped)
    if (delta < bestDelta) {
      bestDelta = delta
      bestIndex = idx
    }
  }
  return bestIndex
}

/**
 * Consistent compact Active Role identifier chip shown in TopAppBar, sub-screen headers,
 * and inside the Emblem Wheel card across every role.
 */
@Composable
fun ActiveRoleBadgePill(
  role: IslandRole,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  onDarkBanner: Boolean = false,
) {
  val bg = if (onDarkBanner) Color.White.copy(alpha = 0.16f) else role.tone.resolvedSoftContainer()
  val fg = if (onDarkBanner) Color.White else role.tone.resolvedOnSoftContainer()
  val border = if (onDarkBanner) Color.White.copy(alpha = 0.36f) else role.tone.resolvedBadgeTint().copy(alpha = 0.45f)

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = bg,
    border = BorderStroke(1.dp, border),
    modifier = modifier
      .let { m ->
        if (onClick != null) {
          m
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
        } else {
          m
        }
      },
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
      Icon(
        imageVector = role.icon,
        contentDescription = "Active role ${role.title}",
        tint = fg,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = role.shortLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Oversized full-width circular Roundtable Emblem Hub that encompasses all six sitemap & role
 * overlay buttons along its rim, supporting finger glide, rotary scrub with haptics, cursor hover,
 * and glowing scale-up + radial arc beam + live preview feedback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VeriScopeEmblemWheel(
  activeRole: IslandRole,
  wheelMode: EmblemWheelMode,
  isLoginMode: Boolean,
  onSelectRole: (IslandRole) -> Unit,
  onSelectMode: (EmblemWheelMode) -> Unit,
  onSelectSitemapSpoke: (EmblemSitemapSpoke) -> Unit,
  onCenterEmblemClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val effectiveMode = if (isLoginMode) EmblemWheelMode.ROLE_SELECTOR else wheelMode
  val haptic = LocalHapticFeedback.current
  val latestOnSelectRole by rememberUpdatedState(onSelectRole)
  val latestOnSelectSitemapSpoke by rememberUpdatedState(onSelectSitemapSpoke)

  var hoveredIndex by remember { mutableStateOf<Int?>(null) }
  var scrubbedIndex by remember { mutableStateOf<Int?>(null) }
  var isScrubbing by remember { mutableStateOf(false) }

  // Reset transient highlight when switching between Sitemap and Roles modes
  LaunchedEffect(effectiveMode) {
    hoveredIndex = null
    scrubbedIndex = null
    isScrubbing = false
  }

  val focusedIndex = scrubbedIndex ?: hoveredIndex

  val focusedTone: IslandTone = remember(focusedIndex, effectiveMode, activeRole) {
    when {
      focusedIndex != null && effectiveMode == EmblemWheelMode.ROLE_SELECTOR ->
        IslandRole.entries[focusedIndex].tone
      focusedIndex != null && effectiveMode == EmblemWheelMode.SITEMAP ->
        EmblemSitemapSpoke.entries[focusedIndex].tone
      else -> activeRole.tone
    }
  }

  val targetAngleDeg = remember(focusedIndex, effectiveMode, activeRole) {
    when {
      focusedIndex != null -> WHEEL_SECTOR_ANGLES[focusedIndex]
      else -> activeRole.seatAngleDeg
    }
  }

  val animatedSpotlightAngle by animateFloatAsState(
    targetValue = targetAngleDeg,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "emblem_spotlight_angle",
  )

  val beamIntensity by animateFloatAsState(
    targetValue = if (focusedIndex != null) 1f else 0.42f,
    animationSpec = tween(durationMillis = 180),
    label = "emblem_beam_intensity",
  )

  Card(
    shape = RoundedCornerShape(26.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Header bar: Mode Switcher (Dashboard / Modal) or Roundtable Prompt (Login)
      if (isLoginMode) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(3.dp),
          modifier = Modifier.padding(horizontal = 8.dp),
        ) {
          Text(
            text = "SELECT YOUR ROUNDTABLE ROLE",
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 1.0.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Glide or tap any seat on the emblem rim to identify your island role.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      } else {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (effectiveMode == EmblemWheelMode.SITEMAP) "ISLAND SITEMAP HUB" else "ROUNDTABLE ROLE SELECTOR",
              style = MaterialTheme.typography.labelSmall,
              letterSpacing = 0.8.sp,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = activeRole.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          WheelModeSegmentedToggle(
            mode = effectiveMode,
            onSelectMode = onSelectMode,
          )
        }
      }

      // Full-Width Oversized Circular Emblem Encompassing All 6 Rim-Overlay Buttons
      BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        val hubDiameter = maxWidth.coerceIn(312.dp, 444.dp)
        val emblemDiameter = hubDiameter * 0.96f
        val nodeBoxWidth = 76.dp
        val rimOrbitRadius = (emblemDiameter / 2f) - 43.dp
        val centerCoreDiameter = (emblemDiameter * 0.34f).coerceIn(102.dp, 148.dp)
        val highlightColor = focusedTone.badgeTint

        Box(
          modifier = Modifier
            .size(hubDiameter)
            // Cursor / trackpad / stylus hover scroll-over highlighting
            .pointerInput(effectiveMode) {
              awaitPointerEventScope {
                while (true) {
                  val event = awaitPointerEvent()
                  when (event.type) {
                    PointerEventType.Enter, PointerEventType.Move -> {
                      if (!isScrubbing) {
                        val pos = event.changes.firstOrNull()?.position ?: continue
                        val sector = resolveWheelSectorIndex(
                          x = pos.x,
                          y = pos.y,
                          centerX = size.width / 2f,
                          centerY = size.height / 2f,
                          minRimRadiusPx = size.width * 0.16f,
                        )
                        if (sector != hoveredIndex) {
                          hoveredIndex = sector
                        }
                      }
                    }
                    PointerEventType.Exit -> {
                      if (!isScrubbing) hoveredIndex = null
                    }
                  }
                }
              }
            }
            // Touch finger glide & rotary scrub around the rim with haptic ticks + release commit
            .pointerInput(effectiveMode) {
              var lastDragPos = Offset.Zero
              detectDragGestures(
                onDragStart = { startOffset ->
                  isScrubbing = true
                  lastDragPos = startOffset
                  val sector = resolveWheelSectorIndex(
                    x = startOffset.x,
                    y = startOffset.y,
                    centerX = size.width / 2f,
                    centerY = size.height / 2f,
                    minRimRadiusPx = size.width * 0.15f,
                  )
                  if (sector != null) {
                    scrubbedIndex = sector
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  }
                },
                onDrag = { change, dragAmount ->
                  change.consume()
                  lastDragPos += dragAmount
                  val sector = resolveWheelSectorIndex(
                    x = change.position.x,
                    y = change.position.y,
                    centerX = size.width / 2f,
                    centerY = size.height / 2f,
                    minRimRadiusPx = size.width * 0.15f,
                  )
                  if (sector != scrubbedIndex) {
                    scrubbedIndex = sector
                    if (sector != null) {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                  }
                },
                onDragEnd = {
                  val committed = scrubbedIndex
                  isScrubbing = false
                  scrubbedIndex = null
                  hoveredIndex = null
                  if (committed != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (effectiveMode == EmblemWheelMode.ROLE_SELECTOR) {
                      latestOnSelectRole(IslandRole.entries[committed])
                    } else {
                      latestOnSelectSitemapSpoke(EmblemSitemapSpoke.entries[committed])
                    }
                  }
                },
                onDragCancel = {
                  isScrubbing = false
                  scrubbedIndex = null
                  hoveredIndex = null
                },
              )
            }
            .testTag("oversized_emblem_hub_stage"),
          contentAlignment = Alignment.Center,
        ) {
          // Layer 1: Giant Full-Width Circular Roundtable Emblem Artwork encompassing the sitemap
          Surface(
            shape = CircleShape,
            color = if (com.example.ui.theme.LocalIsDarkThemePosture.current) {
              MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
              Color(0xFFFAF6EE)
            },
            border = BorderStroke(
              width = if (focusedIndex != null) 3.5.dp else 2.5.dp,
              color = highlightColor.copy(alpha = if (focusedIndex != null) 0.95f else 0.55f),
            ),
            shadowElevation = 8.dp,
            modifier = Modifier
              .size(emblemDiameter)
              .clip(CircleShape),
          ) {
            AsyncImage(
              model = R.drawable.veriscope_malama_emblem,
              contentDescription = "VeriScope Mālama Hawaiʻi Community Roundtable Emblem",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
            )
          }

          // Layer 2: Soft Rim Vignette, Glowing Radial Beam from Center Shield, and Sweeping Rim Arc
          Canvas(
            modifier = Modifier
              .size(emblemDiameter)
              .clip(CircleShape),
          ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.minDimension / 2f
            val rimOrbitPx = rimOrbitRadius.toPx()
            val shieldCoreR = centerCoreDiameter.toPx() / 2f

            // Gentle outer rim vignette keeps overlaid frosted buttons crisp while leaving center shield bright
            drawCircle(
              brush = Brush.radialGradient(
                colorStops = arrayOf(
                  0.0f to Color.Transparent,
                  0.48f to Color.Transparent,
                  0.78f to Color(0x1C1C1B18),
                  1.0f to Color(0x381C1B18),
                ),
                center = Offset(cx, cy),
                radius = outerR,
              ),
              radius = outerR,
              center = Offset(cx, cy),
            )

            // Subtle dotted orbital guide track tying the 6 rim buttons together
            drawCircle(
              color = Color.White.copy(alpha = 0.40f),
              radius = rimOrbitPx,
              center = Offset(cx, cy),
              style = Stroke(width = 1.5.dp.toPx()),
            )

            // Glowing radial beam wedge from center shield outward toward focused rim button
            val rad = Math.toRadians(animatedSpotlightAngle.toDouble())
            val startX = cx + (shieldCoreR * 0.85f) * cos(rad).toFloat()
            val startY = cy + (shieldCoreR * 0.85f) * sin(rad).toFloat()
            val endX = cx + rimOrbitPx * cos(rad).toFloat()
            val endY = cy + rimOrbitPx * sin(rad).toFloat()

            // Soft spotlight sector glow arc bridging shield -> button
            val beamRadius = outerR - 4.dp.toPx()
            drawArc(
              brush = Brush.radialGradient(
                colors = listOf(
                  highlightColor.copy(alpha = 0.04f),
                  highlightColor.copy(alpha = 0.24f * beamIntensity),
                  highlightColor.copy(alpha = 0.34f * beamIntensity),
                ),
                center = Offset(cx, cy),
                radius = beamRadius,
              ),
              startAngle = animatedSpotlightAngle - 24f,
              sweepAngle = 48f,
              useCenter = true,
              topLeft = Offset(cx - beamRadius, cy - beamRadius),
              size = Size(beamRadius * 2f, beamRadius * 2f),
            )

            // Luminous outer rim bloom + crisp arc hugging the giant emblem perimeter
            val arcInset = 5.dp.toPx()
            val arcDiameter = size.minDimension - arcInset * 2f
            drawArc(
              color = highlightColor.copy(alpha = 0.36f * beamIntensity),
              startAngle = animatedSpotlightAngle - 28f,
              sweepAngle = 56f,
              useCenter = false,
              topLeft = Offset(arcInset, arcInset),
              size = Size(arcDiameter, arcDiameter),
              style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
              color = highlightColor.copy(alpha = 0.95f * beamIntensity.coerceAtLeast(0.75f)),
              startAngle = animatedSpotlightAngle - 24f,
              sweepAngle = 48f,
              useCenter = false,
              topLeft = Offset(arcInset, arcInset),
              size = Size(arcDiameter, arcDiameter),
              style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
            )

            // Radial beam ray connecting center shield edge to the spotlighted rim medallion
            drawLine(
              color = highlightColor.copy(alpha = 0.36f * beamIntensity),
              start = Offset(startX, startY),
              end = Offset(endX, endY),
              strokeWidth = 7.dp.toPx(),
              cap = StrokeCap.Round,
            )
            drawLine(
              color = Color.White.copy(alpha = 0.85f * beamIntensity),
              start = Offset(startX, startY),
              end = Offset(endX, endY),
              strokeWidth = 2.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }

          // Layer 3: Unobstructed Center Shield Core Tap Target (invokes primary role workflow)
          Box(
            modifier = Modifier
              .size(centerCoreDiameter)
              .clip(CircleShape)
              .clickable(onClick = onCenterEmblemClick)
              .testTag("wheel_center_emblem_button")
              .semantics {
                contentDescription = "VeriScope Roundtable Emblem Center Shield, active role ${activeRole.title}"
              },
            contentAlignment = Alignment.BottomCenter,
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color(0xD91C1B18),
              border = BorderStroke(1.dp, highlightColor.copy(alpha = 0.85f)),
              modifier = Modifier.padding(bottom = 2.dp),
            ) {
              Text(
                text = if (isLoginMode) activeRole.shortLabel else "TAP SHIELD",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }

          // Layer 4: Six Rim-Overlaid Frosted Buttons positioned directly over the giant emblem rim
          AnimatedContent(
            targetState = effectiveMode,
            transitionSpec = {
              fadeIn(animationSpec = tween(190)) togetherWith fadeOut(animationSpec = tween(150))
            },
            label = "wheel_rim_overlay_nodes",
            modifier = Modifier.fillMaxSize(),
          ) { mode ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              if (mode == EmblemWheelMode.ROLE_SELECTOR) {
                IslandRole.entries.forEachIndexed { idx, role ->
                  val rad = Math.toRadians(role.seatAngleDeg.toDouble())
                  val ox = rimOrbitRadius * cos(rad).toFloat()
                  val oy = rimOrbitRadius * sin(rad).toFloat()
                  val isHighlighted = focusedIndex == idx
                  val isAnyFocused = focusedIndex != null
                  WheelRimOverlayButton(
                    label = role.shortLabel,
                    icon = role.icon,
                    tone = role.tone,
                    isSelected = role == activeRole,
                    isHighlighted = isHighlighted,
                    isDimmed = isAnyFocused && !isHighlighted,
                    onHoverChanged = { hovering ->
                      if (!isScrubbing) {
                        if (hovering) hoveredIndex = idx else if (hoveredIndex == idx) hoveredIndex = null
                      }
                    },
                    onClick = { onSelectRole(role) },
                    modifier = Modifier
                      .offset(x = ox, y = oy)
                      .width(nodeBoxWidth)
                      .testTag("wheel_role_${role.name.lowercase(Locale.US)}"),
                  )
                }
              } else {
                EmblemSitemapSpoke.entries.forEachIndexed { idx, spoke ->
                  val rad = Math.toRadians(spoke.angleDeg.toDouble())
                  val ox = rimOrbitRadius * cos(rad).toFloat()
                  val oy = rimOrbitRadius * sin(rad).toFloat()
                  val isHighlighted = focusedIndex == idx
                  val isAnyFocused = focusedIndex != null
                  WheelRimOverlayButton(
                    label = spoke.shortLabel,
                    icon = spoke.icon,
                    tone = spoke.tone,
                    isSelected = false,
                    isHighlighted = isHighlighted,
                    isDimmed = isAnyFocused && !isHighlighted,
                    onHoverChanged = { hovering ->
                      if (!isScrubbing) {
                        if (hovering) hoveredIndex = idx else if (hoveredIndex == idx) hoveredIndex = null
                      }
                    },
                    onClick = { onSelectSitemapSpoke(spoke) },
                    modifier = Modifier
                      .offset(x = ox, y = oy)
                      .width(nodeBoxWidth)
                      .testTag("wheel_spoke_${spoke.name.lowercase(Locale.US)}"),
                  )
                }
              }
            }
          }
        }
      }

      // Live Scroll-Over Preview Pill (when scrubbing/hovering) OR Active Role Identity Summary (when idle)
      AnimatedContent(
        targetState = Pair(focusedIndex, effectiveMode),
        transitionSpec = {
          fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(120))
        },
        label = "wheel_live_preview_transition",
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp),
      ) { (previewIdx, mode) ->
        if (previewIdx != null) {
          val previewIcon: ImageVector
          val previewTitle: String
          val previewSubtitle: String
          val previewTone: IslandTone
          val actionHint: String

          if (mode == EmblemWheelMode.ROLE_SELECTOR) {
            val previewRole = IslandRole.entries[previewIdx]
            previewIcon = previewRole.icon
            previewTitle = previewRole.title
            previewSubtitle = previewRole.seatDescription
            previewTone = previewRole.tone
            actionHint = if (isScrubbing) "Release to switch" else "Tap to select"
          } else {
            val previewSpoke = EmblemSitemapSpoke.entries[previewIdx]
            previewIcon = previewSpoke.icon
            previewTitle = previewSpoke.title
            previewSubtitle = previewSpoke.subtitle
            previewTone = previewSpoke.tone
            actionHint = if (isScrubbing) "Release to open" else "Tap to open"
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = previewTone.badgeTint,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f)),
            shadowElevation = 4.dp,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("wheel_live_preview_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.22f),
                modifier = Modifier.size(38.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = previewIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = previewTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = previewSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.92f),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.22f),
              ) {
                Text(
                  text = actionHint,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
              }
            }
          }
        } else {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = activeRole.tone.softContainer,
            border = BorderStroke(1.dp, activeRole.tone.badgeTint.copy(alpha = 0.35f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("active_role_summary_card"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = activeRole.icon,
                  contentDescription = null,
                  tint = activeRole.tone.onSoftContainer,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = activeRole.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = activeRole.tone.onSoftContainer,
                  modifier = Modifier.weight(1f),
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.TouchApp,
                    contentDescription = null,
                    tint = activeRole.tone.onSoftContainer.copy(alpha = 0.72f),
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = "Glide rim",
                    style = MaterialTheme.typography.labelSmall,
                    color = activeRole.tone.onSoftContainer.copy(alpha = 0.78f),
                  )
                }
              }
              Text(
                text = activeRole.seatDescription,
                style = MaterialTheme.typography.bodySmall,
                color = activeRole.tone.onSoftContainer.copy(alpha = 0.90f),
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                activeRole.priorityHighlights.forEach { highlight ->
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.65f),
                  ) {
                    Text(
                      text = highlight,
                      style = MaterialTheme.typography.labelSmall,
                      color = activeRole.tone.onSoftContainer,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WheelRimOverlayButton(
  label: String,
  icon: ImageVector,
  tone: IslandTone,
  isSelected: Boolean,
  isHighlighted: Boolean,
  isDimmed: Boolean,
  onHoverChanged: (Boolean) -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val animatedScale by animateFloatAsState(
    targetValue = when {
      isHighlighted -> 1.18f
      isSelected -> 1.05f
      isDimmed -> 0.94f
      else -> 1.0f
    },
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "rim_button_scale",
  )

  val animatedAlpha by animateFloatAsState(
    targetValue = if (isDimmed) 0.72f else 1.0f,
    animationSpec = tween(durationMillis = 150),
    label = "rim_button_alpha",
  )

  val isEmphasized = isHighlighted || isSelected
  val frostedSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(3.dp),
    modifier = modifier
      .scale(animatedScale)
      .alpha(animatedAlpha)
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            val event = awaitPointerEvent()
            when (event.type) {
              PointerEventType.Enter -> onHoverChanged(true)
              PointerEventType.Exit -> onHoverChanged(false)
            }
          }
        }
      }
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(2.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = if (isEmphasized) tone.badgeTint else frostedSurface,
      border = BorderStroke(
        width = if (isHighlighted) 3.dp else if (isSelected) 2.5.dp else 1.5.dp,
        color = if (isEmphasized) Color.White else tone.badgeTint.copy(alpha = 0.85f),
      ),
      shadowElevation = if (isHighlighted) 10.dp else if (isSelected) 6.dp else 4.dp,
      modifier = Modifier.size(48.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (isEmphasized) Color.White else tone.badgeTint,
          modifier = Modifier.size(22.dp),
        )
      }
    }
    Surface(
      shape = RoundedCornerShape(9.dp),
      color = if (isEmphasized) tone.badgeTint else Color(0xE8FAF6EE),
      border = BorderStroke(
        width = 1.dp,
        color = if (isEmphasized) Color.White.copy(alpha = 0.85f) else tone.badgeTint.copy(alpha = 0.55f),
      ),
      shadowElevation = if (isHighlighted) 4.dp else 1.dp,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = if (isEmphasized) Color.White else Color(0xFF1C1B18),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
      )
    }
  }
}

@Composable
private fun WheelModeSegmentedToggle(
  mode: EmblemWheelMode,
  onSelectMode: (EmblemWheelMode) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      ModeSegmentChip(
        label = "Sitemap",
        icon = Icons.Filled.Explore,
        selected = mode == EmblemWheelMode.SITEMAP,
        onClick = { onSelectMode(EmblemWheelMode.SITEMAP) },
        testTagName = "wheel_mode_sitemap",
      )
      ModeSegmentChip(
        label = "Roles",
        icon = Icons.Filled.Groups,
        selected = mode == EmblemWheelMode.ROLE_SELECTOR,
        onClick = { onSelectMode(EmblemWheelMode.ROLE_SELECTOR) },
        testTagName = "wheel_mode_role_selector",
      )
    }
  }
}

@Composable
private fun ModeSegmentChip(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTagName: String,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
    modifier = Modifier
      .heightIn(min = 36.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag(testTagName),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/**
 * Global Quick Emblem Wheel Modal accessible from the TopAppBar emblem on every tab and sub-screen,
 * keeping role switching and the oversized rim-overlay sitemap consistent throughout every role.
 */
@Composable
fun QuickEmblemWheelDialog(
  activeRole: IslandRole,
  wheelMode: EmblemWheelMode,
  onSelectRole: (IslandRole) -> Unit,
  onSelectMode: (EmblemWheelMode) -> Unit,
  onSelectSitemapSpoke: (EmblemSitemapSpoke) -> Unit,
  onCenterEmblemClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = MaterialTheme.colorScheme.background,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 10.dp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 18.dp)
        .testTag("quick_emblem_wheel_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = "VERISCOPE EMBLEM HUB",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Role Selector & Dashboard Sitemap",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_quick_wheel_button"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Close Emblem Hub")
          }
        }

        VeriScopeEmblemWheel(
          activeRole = activeRole,
          wheelMode = wheelMode,
          isLoginMode = false,
          onSelectRole = onSelectRole,
          onSelectMode = onSelectMode,
          onSelectSitemapSpoke = { spoke ->
            onSelectSitemapSpoke(spoke)
            onDismiss()
          },
          onCenterEmblemClick = {
            onCenterEmblemClick()
            onDismiss()
          },
        )
      }
    }
  }
}
