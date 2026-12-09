package com.example.btam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.BtamBriefingUiState
import com.example.bystander.BystanderQueueItem
import com.example.bystander.BystanderTriageStatus
import com.example.model.IslandRole
import com.example.ui.components.IslandTone
import com.example.ui.components.MalamaSubScreenHeroHeader
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BtamDashboardPanel(
  caseRecord: BtamCaseRecord,
  briefingState: BtamBriefingUiState,
  parsedSignalCount: Int,
  onRequestAiBriefing: () -> Unit,
  onLogReassessment: () -> Unit,
  onSyncWebhookSignals: () -> Unit,
  onLocateConvergenceOnMap: (Double, Double) -> Unit,
  modifier: Modifier = Modifier,
  activeRole: IslandRole = IslandRole.COMMUNITY_MEDIATOR,
  bystanderQueue: List<BystanderQueueItem> = emptyList(),
  onPromoteAnonymousReport: (BystanderQueueItem) -> Unit = {},
  onReplyToAnonymousReport: (String, String) -> Unit = { _, _ -> },
  onOpenAnonymousBystanderReport: () -> Unit = {},
) {
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier
      .fillMaxSize()
      .testTag("btam_dashboard_panel"),
  ) {
    item(key = "btam-malama-banner") {
      MalamaSubScreenHeroHeader(
        eyebrow = "Behavioral Threat ID · Section X",
        title = "BTAM Prevention Ecosystem",
        subtitle = "Non-punitive behavioral assessment, early supportive care, and multidisciplinary de-escalation.",
        icon = Icons.Filled.Shield,
        tone = IslandTone.KOA,
        activeRole = activeRole,
      )
    }

    // 1. 6-Phase Progress & NTAC Triage Header
    item(key = "btam-header") {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "BTAM Section X · Digital Ecosystem",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Phase ${caseRecord.currentPhase.order}/6: ${caseRecord.currentPhase.title}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            val concern = caseRecord.behavioralAssessment?.concernLevel
            Surface(
              color = when (concern) {
                RiskConcernLevel.IMMINENT_EMERGENCY, RiskConcernLevel.HIGH_URGENT ->
                  MaterialTheme.colorScheme.errorContainer
                RiskConcernLevel.MODERATE_ELEVATED -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.secondaryContainer
              },
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = concern?.name?.replace('_', ' ') ?: "PENDING",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          LinearProgressIndicator(
            progress = { caseRecord.currentPhase.order / 6f },
            modifier = Modifier.fillMaxWidth(),
          )

          Text(
            text = "NTAC Inquiry Tier: ${caseRecord.inquiryTier.name.replace('_', ' ')} · ${caseRecord.reports.size} Authorized Reports · ${caseRecord.reassessmentHistory.size} Phase-6 Checkpoints",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Text(
            text = "Governance Guardrail: Prevention-oriented multidisciplinary assessment; no demographic profiling or deterministic prediction.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onRequestAiBriefing,
              enabled = briefingState !is BtamBriefingUiState.Streaming,
              modifier = Modifier.testTag("btam_run_gemini_briefing_button"),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (briefingState is BtamBriefingUiState.Streaming) "Analyzing..." else "Run Gemini Briefing")
            }
            OutlinedButton(
              onClick = onLogReassessment,
              modifier = Modifier.testTag("btam_phase6_reassess_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Phase 6 Reassess")
            }
            OutlinedButton(
              onClick = onSyncWebhookSignals,
              modifier = Modifier.testTag("btam_sync_webhooks_button"),
            ) {
              Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Sync Webhooks ($parsedSignalCount)")
            }
          }
        }
      }
    }

    // 2. Live Firebase AI Logic Gemini Briefing Card
    if (briefingState !is BtamBriefingUiState.Idle) {
      item(key = "btam-gemini-briefing") {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("btam_gemini_briefing_card"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when (briefingState) {
              is BtamBriefingUiState.Streaming -> {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  Text(
                    "${briefingState.statusLabel} (${briefingState.receivedChars} chars)",
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }
              is BtamBriefingUiState.Error -> {
                Text(
                  "Gemini Briefing Unavailable",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.error,
                )
                Text(briefingState.message, style = MaterialTheme.typography.bodySmall)
              }
              is BtamBriefingUiState.Success -> {
                val b = briefingState.briefing
                Text(
                  "Gemini BTAM Briefing (${briefingState.modelUsed})",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(b.behavioralSignificanceSummary, style = MaterialTheme.typography.bodySmall)
                if (b.aiEcosystemAssessment.isNotBlank()) {
                  Text(
                    "AI Ecosystem: ${b.aiEcosystemAssessment}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (b.attributionUncertaintyNotes.isNotBlank()) {
                  Text(
                    "Attribution Caveat: ${b.attributionUncertaintyNotes}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
                b.recommendedSupportiveInterventions.forEach { rec ->
                  Text("• $rec", style = MaterialTheme.typography.bodySmall)
                }
              }
              BtamBriefingUiState.Idle -> Unit
            }
          }
        }
      }
    }

    // 2.5 Anonymous Bystander Intake Queue (Zero-Collection Sanitized Reports)
    item(key = "btam-anonymous-intake-header") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("btam_anonymous_intake_section"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.PrivacyTip,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Anonymous Bystander Intake Queue (${bystanderQueue.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
        OutlinedButton(
          onClick = onOpenAnonymousBystanderReport,
          modifier = Modifier
            .heightIn(min = 40.dp)
            .testTag("btam_open_bystander_portal_button"),
        ) {
          Text("Zero-Collection Portal", style = MaterialTheme.typography.labelSmall)
        }
      }
    }

    if (bystanderQueue.isEmpty()) {
      item(key = "btam-anonymous-intake-empty") {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "No incoming anonymous bystander reports in this session.",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "Reports submitted through the Zero-Collection Portal arrive stripped of reporter UID, IP, GPS, and photo EXIF metadata. Analysts can post anonymous follow-up questions or promote reports into the BTAM assessment cycle.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(bystanderQueue, key = { "bystander-${it.payload.receiptHashSha256}" }) { item ->
        val shortHash = item.payload.receiptHashSha256.take(8)
        var questionDraft by remember(item.payload.receiptHashSha256) { mutableStateOf("") }
        val isEmergency = item.triageStatus == BystanderTriageStatus.IMMINENT_EMERGENCY_FLAGGED
        val isPromoted = item.triageStatus == BystanderTriageStatus.PROMOTED_TO_BTAM

        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isEmergency) {
              MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            } else {
              MaterialTheme.colorScheme.surface
            },
          ),
          border = BorderStroke(
            1.dp,
            if (isEmergency) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("btam_bystander_card_$shortHash"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = item.payload.concernCategory.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
              Surface(
                color = when (item.triageStatus) {
                  BystanderTriageStatus.IMMINENT_EMERGENCY_FLAGGED -> MaterialTheme.colorScheme.errorContainer
                  BystanderTriageStatus.PROMOTED_TO_BTAM -> MaterialTheme.colorScheme.primaryContainer
                  BystanderTriageStatus.PENDING_BTAM_TRIAGE -> MaterialTheme.colorScheme.tertiaryContainer
                },
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = item.triageStatus.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = when (item.triageStatus) {
                    BystanderTriageStatus.IMMINENT_EMERGENCY_FLAGGED -> MaterialTheme.colorScheme.onErrorContainer
                    BystanderTriageStatus.PROMOTED_TO_BTAM -> MaterialTheme.colorScheme.onPrimaryContainer
                    BystanderTriageStatus.PENDING_BTAM_TRIAGE -> MaterialTheme.colorScheme.onTertiaryContainer
                  },
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }

            Text(
              text = item.payload.incidentDescription,
              style = MaterialTheme.typography.bodySmall,
            )

            val metaParts = buildList {
              add("Receipt Hash: $shortHash…")
              add("Zero Reporter Identity")
              item.payload.voluntarilyMentionedLocation?.let { add("Site: $it") }
              if (item.payload.sanitizedAttachmentsBase64.isNotEmpty()) {
                add("${item.payload.sanitizedAttachmentsBase64.size} EXIF-Stripped Photo(s)")
              }
              add("${item.messages.size} Two-Way Message(s)")
            }
            Text(
              text = metaParts.joinToString(" · "),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (item.messages.isNotEmpty()) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item.messages.takeLast(3).forEach { msg ->
                  Surface(
                    color = if (msg.fromBtamTeam) {
                      MaterialTheme.colorScheme.secondaryContainer
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "${if (msg.fromBtamTeam) "BTAM Team" else "Anonymous Bystander"}: ${msg.body}",
                      style = MaterialTheme.typography.bodySmall,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = questionDraft,
                onValueChange = { questionDraft = it },
                placeholder = { Text("Ask anonymous follow-up question...") },
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .testTag("btam_question_input_$shortHash"),
              )
              OutlinedButton(
                onClick = {
                  val cleaned = questionDraft.trim()
                  if (cleaned.length >= 2) {
                    onReplyToAnonymousReport(item.payload.receiptHashSha256, cleaned)
                    questionDraft = ""
                  }
                },
                enabled = questionDraft.trim().length >= 2,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btam_send_question_$shortHash"),
              ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send anonymous question", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Ask")
              }
            }

            Button(
              onClick = { onPromoteAnonymousReport(item) },
              enabled = !isPromoted,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btam_promote_bystander_$shortHash"),
            ) {
              Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isPromoted) "Promoted into BTAM Assessment Cycle" else "Promote to BTAM Case")
            }
          }
        }
      }
    }

    // 3. AI-Augmented Behavioral Screening
    item(key = "btam-ai-heading") {
      Text(
        "AI-Augmented Behavioral Screening",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
    }
    items(caseRecord.aiScreenings, key = { "screen-${it.accountId}" }) { screening ->
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            "${screening.accountId} · ${screening.classification.name.replace('_', ' ')}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
          )
          screening.aiCategory?.let { cat ->
            Text(
              "Category: ${cat.name.replace('_', ' ')} (${cat.btamConsideration})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Text(screening.rationale, style = MaterialTheme.typography.bodySmall)
        }
      }
    }

    // 4. Network-Aware BTAM Analysis (Brandes Centrality + Civil-Liberties Guardrail)
    item(key = "btam-net-heading") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
          "Network-Aware BTAM Analysis",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
    items(caseRecord.networkAssessments.take(5), key = { "net-${it.accountId}" }) { node ->
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            String.format(
              Locale.US,
              "%s · Betweenness %.2f | Influence %.2f | Activity %d",
              node.accountId,
              node.betweennessCentrality,
              node.influenceScore,
              node.activityCount,
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            node.roles.forEach { role ->
              AssistChip(
                onClick = {},
                label = { Text(role.name.replace('_', ' '), style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          Text(node.preventionOpportunityNotes, style = MaterialTheme.typography.bodySmall)
          Text(
            node.civilLibertiesNotice,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 5. Spatiotemporal Convergence Points (Linked to GeoOS Map)
    if (caseRecord.convergencePoints.isNotEmpty()) {
      item(key = "btam-conv-heading") {
        Text(
          "Spatiotemporal Convergence Points",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
      }
      items(caseRecord.convergencePoints, key = { "conv-${it.centerLatitude}-${it.centerLongitude}" }) { point ->
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                String.format(
                  Locale.US,
                  "Score %.2f · %d correlated events",
                  point.convergenceScore,
                  point.correlatedEvents.size,
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              OutlinedButton(
                onClick = { onLocateConvergenceOnMap(point.centerLatitude, point.centerLongitude) },
                modifier = Modifier.testTag("btam_locate_convergence_button"),
              ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("View on Map")
              }
            }
            point.recommendedActions.forEach { action ->
              Text("• $action", style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }

    // 6. Phase 5: Prevention-Focused Management Plan
    item(key = "btam-plan-heading") {
      Text(
        "Management & Intervention Plan (Prevention-Focused)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
    }
    items(caseRecord.managementPlan, key = { "plan-${it.type}-${it.ownerRole}" }) { intervention ->
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            "${intervention.type.name.replace('_', ' ')} — ${intervention.ownerRole}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
          )
          Text(intervention.description, style = MaterialTheme.typography.bodySmall)
          Text(
            "Timeline: ${intervention.targetDateIso} · Status: ${intervention.status}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}
