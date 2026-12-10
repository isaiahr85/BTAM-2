package com.example.watch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.bystander.BystanderQueueItem
import com.example.bystander.BystanderTriageStatus
import com.example.ui.components.IslandTone
import com.example.ui.components.MalamaSubScreenHeroHeader
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiAgencyWatchDashboardPanel(
  watchState: MultiAgencyWatchState,
  coopPostureLabel: String,
  bystanderQueue: List<BystanderQueueItem>,
  onScrapeLiveFeeds: (String?) -> Unit,
  onIngestSocialPayload: (String) -> Unit,
  onSelectCategory: (WatchCategory?) -> Unit,
  onRunGeminiWatchBriefing: () -> Unit,
  onLocateOnMap: (Double, Double) -> Unit,
  onOpenAnonymousBystanderReport: () -> Unit,
  onPromoteAnonymousReport: (BystanderQueueItem) -> Unit,
  onReplyToAnonymousReport: (String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var customFeedOrPayload by remember { mutableStateOf("") }
  var activeReplyHash by remember { mutableStateOf<String?>(null) }
  var replyDraft by remember { mutableStateOf("") }

  val visibleItems = remember(watchState.scrapedItems, watchState.selectedCategory) {
    val cat = watchState.selectedCategory
    if (cat == null) watchState.scrapedItems else watchState.scrapedItems.filter { it.watchCategory == cat }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("watch_ops_dashboard_panel"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Multi-Agency Watch & AI Scraper Hero Header
    item(key = "watch-hero") {
      MalamaSubScreenHeroHeader(
        eyebrow = "Multi-Agency Watch Desk · Posture: $coopPostureLabel",
        title = "Anti-Terror Watch & AI Social Scraper",
        subtitle = "Correlates public social streams, digital/roadway traffic monitors, RF anomalies, and zero-collection bystander reports.",
        icon = Icons.Filled.Security,
        tone = IslandTone.LEHUA,
      )
    }

    // 2. Live Scraper & Gemini AI Briefing Controls
    item(key = "watch-scraper-controls") {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "AI-Infused Social Media Scraper & Feed Ingest",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = watchState.lastScrapeSummary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = {
                val url = customFeedOrPayload.trim().takeIf { it.startsWith("https://") }
                onScrapeLiveFeeds(url)
              },
              enabled = !watchState.isScraping,
              modifier = Modifier
                .weight(1f)
                .testTag("watch_scrape_live_button"),
            ) {
              if (watchState.isScraping) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              } else {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              }
              Spacer(Modifier.width(6.dp))
              Text(if (watchState.isScraping) "Scraping..." else "Scrape Live Feeds")
            }

            OutlinedButton(
              onClick = onRunGeminiWatchBriefing,
              enabled = watchState.briefingState !is WatchBriefingUiState.Streaming,
              modifier = Modifier
                .weight(1f)
                .testTag("watch_run_gemini_briefing_button"),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Gemini Watch Brief")
            }
          }

          OutlinedTextField(
            value = customFeedOrPayload,
            onValueChange = { customFeedOrPayload = it },
            label = { Text("HTTPS Feed URL, Facebook/Telegram JSON, or Field Post") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("watch_payload_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                if (customFeedOrPayload.isNotBlank()) {
                  onIngestSocialPayload(customFeedOrPayload)
                  customFeedOrPayload = ""
                }
              },
              modifier = Modifier
                .weight(1f)
                .testTag("watch_ingest_payload_button"),
            ) {
              Text("Parse & Triage Input")
            }
            OutlinedButton(
              onClick = onOpenAnonymousBystanderReport,
              modifier = Modifier
                .weight(1f)
                .testTag("watch_open_bystander_button"),
            ) {
              Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Zero-PII Tip")
            }
          }
        }
      }
    }

    // 3. Gemini AI Watch Briefing Result Card
    when (val bState = watchState.briefingState) {
      is WatchBriefingUiState.Idle -> Unit
      is WatchBriefingUiState.Streaming -> item(key = "watch-brief-stream") {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(
              text = "${bState.statusLabel} (${bState.receivedChars} chars)",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
      is WatchBriefingUiState.Error -> item(key = "watch-brief-error") {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Gemini Watch Briefing error: ${bState.message}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
      is WatchBriefingUiState.Success -> item(key = "watch-brief-success") {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("watch_gemini_briefing_card"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Gemini Multi-Agency Watch Briefing (${bState.modelUsed})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(bState.briefing.watchSummary, style = MaterialTheme.typography.bodySmall)
            if (bState.briefing.elevatedWatchIndicators.isNotEmpty()) {
              Text("Watch Indicators", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              bState.briefing.elevatedWatchIndicators.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
              }
            }
            if (bState.briefing.criticalInfrastructureRisks.isNotEmpty()) {
              Text("Critical Infrastructure Risks", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              bState.briefing.criticalInfrastructureRisks.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
              }
            }
            if (bState.briefing.multiAgencyActions.isNotEmpty()) {
              Text("Multi-Agency Actions", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              bState.briefing.multiAgencyActions.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
              text = "Corroboration & Privacy Note: ${bState.briefing.corroborationCaveats}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // 4. Digital Traffic & RF Signal Monitor Matrix
    item(key = "watch-digital-traffic") {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("digital_traffic_monitor_card"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.Traffic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = "Digital Traffic & RF Signal Monitor",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          watchState.trafficAnomalies.forEach { anomaly ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "${anomaly.domain} · ${anomaly.riskLevel.label.uppercase(Locale.US)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(anomaly.statusLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                  Text(
                    text = anomaly.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                OutlinedButton(
                  onClick = { onLocateOnMap(anomaly.latitude, anomaly.longitude) },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                  Icon(Icons.Filled.LocationOn, contentDescription = "Locate on map", modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Map", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }
      }
    }

    // 5. Anonymous Bystander Zero-Collection Intake Queue (Watch Desk Triage)
    item(key = "watch-bystander-queue") {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("watch_bystander_queue_card"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Zero-Collection Bystander Queue (${bystanderQueue.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Icon(Icons.Filled.CellTower, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          }
          if (bystanderQueue.isEmpty()) {
            Text(
              text = "No incoming anonymous tips in current session. Bystanders can submit zero-PII hazard or suspicious-activity reports with 1 km grid snap and 5-min quantization.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            bystanderQueue.forEach { item ->
              val hash = item.payload.receiptHashSha256
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "${item.payload.concernCategory.label} · ${item.triageStatus.label}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (item.payload.isEmergencyImminent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                  )
                  Text(item.payload.incidentDescription, style = MaterialTheme.typography.bodySmall)
                  item.payload.voluntarilyMentionedLocation?.let { loc ->
                    Text("Voluntary Location Ref: $loc", style = MaterialTheme.typography.labelSmall)
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.triageStatus != BystanderTriageStatus.PROMOTED_TO_WATCH_CASE) {
                      Button(
                        onClick = { onPromoteAnonymousReport(item) },
                        modifier = Modifier.testTag("watch_promote_bystander_${hash.take(8)}"),
                      ) {
                        Text("Promote to Watch", style = MaterialTheme.typography.labelSmall)
                      }
                    }
                    OutlinedButton(
                      onClick = { activeReplyHash = if (activeReplyHash == hash) null else hash },
                    ) {
                      Text("Two-Way Ask", style = MaterialTheme.typography.labelSmall)
                    }
                  }
                  if (activeReplyHash == hash) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it },
                        label = { Text("Anonymous follow-up question") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                      )
                      Button(
                        onClick = {
                          if (replyDraft.isNotBlank()) {
                            onReplyToAnonymousReport(hash, replyDraft)
                            replyDraft = ""
                            activeReplyHash = null
                          }
                        },
                      ) {
                        Text("Send")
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

    // 6. Category Filters + Scraped Social & Watch Signals Feed
    item(key = "watch-category-filters") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = watchState.selectedCategory == null,
          onClick = { onSelectCategory(null) },
          label = { Text("All (${watchState.scrapedItems.size})") },
        )
        WatchCategory.entries.forEach { cat ->
          FilterChip(
            selected = watchState.selectedCategory == cat,
            onClick = { onSelectCategory(if (watchState.selectedCategory == cat) null else cat) },
            label = { Text(cat.label) },
          )
        }
      }
    }

    if (visibleItems.isEmpty()) {
      item(key = "watch-empty-feed") {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("No Scraped Watch Signals Yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
              text = "Tap 'Scrape Live Feeds' to pull public Hawaiʻi advisories and social streams, or paste a Facebook/Telegram webhook payload above.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(visibleItems, key = { it.id }) { item ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("watch_signal_${item.id}"),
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
                text = "${item.sourcePlatform} · ${item.watchCategory.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${item.riskLevel.label.uppercase(Locale.US)} (${item.riskScore})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (item.riskScore >= 66) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
              )
            }
            Text(item.headline, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
              text = item.excerpt,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              item.matchedIndicators.forEach { tag ->
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                  Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }
            if (item.latitude != null && item.longitude != null) {
              Spacer(Modifier.height(2.dp))
              OutlinedButton(
                onClick = { onLocateOnMap(item.latitude, item.longitude) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Locate on Hawaiʻi Map", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }
    }
  }
}
