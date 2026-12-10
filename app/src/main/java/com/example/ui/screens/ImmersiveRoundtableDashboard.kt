package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Roundtable3dCatalog
import com.example.model.Roundtable3dProjector
import com.example.model.RoundtableCameraState
import com.example.model.RoundtableLayer
import com.example.model.RoundtableNode
import com.example.ui.CommandSubTab
import com.example.ui.components.Roundtable3dStage
import com.example.ui.components.layerIcon
import java.util.Locale

private enum class InsightsPanelTab(val label: String, val tag: String) {
  FOCUS("Story & Links", "insights_tab_focus"),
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
) {
  if (isFullScreen) {
    BackHandler { onToggleFullScreen(false) }
  }

  var focusedNodeId by rememberSaveable { mutableStateOf<String?>(null) }
  var cameraTarget by remember { mutableStateOf(RoundtableCameraState()) }
  var visibleLayers by remember { mutableStateOf(RoundtableLayer.entries.toSet()) }
  var ambientMotionEnabled by rememberSaveable { mutableStateOf(initialAmbientMotionEnabled) }
  var isAmbientLive by remember { mutableStateOf(initialAmbientMotionEnabled) }
  var activeInsightsTab by rememberSaveable { mutableStateOf(InsightsPanelTab.FOCUS) }
  var isCompactSheetExpanded by rememberSaveable { mutableStateOf(false) }

  val focusedNode = remember(focusedNodeId) {
    Roundtable3dCatalog.findNodeById(focusedNodeId)
  }

  fun focusOnNode(node: RoundtableNode?) {
    focusedNodeId = node?.id
    if (node != null) {
      // Ensure node's layer is visible so camera focuses cleanly
      if (node.layer !in visibleLayers) {
        visibleLayers = visibleLayers + node.layer
      }
      cameraTarget = Roundtable3dProjector.computeFocusCamera(node)
      activeInsightsTab = InsightsPanelTab.FOCUS
    } else {
      cameraTarget = RoundtableCameraState()
    }
  }

  val containerModifier = modifier
    .fillMaxSize()
    .background(MaterialTheme.colorScheme.background)
    .let { m -> if (isFullScreen) m.windowInsetsPadding(WindowInsets.safeDrawing) else m }
    .testTag(if (isFullScreen) "fullscreen_roundtable_dashboard" else "immersive_roundtable_dashboard")

  BoxWithConstraints(modifier = containerModifier) {
    val isWideLayout = maxWidth >= 720.dp

    if (isWideLayout) {
      Row(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier = Modifier
            .weight(0.62f)
            .fillMaxHeight(),
        ) {
          RoundtableStageWithHud(
            visibleLayers = visibleLayers,
            focusedNodeId = focusedNodeId,
            cameraTarget = cameraTarget,
            ambientMotionEnabled = ambientMotionEnabled,
            isAmbientLive = isAmbientLive,
            isFullScreen = isFullScreen,
            onSelectNode = ::focusOnNode,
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
            onToggleAmbient = { ambientMotionEnabled = !ambientMotionEnabled },
            onResetView = { focusOnNode(null) },
            onToggleFullScreen = { onToggleFullScreen(!isFullScreen) },
          )
        }

        Surface(
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
          tonalElevation = 3.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .weight(0.38f)
            .fillMaxHeight()
            .testTag("roundtable_insights_panel"),
        ) {
          SynchronizedInsightsContent(
            focusedNode = focusedNode,
            activeTab = activeInsightsTab,
            onSelectTab = { activeInsightsTab = it },
            onFocusNodeById = { id -> focusOnNode(Roundtable3dCatalog.findNodeById(id)) },
            onClearFocus = { focusOnNode(null) },
            onOpenNodeModule = { node ->
              if (isFullScreen) onToggleFullScreen(false)
              if (node.opensFullScreenMap) {
                onOpenFullScreenMap()
              } else {
                onNavigateToCommandTab(node.linkedCommandTab)
              }
            },
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    } else {
      // Mobile / Compact: Near-3D stage spans full viewport with synchronized frosted bottom insights deck
      Box(modifier = Modifier.fillMaxSize()) {
        RoundtableStageWithHud(
          visibleLayers = visibleLayers,
          focusedNodeId = focusedNodeId,
          cameraTarget = cameraTarget,
          ambientMotionEnabled = ambientMotionEnabled,
          isAmbientLive = isAmbientLive,
          isFullScreen = isFullScreen,
          onSelectNode = ::focusOnNode,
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
          onToggleAmbient = { ambientMotionEnabled = !ambientMotionEnabled },
          onResetView = { focusOnNode(null) },
          onToggleFullScreen = { onToggleFullScreen(!isFullScreen) },
        )

        Surface(
          shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
          tonalElevation = 6.dp,
          shadowElevation = 12.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .animateContentSize(
              animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
            )
            .testTag("roundtable_insights_panel"),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            // Drag handle + synchronized summary header row
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { isCompactSheetExpanded = !isCompactSheetExpanded }
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("roundtable_insights_expand_button"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = focusedNode?.let { "${it.layer.label} · ${it.title}" }
                    ?: "Community Roundtable Insights",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = focusedNode?.let { "${it.metricLabel}: ${it.metricValue} · ${it.locationLabel}" }
                    ?: "14 Care Circles · 388 Stewards · Tap any node or expand",
                  style = MaterialTheme.typography.bodySmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.width(8.dp))
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = if (isCompactSheetExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                    contentDescription = if (isCompactSheetExpanded) "Collapse insights panel" else "Expand insights panel",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }

            if (isCompactSheetExpanded) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              SynchronizedInsightsContent(
                focusedNode = focusedNode,
                activeTab = activeInsightsTab,
                onSelectTab = { activeInsightsTab = it },
                onFocusNodeById = { id -> focusOnNode(Roundtable3dCatalog.findNodeById(id)) },
                onClearFocus = { focusOnNode(null) },
                onOpenNodeModule = { node ->
                  if (isFullScreen) onToggleFullScreen(false)
                  if (node.opensFullScreenMap) {
                    onOpenFullScreenMap()
                  } else {
                    onNavigateToCommandTab(node.linkedCommandTab)
                  }
                },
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

@Composable
private fun RoundtableStageWithHud(
  visibleLayers: Set<RoundtableLayer>,
  focusedNodeId: String?,
  cameraTarget: RoundtableCameraState,
  ambientMotionEnabled: Boolean,
  isAmbientLive: Boolean,
  isFullScreen: Boolean,
  onSelectNode: (RoundtableNode?) -> Unit,
  onUserCameraGesture: (RoundtableCameraState) -> Unit,
  onAmbientStatusChanged: (Boolean) -> Unit,
  onToggleLayer: (RoundtableLayer) -> Unit,
  onToggleAmbient: () -> Unit,
  onResetView: () -> Unit,
  onToggleFullScreen: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    Roundtable3dStage(
      visibleLayers = visibleLayers,
      focusedNodeId = focusedNodeId,
      cameraTarget = cameraTarget,
      ambientMotionEnabled = ambientMotionEnabled,
      onSelectNode = onSelectNode,
      onUserCameraGesture = onUserCameraGesture,
      onAmbientStatusChanged = onAmbientStatusChanged,
      modifier = Modifier.fillMaxSize(),
    )

    // Top Floating Controls HUD: Ambient Status + Layer Filter Pills + Camera Reset & Full-Viewport Toggle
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
        // Ambient motion live badge + toggle
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          tonalElevation = 2.dp,
          modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onToggleAmbient)
            .testTag("roundtable_ambient_toggle_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = if (ambientMotionEnabled && isAmbientLive) {
                Icons.Filled.PlayCircle
              } else {
                Icons.Filled.PauseCircle
              },
              contentDescription = "Toggle gentle ambient roundtable motion",
              tint = if (ambientMotionEnabled && isAmbientLive) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = when {
                !ambientMotionEnabled -> "Ambient Paused"
                isAmbientLive -> "Ambient Orbit"
                else -> "Exploring · Auto-Resume"
              },
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        // Camera reset + Full-Viewport toggle buttons
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                contentDescription = "Reset 3D camera to full roundtable view",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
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
                contentDescription = if (isFullScreen) "Exit full-viewport roundtable" else "Expand full-viewport 3D roundtable",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      // Layer elevation filter strip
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
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.testTag("roundtable_layer_chip_${layer.name.lowercase(Locale.US)}"),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SynchronizedInsightsContent(
  focusedNode: RoundtableNode?,
  activeTab: InsightsPanelTab,
  onSelectTab: (InsightsPanelTab) -> Unit,
  onFocusNodeById: (String) -> Unit,
  onClearFocus: () -> Unit,
  onOpenNodeModule: (RoundtableNode) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
    // Synchronized tab selector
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
      targetState = Pair(activeTab, focusedNode?.id),
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "roundtable_insights_transition",
      modifier = Modifier
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState()),
    ) { (tab, _) ->
      when (tab) {
        InsightsPanelTab.FOCUS -> {
          if (focusedNode != null) {
            FocusedNodeInsightsSection(
              node = focusedNode,
              onFocusConnectedNode = onFocusNodeById,
              onClearFocus = onClearFocus,
              onOpenNodeModule = { onOpenNodeModule(focusedNode) },
            )
          } else {
            OverviewPulseInsightsSection(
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
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                      color = MaterialTheme.colorScheme.primary,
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
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = milestone.statusLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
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
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        tint = MaterialTheme.colorScheme.primary,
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
                      color = MaterialTheme.colorScheme.primary,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun FocusedNodeInsightsSection(
  node: RoundtableNode,
  onFocusConnectedNode: (String) -> Unit,
  onClearFocus: () -> Unit,
  onOpenNodeModule: () -> Unit,
) {
  val connectedEdges = remember(node.id) {
    Roundtable3dCatalog.connectedEdgesFor(node.id)
  }

  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.testTag("focused_node_insights_${node.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = node.tone.softContainer,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = layerIcon(node.layer),
            contentDescription = null,
            tint = node.tone.badgeTint,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "${node.layer.label} · ${node.locationLabel}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = node.tone.onSoftContainer,
          )
        }
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onClearFocus)
          .testTag("insights_clear_focus_button"),
      ) {
        Text(
          text = "Overview",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }

    Text(
      text = node.title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.ExtraBold,
      color = MaterialTheme.colorScheme.onSurface,
    )

    // Key Impact Metric Callout
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = node.tone.softContainer.copy(alpha = 0.65f),
      border = BorderStroke(1.dp, node.tone.badgeTint.copy(alpha = 0.35f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = node.metricLabel,
            style = MaterialTheme.typography.labelSmall,
            color = node.tone.onSoftContainer,
          )
          Text(
            text = node.metricValue,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = node.tone.badgeTint,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.TrendingUp,
          contentDescription = null,
          tint = node.tone.badgeTint,
          modifier = Modifier.size(22.dp),
        )
      }
    }

    Text(
      text = node.storySummary,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
      lineHeight = 19.sp,
    )
    Text(
      text = node.stewardshipNote,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (connectedEdges.isNotEmpty()) {
      Text(
        text = "Connected Community Web (${connectedEdges.size})",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        connectedEdges.forEach { edge ->
          val targetId = if (edge.fromId == node.id) edge.toId else edge.fromId
          val targetNode = Roundtable3dCatalog.findNodeById(targetId) ?: return@forEach
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, targetNode.tone.badgeTint.copy(alpha = 0.45f)),
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .clickable { onFocusConnectedNode(targetNode.id) }
              .testTag("connected_node_chip_${targetNode.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = layerIcon(targetNode.layer),
                contentDescription = null,
                tint = targetNode.tone.badgeTint,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "${targetNode.shortTitle} · ${edge.relationLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    Button(
      onClick = onOpenNodeModule,
      shape = RoundedCornerShape(12.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = node.tone.badgeTint,
        contentColor = Color.White,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("focused_node_open_module_button"),
    ) {
      Text(
        text = if (node.opensFullScreenMap) "Open Live Geospatial Map" else "Open ${node.linkedCommandTab.label}",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewPulseInsightsSection(
  onFocusNodeById: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = "Mālama Hawaiʻi Roundtable Pulse",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "Drag the near-3D roundtable to explore depth layers and glowing relationships, or tap any participant, program, or district below to fly the camera directly there.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      lineHeight = 18.sp,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QuickStatCard("14", "Care Circles", Modifier.weight(1f))
      QuickStatCard("388", "Stewards", Modifier.weight(1f))
      QuickStatCard("5", "Districts", Modifier.weight(1f))
    }

    Text(
      text = "Featured Stories · Tap to Focus",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
    )
    val spotlightIds = listOf(
      "part_kupuna_wahine",
      "init_care_circles",
      "init_coastal_watch",
      "reg_puna_orchidland",
      "reg_hilo_bay",
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      spotlightIds.mapNotNull { Roundtable3dCatalog.findNodeById(it) }.forEach { item ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = item.tone.softContainer,
          border = BorderStroke(1.dp, item.tone.badgeTint.copy(alpha = 0.4f)),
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
              imageVector = layerIcon(item.layer),
              contentDescription = null,
              tint = item.tone.badgeTint,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = item.shortTitle,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = item.tone.onSoftContainer,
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
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
