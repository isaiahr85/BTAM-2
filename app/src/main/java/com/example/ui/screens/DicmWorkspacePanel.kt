package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DicmPhase
import com.example.data.OrchidlandDicmData
import com.example.ui.ForensicUiState
import com.example.ui.components.IslandTone
import com.example.ui.components.MalamaSubScreenHeroHeader
import com.example.ui.theme.AlertCritical
import com.example.ui.theme.AlertNormal
import com.example.ui.theme.AlertWarning
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrchidlandDicmWorkspace(
  forensicState: ForensicUiState,
  onSelectPhase: (DicmPhase) -> Unit,
  onToggleIsolateNode: (String) -> Unit,
  onResetIsolation: () -> Unit,
  onSpeakBriefing: (String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      DicmPhase.entries.forEach { phase ->
        FilterChip(
          selected = forensicState.dicmPhase == phase,
          onClick = { onSelectPhase(phase) },
          label = { Text("${phase.code} · ${phase.title}") },
          modifier = Modifier.testTag("dicm_phase_${phase.code.lowercase(Locale.US)}"),
        )
      }
      IconButton(
        onClick = {
          onSpeakBriefing(
            "Orchidland DICM ${forensicState.dicmPhase.title} Phase",
            forensicState.dicmPhase.subtitle,
          )
        },
        modifier = Modifier.testTag("dicm_speak_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read DICM briefing")
      }
    }

    when (forensicState.dicmPhase) {
      DicmPhase.DISSECT -> {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            MalamaSubScreenHeroHeader(
              eyebrow = "Orchidland DICM · Phase ${forensicState.dicmPhase.code}",
              title = "6 Task Agents × 6 Platform Nodes",
              subtitle = "Baseline terrain: ${OrchidlandDicmData.LOT_VACANCY_RANGE} · Spine: ${OrchidlandDicmData.ACCESS_SPINE}",
              icon = Icons.Filled.Hub,
              tone = IslandTone.PACIFIC,
              activeRole = forensicState.activeRole,
            )
          }
          items(OrchidlandDicmData.taskAgents, key = { it.code }) { agent ->
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("${agent.code} · ${agent.name}", style = MaterialTheme.typography.titleSmall)
                  Text(agent.domain, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Text("Signature: ${agent.signature}", style = MaterialTheme.typography.bodySmall)
                Text(
                  "Orchidland Exposure: ${agent.orchidlandVulnerability}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  "Mitigation: ${agent.countermeasure}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }
          items(OrchidlandDicmData.platformNodes, key = { it.id }) { node ->
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${node.id}: ${node.name} (${node.layer})", style = MaterialTheme.typography.titleSmall)
                Text("Dependency: ${node.dependency} · Risk: ${node.bottleneckRisk}", style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      }

      DicmPhase.IDENTIFY -> {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Ground Operations Baseline", style = MaterialTheme.typography.titleMedium)
                Text("• ${OrchidlandDicmData.LOT_VACANCY_RANGE}", style = MaterialTheme.typography.bodySmall)
                Text("• ${OrchidlandDicmData.ACCESS_SPINE}", style = MaterialTheme.typography.bodySmall)
                Text("• ${OrchidlandDicmData.FIRE_RESPONSE_UNIT}", style = MaterialTheme.typography.bodySmall)
              }
            }
          }
          items(OrchidlandDicmData.strategicFrameworks) { item ->
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${item.category} · ${item.title}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(item.detail, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }
      }

      DicmPhase.CORRELATE -> {
        val snapshot = forensicState.snaSnapshot
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("SNA Centrality & Bridge Analysis", style = MaterialTheme.typography.titleMedium)
                  }
                  OutlinedButton(
                    onClick = onResetIsolation,
                    modifier = Modifier.testTag("sna_reset_button"),
                  ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                  }
                }
                Text(
                  text = "Components: ${snapshot.connectedComponents} · Largest Cluster: ${(snapshot.largestComponentRatio * 100).toInt()}% · Active Edges: ${snapshot.activeEdgeCount}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                  text = "High-Degree Trap (${snapshot.highDegreeTrapNodeId ?: "None"}) looks noisy, whereas isolating Low-Degree Bridge (${snapshot.topBridgeNodeId ?: "None"}) splinters the network.",
                  style = MaterialTheme.typography.bodySmall,
                )

                val lineColor = MaterialTheme.colorScheme.outline
                val activeColor = MaterialTheme.colorScheme.primary
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                ) {
                  Canvas(modifier = Modifier.fillMaxSize()) {
                    val posMap = OrchidlandDicmData.snaNodes.associate { node ->
                      node.id to Offset(node.xNorm * size.width, node.yNorm * size.height)
                    }
                    OrchidlandDicmData.snaEdges.forEach { edge ->
                      val fromActive = edge.fromId !in forensicState.isolatedNodeIds
                      val toActive = edge.toId !in forensicState.isolatedNodeIds
                      val p1 = posMap[edge.fromId]
                      val p2 = posMap[edge.toId]
                      if (p1 != null && p2 != null) {
                        drawLine(
                          color = if (fromActive && toActive) lineColor else lineColor.copy(alpha = 0.16f),
                          start = p1,
                          end = p2,
                          strokeWidth = if (fromActive && toActive) 2.5f else 1f,
                        )
                      }
                    }
                    OrchidlandDicmData.snaNodes.forEach { node ->
                      val pt = posMap[node.id] ?: return@forEach
                      val isolated = node.id in forensicState.isolatedNodeIds
                      val nodeColor = when {
                        isolated -> Color.Gray.copy(alpha = 0.35f)
                        node.isBridgeNode -> AlertCritical
                        node.isHighDegreeTrap -> AlertWarning
                        else -> activeColor
                      }
                      drawCircle(nodeColor, radius = if (node.isBridgeNode) 15f else 11f, center = pt)
                    }
                  }
                }

                Text("Tap a node to simulate isolation (What-If Takedown):", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  OrchidlandDicmData.snaNodes.forEach { node ->
                    val isolated = node.id in forensicState.isolatedNodeIds
                    FilterChip(
                      selected = isolated,
                      onClick = { onToggleIsolateNode(node.id) },
                      label = { Text(node.id, style = MaterialTheme.typography.labelSmall) },
                      modifier = Modifier.testTag("sna_isolate_${node.id}"),
                    )
                  }
                }
              }
            }
          }
          items(snapshot.metrics, key = { it.node.id }) { m ->
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${m.node.id} · ${m.node.label}" + if (m.isIsolated) " [ISOLATED]" else "",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (m.node.isBridgeNode && !m.isIsolated) AlertCritical else MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = String.format(
                      Locale.US,
                      "Deg: %d | Betw: %.2f | Close: %.2f | Eig: %.2f",
                      m.degree,
                      m.betweennessNorm,
                      m.closenessNorm,
                      m.eigenvectorNorm,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Button(
                  onClick = { onToggleIsolateNode(m.node.id) },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                  Text(if (m.isIsolated) "Restore" else "Isolate", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }
      }

      DicmPhase.MITIGATE -> {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, AlertNormal.copy(alpha = 0.5f)),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("NIST CSF + Joint Targeting Cycle Guardrails", style = MaterialTheme.typography.titleMedium)
                Text(
                  "All tactical observations must pass statutory & biosecurity boundary verification before field dispatch.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          items(OrchidlandDicmData.legalGuardrails, key = { it.citation }) { rule ->
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Icon(
                    Icons.Filled.Gavel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(rule.citation, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text(rule.domain, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                  Text(rule.boundaryRule, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        }
      }
    }
  }
}
