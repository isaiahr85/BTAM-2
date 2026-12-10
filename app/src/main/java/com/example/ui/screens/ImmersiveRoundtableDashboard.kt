package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlanetaryModuleDestination
import com.example.model.PlanetaryOrbitalMode
import com.example.model.Roundtable3dCatalog
import com.example.model.Roundtable3dProjector
import com.example.model.RoundtableCameraState
import com.example.model.RoundtableLayer
import com.example.model.RoundtableNode
import com.example.ui.CommandSubTab
import com.example.ui.PrimaryDestination
import com.example.ui.components.Roundtable3dStage
import com.example.ui.components.layerIcon
import com.example.ui.components.satelliteAccentColor
import com.example.ui.components.satelliteIcon
import java.util.Locale

private enum class InsightsPanelTab(val label: String, val tag: String) {
  FOCUS("Inspector", "insights_tab_focus"),
  MILESTONES("Milestones", "insights_tab_milestones"),
  REGIONS("Regions", "insights_tab_regions"),
}

@Composable
fun ImmersiveRoundtableDashboard(
  isFullScreen: Boolean,
  onToggleFullScreen: (Boolean) -> Unit,
  onNavigateToCommandTab: (CommandSubTab) -> Unit,
  onOpenFullScreenMap: () -> Unit,
  modifier: Modifier = Modifier,
  initialAmbientMotionEnabled: Boolean = true,
  orbitalMode: PlanetaryOrbitalMode = PlanetaryOrbitalMode.COMMUNITY_NETWORK,
  onChangeOrbitalMode: ((PlanetaryOrbitalMode) -> Unit)? = null,
  onAmbientMotionPreferenceChanged: ((Boolean) -> Unit)? = null,
  reducedMotionEnabled: Boolean = false,
  onToggleReducedMotion: ((Boolean) -> Unit)? = null,
  initialFocusedNodeId: String? = null,
  onFocusedNodeChanged: ((String?) -> Unit)? = null,
  activeThreatCount: Int = 0,
  adsbTrackCount: Int = 0,
  secretCount: Int = 0,
  eonetHazardCount: Int = 0,
  onNavigateToPrimaryDestination: (PrimaryDestination) -> Unit = {},
  onOpenSecretManager: () -> Unit = {},
  onOpenAnonymousBystanderReport: () -> Unit = {},
) {
  if (isFullScreen) {
    BackHandler { onToggleFullScreen(false) }
  }

  var localOrbitalMode by rememberSaveable { mutableStateOf(orbitalMode) }
  LaunchedEffect(orbitalMode) {
    if (onChangeOrbitalMode != null) {
      localOrbitalMode = orbitalMode
    }
  }
  val activeOrbitalMode = if (onChangeOrbitalMode != null) orbitalMode else localOrbitalMode

  var focusedNodeId by rememberSaveable { mutableStateOf(initialFocusedNodeId) }
  var hoveredNodeId by remember { mutableStateOf<String?>(null) }
  var cameraTarget by remember { mutableStateOf(RoundtableCameraState()) }
  var visibleLayers by remember { mutableStateOf(RoundtableLayer.entries.toSet()) }
  var localAmbientEnabled by rememberSaveable { mutableStateOf(initialAmbientMotionEnabled) }
  LaunchedEffect(initialAmbientMotionEnabled) {
    if (onAmbientMotionPreferenceChanged != null) {
      localAmbientEnabled = initialAmbientMotionEnabled
    }
  }
  val ambientMotionEnabled = if (onAmbientMotionPreferenceChanged != null) {
    initialAmbientMotionEnabled
  } else {
    localAmbientEnabled
  }
  var isAmbientLive by remember { mutableStateOf(ambientMotionEnabled && !reducedMotionEnabled) }
  var activeInsightsTab by rememberSaveable { mutableStateOf(InsightsPanelTab.FOCUS) }
  var isCompactSheetExpanded by rememberSaveable { mutableStateOf(false) }

  // Restore saved focus cleanly when preferences hydrate
  LaunchedEffect(initialFocusedNodeId) {
    if (focusedNodeId == null && initialFocusedNodeId != null) {
      val savedNode = Roundtable3dCatalog.findNodeById(initialFocusedNodeId)
      if (savedNode != null && savedNode.orbitalMode == activeOrbitalMode) {
        focusedNodeId = savedNode.id
      }
    }
  }

  val displayedNodeId = hoveredNodeId ?: focusedNodeId
  val activeNode = remember(displayedNodeId, activeOrbitalMode) {
    Roundtable3dCatalog.findNodeById(displayedNodeId)?.takeIf { it.orbitalMode == activeOrbitalMode }
  }

  fun selectOrbitalMode(mode: PlanetaryOrbitalMode) {
    if (mode == activeOrbitalMode) return
    localOrbitalMode = mode
    onChangeOrbitalMode?.invoke(mode)
    focusedNodeId = null
    hoveredNodeId = null
    onFocusedNodeChanged?.invoke(null)
    cameraTarget = RoundtableCameraState()
    activeInsightsTab = InsightsPanelTab.FOCUS
  }

  fun focusOnNode(node: RoundtableNode?) {
    if (node != null && node.orbitalMode != activeOrbitalMode) {
      selectOrbitalMode(node.orbitalMode)
    }
    focusedNodeId = node?.id
    onFocusedNodeChanged?.invoke(node?.id)
    if (node != null) {
      if (node.orbitalMode == PlanetaryOrbitalMode.COMMUNITY_NETWORK && node.layer !in visibleLayers) {
        visibleLayers = visibleLayers + node.layer
      }
      cameraTarget = Roundtable3dProjector.computeFocusCamera(node)
      activeInsightsTab = InsightsPanelTab.FOCUS
    } else {
      cameraTarget = RoundtableCameraState()
    }
  }

  fun launchNodeAction(node: RoundtableNode) {
    if (isFullScreen) onToggleFullScreen(false)
    when (node.moduleDestination) {
      PlanetaryModuleDestination.FULL_SCREEN_MAP -> onOpenFullScreenMap()
      PlanetaryModuleDestination.SAT_FEED -> onNavigateToPrimaryDestination(PrimaryDestination.SAT_FEED)
      PlanetaryModuleDestination.RADAR_CATALOG -> onNavigateToPrimaryDestination(PrimaryDestination.CATALOG)
      PlanetaryModuleDestination.THREATS_CONSOLE -> onNavigateToCommandTab(CommandSubTab.THREATS)
      PlanetaryModuleDestination.FORENSIC_LAB -> onNavigateToPrimaryDestination(PrimaryDestination.LAB)
      PlanetaryModuleDestination.INTEL_HUB -> onNavigateToPrimaryDestination(PrimaryDestination.INTEL)
      PlanetaryModuleDestination.SECRET_VAULT -> onOpenSecretManager()
      PlanetaryModuleDestination.ANONYMOUS_SAFETY -> onOpenAnonymousBystanderReport()
      PlanetaryModuleDestination.COMMAND_SUBTAB -> {
        if (node.opensFullScreenMap) {
          onOpenFullScreenMap()
        } else {
          onNavigateToCommandTab(node.linkedCommandTab)
        }
      }
    }
  }

  val colorScheme = MaterialTheme.colorScheme
  val isDarkSurface = colorScheme.background.red < 0.25f

  val containerModifier = modifier
    .fillMaxSize()
    .background(colorScheme.background)
    .let { m -> if (isFullScreen) m.windowInsetsPadding(WindowInsets.safeDrawing) else m }
    .testTag(if (isFullScreen) "fullscreen_roundtable_dashboard" else "immersive_roundtable_dashboard")

  BoxWithConstraints(modifier = containerModifier) {
    val isWideLayout = maxWidth >= 720.dp

    if (isWideLayout) {
      Row(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier = Modifier
            .weight(0.64f)
            .fillMaxHeight(),
        ) {
          PlanetaryStageWithHud(
            orbitalMode = activeOrbitalMode,
            visibleLayers = visibleLayers,
            focusedNodeId = focusedNodeId,
            hoveredNodeId = hoveredNodeId,
            cameraTarget = cameraTarget,
            ambientMotionEnabled = ambientMotionEnabled,
            reducedMotionEnabled = reducedMotionEnabled,
            isAmbientLive = isAmbientLive,
            isFullScreen = isFullScreen,
            activeThreatCount = activeThreatCount,
            adsbTrackCount = adsbTrackCount,
            secretCount = secretCount,
            eonetHazardCount = eonetHazardCount,
            onSelectOrbitalMode = ::selectOrbitalMode,
            onSelectNode = ::focusOnNode,
            onHoverNode = { hoveredNodeId = it?.id },
            onUserCameraGesture = { cameraTarget = it },
            onAmbientStatusChanged = { isAmbientLive = it },
            onToggleLayer = { layer ->
              val next = if (layer in visibleLayers && visibleLayers.size > 1) {
                visibleLayers - layer
              } else {
                visibleLayers + layer
              }
              visibleLayers = next
            },
            onToggleAmbient = {
              val next = !ambientMotionEnabled
              localAmbientEnabled = next
              onAmbientMotionPreferenceChanged?.invoke(next)
            },
            onToggleReducedMotion = onToggleReducedMotion?.let { cb ->
              { cb(!reducedMotionEnabled) }
            },
            onResetView = { focusOnNode(null) },
            onToggleFullScreen = { onToggleFullScreen(!isFullScreen) },
            onFocusNodeById = { id -> focusOnNode(Roundtable3dCatalog.findNodeById(id)) },
          )
        }

        // Wide holographic side inspector pane
        Surface(
          color = colorScheme.surface.copy(alpha = if (isDarkSurface) 0.90f else 0.95f),
          tonalElevation = 4.dp,
          border = BorderStroke(1.dp, colorScheme.outlineVariant),
          modifier = Modifier
            .weight(0.36f)
            .fillMaxHeight()
            .testTag("roundtable_insights_panel"),
        ) {
          SynchronizedMissionPanelContent(
            orbitalMode = activeOrbitalMode,
            activeNode = activeNode,
            isHoverPreview = hoveredNodeId != null && hoveredNodeId != focusedNodeId,
            activeTab = activeInsightsTab,
            activeThreatCount = activeThreatCount,
            adsbTrackCount = adsbTrackCount,
            secretCount = secretCount,
            eonetHazardCount = eonetHazardCount,
            onSelectTab = { activeInsightsTab = it },
            onFocusNodeById = { id -> focusOnNode(Roundtable3dCatalog.findNodeById(id)) },
            onClearFocus = { focusOnNode(null) },
            onLaunchNode = ::launchNodeAction,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    } else {
      // Compact / Phone layout: Full-viewport 3D planetary hub + dynamic context-aware glassmorphic panel
      Box(modifier = Modifier.fillMaxSize()) {
        PlanetaryStageWithHud(
          orbitalMode = activeOrbitalMode,
          visibleLayers = visibleLayers,
          focusedNodeId = focusedNodeId,
          hoveredNodeId = hoveredNodeId,
          cameraTarget = cameraTarget,
          ambientMotionEnabled = ambientMotionEnabled,
          reducedMotionEnabled = reducedMotionEnabled,
          isAmbientLive = isAmbientLive,
          isFullScreen = isFullScreen,
          activeThreatCount = activeThreatCount,
          adsbTrackCount = adsbTrackCount,
          secretCount = secretCount,
          eonetHazardCount = eonetHazardCount,
          onSelectOrbitalMode = ::selectOrbitalMode,
          onSelectNode = ::focusOnNode,
          onHoverNode = { hoveredNodeId = it?.id },
          onUserCameraGesture = { cameraTarget = it },
          onAmbientStatusChanged = { isAmbientLive = it },
          onToggleLayer = { layer ->
            val next = if (layer in visibleLayers && visibleLayers.size > 1) {
              visibleLayers - layer
            } else {
              visibleLayers + layer
            }
            visibleLayers = next
          },
          onToggleAmbient = {
            val next = !ambientMotionEnabled
            localAmbientEnabled = next
            onAmbientMotionPreferenceChanged?.invoke(next)
          },
          onToggleReducedMotion = onToggleReducedMotion?.let { cb ->
            { cb(!reducedMotionEnabled) }
          },
          onResetView = { focusOnNode(null) },
          onToggleFullScreen = { onToggleFullScreen(!isFullScreen) },
          onFocusNodeById = { id -> focusOnNode(Roundtable3dCatalog.findNodeById(id)) },
        )

        Column(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Context-Aware Glassmorphic Satellite Card — appears ONLY when a satellite is hovered or selected!
          AnimatedVisibility(
            visible = activeNode != null && !isCompactSheetExpanded,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
          ) {
            activeNode?.let { node ->
              GlassmorphicSatelliteContextCard(
                node = node,
                isDarkSurface = isDarkSurface,
                isHoverPreview = hoveredNodeId != null && hoveredNodeId != focusedNodeId,
                onDismiss = {
                  hoveredNodeId = null
                  focusOnNode(null)
                },
                onFocusConnectedNode = { id -> focusOnNode(Roundtable3dCatalog.findNodeById(id)) },
                onLaunchNode = { launchNodeAction(node) },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("planetary_context_card"),
              )
            }
          }

          // Compact Mission Status & Expandable Command Insights Drawer
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = colorScheme.surface.copy(alpha = if (isDarkSurface) 0.88f else 0.94f),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(
              1.dp,
              if (isDarkSurface) colorScheme.primary.copy(alpha = 0.28f) else colorScheme.outlineVariant,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .animateContentSize(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
              )
              .testTag("roundtable_insights_panel"),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { isCompactSheetExpanded = !isCompactSheetExpanded }
                  .padding(horizontal = 14.dp, vertical = 10.dp)
                  .testTag("roundtable_insights_expand_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = activeNode?.let { "${it.title} · ${it.statusBadge}" }
                      ?: if (activeOrbitalMode == PlanetaryOrbitalMode.APP_MODULES) {
                        "AI Mission Control · Tap an Orbiting Satellite"
                      } else {
                        "AlohaIsaiah Community Network · 14 Circles"
                      },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = colorScheme.onSurface,
                  )
                  Text(
                    text = activeNode?.let { "${it.metricLabel}: ${it.metricValue}" }
                      ?: "Threats: $activeThreatCount · ADS-B: $adsbTrackCount · Vault: $secretCount · NASA/NOAA Live",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = colorScheme.onSurfaceVariant,
                  )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                  shape = CircleShape,
                  color = colorScheme.primaryContainer,
                  modifier = Modifier.size(36.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = if (isCompactSheetExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                      contentDescription = if (isCompactSheetExpanded) "Collapse mission panel" else "Expand mission panel",
                      tint = colorScheme.onPrimaryContainer,
                    )
                  }
                }
              }

              if (isCompactSheetExpanded) {
                HorizontalDivider(color = colorScheme.outlineVariant)
                SynchronizedMissionPanelContent(
                  orbitalMode = activeOrbitalMode,
                  activeNode = activeNode,
                  isHoverPreview = false,
                  activeTab = activeInsightsTab,
                  activeThreatCount = activeThreatCount,
                  adsbTrackCount = adsbTrackCount,
                  secretCount = secretCount,
                  eonetHazardCount = eonetHazardCount,
                  onSelectTab = { activeInsightsTab = it },
                  onFocusNodeById = { id -> focusOnNode(Roundtable3dCatalog.findNodeById(id)) },
                  onClearFocus = { focusOnNode(null) },
                  onLaunchNode = ::launchNodeAction,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlanetaryStageWithHud(
  orbitalMode: PlanetaryOrbitalMode,
  visibleLayers: Set<RoundtableLayer>,
  focusedNodeId: String?,
  hoveredNodeId: String?,
  cameraTarget: RoundtableCameraState,
  ambientMotionEnabled: Boolean,
  reducedMotionEnabled: Boolean,
  isAmbientLive: Boolean,
  isFullScreen: Boolean,
  activeThreatCount: Int,
  adsbTrackCount: Int,
  secretCount: Int,
  eonetHazardCount: Int,
  onSelectOrbitalMode: (PlanetaryOrbitalMode) -> Unit,
  onSelectNode: (RoundtableNode?) -> Unit,
  onHoverNode: (RoundtableNode?) -> Unit,
  onUserCameraGesture: (RoundtableCameraState) -> Unit,
  onAmbientStatusChanged: (Boolean) -> Unit,
  onToggleLayer: (RoundtableLayer) -> Unit,
  onToggleAmbient: () -> Unit,
  onToggleReducedMotion: (() -> Unit)?,
  onResetView: () -> Unit,
  onToggleFullScreen: () -> Unit,
  onFocusNodeById: (String) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val isDarkSurface = colorScheme.background.red < 0.25f
  val glassBg = colorScheme.surface.copy(alpha = if (isDarkSurface) 0.82f else 0.90f)
  val glassBorder = if (isDarkSurface) colorScheme.primary.copy(alpha = 0.26f) else colorScheme.outlineVariant

  Box(modifier = Modifier.fillMaxSize()) {
    Roundtable3dStage(
      visibleLayers = visibleLayers,
      focusedNodeId = focusedNodeId,
      hoveredNodeId = hoveredNodeId,
      cameraTarget = cameraTarget,
      ambientMotionEnabled = ambientMotionEnabled,
      reducedMotionEnabled = reducedMotionEnabled,
      orbitalMode = orbitalMode,
      onSelectNode = onSelectNode,
      onHoverNode = onHoverNode,
      onUserCameraGesture = onUserCameraGesture,
      onAmbientStatusChanged = onAmbientStatusChanged,
      modifier = Modifier.fillMaxSize(),
    )

    // Top Mission-Control HUD: Switchable Orbital Mode + Orbit Controls + Context Strip
    Column(
      modifier = Modifier
        .align(Alignment.TopStart)
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Switchable Orbital Mode Pill (App Modules <-> Community Network)
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = glassBg,
          border = BorderStroke(1.dp, glassBorder),
          tonalElevation = 2.dp,
        ) {
          Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PlanetaryOrbitalMode.entries.forEach { mode ->
              val selected = orbitalMode == mode
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) colorScheme.primary else Color.Transparent,
                modifier = Modifier
                  .heightIn(min = 36.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .clickable { onSelectOrbitalMode(mode) }
                  .testTag(
                    if (mode == PlanetaryOrbitalMode.APP_MODULES) {
                      "orbital_mode_modules_chip"
                    } else {
                      "orbital_mode_community_chip"
                    },
                  ),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = if (mode == PlanetaryOrbitalMode.APP_MODULES) {
                      Icons.Filled.Apps
                    } else {
                      Icons.Filled.Groups
                    },
                    contentDescription = null,
                    tint = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text = mode.shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }

        // Right Orbital Controls: Ambient Play/Pause + Reduced Motion + Reset + Full-Viewport
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = CircleShape,
            color = glassBg,
            border = BorderStroke(1.dp, glassBorder),
            tonalElevation = 2.dp,
          ) {
            IconButton(
              onClick = onToggleAmbient,
              modifier = Modifier
                .size(44.dp)
                .testTag("roundtable_ambient_toggle_button"),
            ) {
              Icon(
                imageVector = if (ambientMotionEnabled && !reducedMotionEnabled && isAmbientLive) {
                  Icons.Filled.PlayCircle
                } else {
                  Icons.Filled.PauseCircle
                },
                contentDescription = if (ambientMotionEnabled && !reducedMotionEnabled) {
                  "Pause planetary orbit animation"
                } else {
                  "Resume planetary orbit animation"
                },
                tint = if (ambientMotionEnabled && !reducedMotionEnabled && isAmbientLive) {
                  colorScheme.primary
                } else {
                  colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp),
              )
            }
          }

          if (onToggleReducedMotion != null) {
            Surface(
              shape = CircleShape,
              color = if (reducedMotionEnabled) colorScheme.secondaryContainer else glassBg,
              border = BorderStroke(1.dp, glassBorder),
              tonalElevation = 2.dp,
            ) {
              IconButton(
                onClick = onToggleReducedMotion,
                modifier = Modifier
                  .size(44.dp)
                  .testTag("planetary_reduced_motion_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Speed,
                  contentDescription = if (reducedMotionEnabled) {
                    "Disable reduced motion"
                  } else {
                    "Enable reduced motion"
                  },
                  tint = if (reducedMotionEnabled) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(19.dp),
                )
              }
            }
          }

          Surface(
            shape = CircleShape,
            color = glassBg,
            border = BorderStroke(1.dp, glassBorder),
            tonalElevation = 2.dp,
          ) {
            IconButton(
              onClick = onResetView,
              modifier = Modifier
                .size(44.dp)
                .testTag("roundtable_reset_camera_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.CenterFocusStrong,
                contentDescription = "Reset 3D planetary camera view",
                tint = colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Surface(
            shape = CircleShape,
            color = colorScheme.primaryContainer.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.4f)),
            tonalElevation = 2.dp,
          ) {
            IconButton(
              onClick = onToggleFullScreen,
              modifier = Modifier
                .size(44.dp)
                .testTag("roundtable_fullscreen_toggle_button"),
            ) {
              Icon(
                imageVector = if (isFullScreen) Icons.Filled.CloseFullscreen else Icons.Filled.OpenInFull,
                contentDescription = if (isFullScreen) "Exit full-viewport planetary hub" else "Expand full-viewport 3D planetary hub",
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      // Context Strip: Live Telemetry Pills (App Modules mode) OR Layer Elevation Chips (Community Network mode)
      if (orbitalMode == PlanetaryOrbitalMode.APP_MODULES) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TelemetryStatusPill(
            label = "Watch",
            value = activeThreatCount.toString(),
            accent = colorScheme.error,
            glassBg = glassBg,
            onClick = { onFocusNodeById("mod_watch_ops") },
            tag = "telemetry_pill_threats",
          )
          TelemetryStatusPill(
            label = "ADS-B",
            value = if (adsbTrackCount > 0) "$adsbTrackCount live" else "Ready",
            accent = colorScheme.secondary,
            glassBg = glassBg,
            onClick = { onFocusNodeById("mod_geospatial_map") },
            tag = "telemetry_pill_adsb",
          )
          TelemetryStatusPill(
            label = "Sat/Radar",
            value = if (eonetHazardCount > 0) "$eonetHazardCount alerts" else "NASA+NOAA",
            accent = colorScheme.primary,
            glassBg = glassBg,
            onClick = { onFocusNodeById("mod_satellite_feeds") },
            tag = "telemetry_pill_sat",
          )
          TelemetryStatusPill(
            label = "Vault",
            value = if (secretCount > 0) "$secretCount keys" else "Encrypted",
            accent = colorScheme.tertiary,
            glassBg = glassBg,
            onClick = { onFocusNodeById("mod_secret_vault") },
            tag = "telemetry_pill_vault",
          )
        }
      } else {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          RoundtableLayer.entries.forEach { layer ->
            val active = layer in visibleLayers
            FilterChip(
              selected = active,
              onClick = { onToggleLayer(layer) },
              leadingIcon = {
                Icon(
                  imageVector = layerIcon(layer),
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                )
              },
              label = {
                Text(
                  text = layer.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                containerColor = glassBg,
                selectedContainerColor = colorScheme.primary,
                selectedLabelColor = colorScheme.onPrimary,
                selectedLeadingIconColor = colorScheme.onPrimary,
              ),
              modifier = Modifier.testTag("roundtable_layer_chip_${layer.name.lowercase(Locale.US)}"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TelemetryStatusPill(
  label: String,
  value: String,
  accent: Color,
  glassBg: Color,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = glassBg,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
    modifier = Modifier
      .heightIn(min = 34.dp)
      .clip(RoundedCornerShape(999.dp))
      .clickable(onClick = onClick)
      .testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(7.dp)
          .clip(CircleShape)
          .background(accent),
      )
      Text(
        text = "$label:",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

/**
 * Context-aware glassmorphic / holographic card shown dynamically when a satellite node is hovered or tapped.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlassmorphicSatelliteContextCard(
  node: RoundtableNode,
  isDarkSurface: Boolean,
  isHoverPreview: Boolean,
  onDismiss: () -> Unit,
  onFocusConnectedNode: (String) -> Unit,
  onLaunchNode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val accent = satelliteAccentColor(node, isDarkSurface)
  val connectedEdges = remember(node.id) { Roundtable3dCatalog.connectedEdgesFor(node.id) }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = colorScheme.surface.copy(alpha = if (isDarkSurface) 0.90f else 0.95f),
    border = BorderStroke(1.4.dp, accent.copy(alpha = if (isDarkSurface) 0.62f else 0.48f)),
    shadowElevation = 14.dp,
    modifier = modifier.testTag("focused_node_insights_${node.id}"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(
              accent.copy(alpha = if (isDarkSurface) 0.14f else 0.08f),
              Color.Transparent,
            ),
          ),
        )
        .padding(14.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = accent.copy(alpha = if (isDarkSurface) 0.22f else 0.14f),
              border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = satelliteIcon(node.iconType),
                  contentDescription = null,
                  tint = accent,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = node.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  color = colorScheme.onSurface,
                  modifier = Modifier.weight(1f, fill = false),
                )
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = accent.copy(alpha = if (isDarkSurface) 0.24f else 0.14f),
                ) {
                  Text(
                    text = if (isHoverPreview) "Preview" else node.statusBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text = "${node.subtitle} · ${node.metricValue}",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(36.dp)
              .testTag("planetary_context_close_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Dismiss satellite details",
              tint = colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        Text(
          text = node.storySummary,
          style = MaterialTheme.typography.bodySmall,
          color = colorScheme.onSurface,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
          lineHeight = 18.sp,
        )

        if (connectedEdges.isNotEmpty()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            connectedEdges.take(4).forEach { edge ->
              val targetId = if (edge.fromId == node.id) edge.toId else edge.fromId
              val targetNode = Roundtable3dCatalog.findNodeById(targetId) ?: return@forEach
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .clickable { onFocusConnectedNode(targetNode.id) }
                  .testTag("connected_node_chip_${targetNode.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = satelliteIcon(targetNode.iconType),
                    contentDescription = null,
                    tint = satelliteAccentColor(targetNode, isDarkSurface),
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = targetNode.shortTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }

        Button(
          onClick = onLaunchNode,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = if (isDarkSurface) Color(0xFF06161C) else Color.White,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("focused_node_open_module_button"),
        ) {
          Text(
            text = node.actionLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.width(6.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SynchronizedMissionPanelContent(
  orbitalMode: PlanetaryOrbitalMode,
  activeNode: RoundtableNode?,
  isHoverPreview: Boolean,
  activeTab: InsightsPanelTab,
  activeThreatCount: Int,
  adsbTrackCount: Int,
  secretCount: Int,
  eonetHazardCount: Int,
  onSelectTab: (InsightsPanelTab) -> Unit,
  onFocusNodeById: (String) -> Unit,
  onClearFocus: () -> Unit,
  onLaunchNode: (RoundtableNode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val isDarkSurface = colorScheme.background.red < 0.25f

  Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      InsightsPanelTab.entries.forEach { tab ->
        FilterChip(
          selected = activeTab == tab,
          onClick = { onSelectTab(tab) },
          label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
          modifier = Modifier.testTag(tab.tag),
        )
      }
    }

    Spacer(Modifier.height(10.dp))

    AnimatedContent(
      targetState = Triple(activeTab, activeNode?.id, orbitalMode),
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "planetary_insights_transition",
      modifier = Modifier
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState()),
    ) { (tab, _, mode) ->
      when (tab) {
        InsightsPanelTab.FOCUS -> {
          if (activeNode != null) {
            GlassmorphicSatelliteContextCard(
              node = activeNode,
              isDarkSurface = isDarkSurface,
              isHoverPreview = isHoverPreview,
              onDismiss = onClearFocus,
              onFocusConnectedNode = onFocusNodeById,
              onLaunchNode = { onLaunchNode(activeNode) },
              modifier = Modifier.fillMaxWidth(),
            )
          } else {
            MissionHubOverviewSection(
              orbitalMode = mode,
              activeThreatCount = activeThreatCount,
              adsbTrackCount = adsbTrackCount,
              secretCount = secretCount,
              eonetHazardCount = eonetHazardCount,
              isDarkSurface = isDarkSurface,
              onFocusNodeById = onFocusNodeById,
            )
          }
        }
        InsightsPanelTab.MILESTONES -> {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Featured Programs & Milestones",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Roundtable3dCatalog.milestones.forEach { milestone ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onFocusNodeById(milestone.linkedNodeId) }
                  .testTag("milestone_card_${milestone.id}"),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = milestone.title,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.weight(1f),
                    )
                    Text(
                      text = "${(milestone.progress * 100).toInt()}%",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = colorScheme.primary,
                    )
                  }
                  LinearProgressIndicator(
                    progress = { milestone.progress },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(RoundedCornerShape(4.dp)),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = milestone.region,
                      style = MaterialTheme.typography.bodySmall,
                      color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = milestone.statusLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
        }
        InsightsPanelTab.REGIONS -> {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Hawaiʻi Island Regional Engagement",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Roundtable3dCatalog.regionalMetrics.forEach { metric ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onFocusNodeById(metric.linkedNodeId) }
                  .testTag("region_metric_card_${metric.id}"),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = metric.regionName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    Text(
                      text = "${(metric.engagementRatio * 100).toInt()}%",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = colorScheme.primary,
                    )
                  }
                  LinearProgressIndicator(
                    progress = { metric.engagementRatio },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(5.dp)
                      .clip(RoundedCornerShape(4.dp)),
                  )
                  Text(
                    text = "${metric.activeCircles} Care Circles · ${metric.stewardsCount} Stewards — ${metric.focusHighlight}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MissionHubOverviewSection(
  orbitalMode: PlanetaryOrbitalMode,
  activeThreatCount: Int,
  adsbTrackCount: Int,
  secretCount: Int,
  eonetHazardCount: Int,
  isDarkSurface: Boolean,
  onFocusNodeById: (String) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = if (orbitalMode == PlanetaryOrbitalMode.APP_MODULES) {
        "AlohaIsaiah (AI) Command Pulse"
      } else {
        "Mālama Hawaiʻi Community Network"
      },
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "Drag or pinch the 3D planet to orbit, and tap or hover any glowing satellite orb to reveal its contextual mission card and quick actions.",
      style = MaterialTheme.typography.bodySmall,
      color = colorScheme.onSurfaceVariant,
      lineHeight = 18.sp,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (orbitalMode == PlanetaryOrbitalMode.APP_MODULES) {
        QuickStatCard(activeThreatCount.toString(), "Threats", Modifier.weight(1f))
        QuickStatCard(if (adsbTrackCount > 0) "$adsbTrackCount" else "Live", "Airspace", Modifier.weight(1f))
        QuickStatCard(if (eonetHazardCount > 0) "$eonetHazardCount" else "GOES", "Satellites", Modifier.weight(1f))
        QuickStatCard(secretCount.toString(), "Vault", Modifier.weight(1f))
      } else {
        QuickStatCard("14", "Care Circles", Modifier.weight(1f))
        QuickStatCard("388", "Stewards", Modifier.weight(1f))
        QuickStatCard("5", "Districts", Modifier.weight(1f))
      }
    }

    Text(
      text = if (orbitalMode == PlanetaryOrbitalMode.APP_MODULES) {
        "Orbiting Modules · Tap to Focus"
      } else {
        "Featured Stories · Tap to Focus"
      },
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
    )

    val spotlightNodes = remember(orbitalMode) {
      if (orbitalMode == PlanetaryOrbitalMode.APP_MODULES) {
        Roundtable3dCatalog.appModuleNodes
      } else {
        listOf(
          "part_kupuna_wahine",
          "init_care_circles",
          "init_coastal_watch",
          "reg_puna_orchidland",
          "reg_hilo_bay",
        ).mapNotNull { Roundtable3dCatalog.findNodeById(it) }
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      spotlightNodes.forEach { item ->
        val accent = satelliteAccentColor(item, isDarkSurface)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = accent.copy(alpha = if (isDarkSurface) 0.16f else 0.10f),
          border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onFocusNodeById(item.id) }
            .testTag("spotlight_focus_chip_${item.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = satelliteIcon(item.iconType),
              contentDescription = null,
              tint = accent,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = item.shortTitle,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuickStatCard(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}
