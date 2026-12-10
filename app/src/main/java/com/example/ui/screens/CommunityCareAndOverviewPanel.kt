package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EmblemSitemapSpoke
import com.example.model.EmblemWheelMode
import com.example.model.IslandRole
import com.example.model.ThreatSector
import com.example.model.ThreatSeverity
import com.example.ui.CommandSubTab
import com.example.ui.ForensicUiState
import com.example.ui.components.EditorialActionRowCard
import com.example.ui.components.EditorialSectionEyebrow
import com.example.ui.components.IslandSignatureTile
import com.example.ui.components.IslandTone
import com.example.ui.components.MalamaMountainWaveHeroCard
import com.example.ui.components.MalamaSubScreenHeroHeader
import com.example.ui.components.MalamaSurfaceCard
import com.example.ui.components.VeriScopeEmblemWheel

data class IslandDialogueItem(
  val id: String,
  val title: String,
  val scheduleAndLocation: String,
  val facilitatorNote: String,
  val focusTag: String,
)

data class IslandCareCircle(
  val id: String,
  val district: String,
  val title: String,
  val schedule: String,
  val membersCount: Int,
  val focus: String,
)

data class IslandCrisisResource(
  val id: String,
  val name: String,
  val subtitle: String,
  val dialNumber: String,
  val displayNumber: String,
)

object MalamaCommunityCatalog {
  val dialogues = listOf(
    IslandDialogueItem(
      id = "dlg-kona-youth",
      title = "Kona Circle: Youth & Kūpuna Safety",
      scheduleAndLocation = "Today, 2:30 PM · Kailua-Kona",
      facilitatorNote = "Open community dialogue on early support & family check-ins.",
      focusTag = "Care Circle",
    ),
    IslandDialogueItem(
      id = "dlg-waimea-watch",
      title = "Waimea Roundtable: Multi-Agency Watch & COOP Drill",
      scheduleAndLocation = "Tomorrow, 10:00 AM · Waimea Community Center",
      facilitatorNote = "Emergency comms continuity, LoRa relay readiness & bystander reporting.",
      focusTag = "Watch & COOP",
    ),
    IslandDialogueItem(
      id = "dlg-hilo-resilience",
      title = "Hilo Roundtable: Early Intervention & Care",
      scheduleAndLocation = "Tomorrow, 2:00 PM · Hilo Bayfront Pavilion",
      facilitatorNote = "Connecting Puna, Orchidland & Hilo neighbors with care resources.",
      focusTag = "Island Care",
    ),
  )

  val careCircles = listOf(
    IslandCareCircle("cc-hilo", "Hilo & East Hawaiʻi", "Hilo Bayfront Care Circle", "Tuesdays · 5:30 PM", 38, "Kūpuna check-ins, youth mentorship & calm mediation"),
    IslandCareCircle("cc-puna", "Puna & Orchidland", "Orchidland Neighbor Resilience Circle", "Wednesdays · 4:00 PM", 44, "Community safety watch, digital literacy & mutual aid"),
    IslandCareCircle("cc-kona", "West Hawaiʻi", "Kailua-Kona Ohana Support Circle", "Thursdays · 2:30 PM", 29, "Youth counseling pathways & non-punitive crisis de-escalation"),
    IslandCareCircle("cc-waimea", "North Hawaiʻi", "Waimea & Kohala Prevention Roundtable", "Saturdays · 10:00 AM", 25, "School & workplace behavioral early-intervention workshops"),
  )

  val crisisResources = listOf(
    IslandCrisisResource(
      id = "res-988",
      name = "988 Suicide & Crisis Lifeline",
      subtitle = "Free, confidential 24/7 crisis support across Hawaiʻi Island (call or text 988).",
      dialNumber = "988",
      displayNumber = "988",
    ),
    IslandCrisisResource(
      id = "res-hawaii-cares",
      name = "Hawaiʻi CARES 988 Neighbor Island Line",
      subtitle = "24/7 local behavioral health, crisis mobile outreach & care coordination.",
      dialNumber = "8007536879",
      displayNumber = "1-800-753-6879",
    ),
    IslandCrisisResource(
      id = "res-211",
      name = "Aloha United Way 211 Community Care",
      subtitle = "24/7 referrals to kūpuna care, shelter, counseling & family support programs.",
      dialNumber = "211",
      displayNumber = "211",
    ),
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MalamaCommandOverviewPanel(
  forensicState: ForensicUiState,
  activeThreatCount: Int,
  rsvpedDialogueIds: Set<String>,
  onSelectCommandTab: (CommandSubTab) -> Unit,
  onToggleDialogueRsvp: (String) -> Unit,
  onOpenFullScreenMap: () -> Unit,
  onRequestCommunityCare: () -> Unit,
  onSelectRole: (IslandRole) -> Unit = {},
  onSelectWheelMode: (EmblemWheelMode) -> Unit = {},
  onSelectSitemapSpoke: (EmblemSitemapSpoke) -> Unit = {},
  onOpenRolePrimaryAction: () -> Unit = { onSelectCommandTab(forensicState.activeRole.primaryCommandTab) },
) {
  val activeRole = forensicState.activeRole
  val adaptiveLayout = com.example.ui.theme.LocalAdaptiveLayout.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("malama_overview_panel"),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    com.example.ui.theme.AdaptiveTwoPaneLayout(
      leftWeight = 0.96f,
      rightWeight = 1.04f,
      spacing = 18.dp,
      modifier = if (adaptiveLayout.isExpanded) Modifier.testTag("overview_tablet_two_pane") else Modifier,
      left = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          // 1. Large Circular Emblem Hub Wheel: Dual-Mode Main Dashboard Sitemap & Role Selector
          VeriScopeEmblemWheel(
            activeRole = activeRole,
            wheelMode = forensicState.emblemWheelMode,
            isLoginMode = false,
            onSelectRole = onSelectRole,
            onSelectMode = onSelectWheelMode,
            onSelectSitemapSpoke = onSelectSitemapSpoke,
            onCenterEmblemClick = onOpenRolePrimaryAction,
            modifier = Modifier.testTag("dashboard_emblem_wheel"),
          )

          // 2. Role-Tailored Orbital / Mountain & Pacific Wave Hero Card
          MalamaMountainWaveHeroCard(
            title = activeRole.heroHeadline,
            leadLine = activeRole.heroLeadLine,
            description = activeRole.heroDescription,
            ctaLabel = activeRole.heroCtaLabel,
            onCtaClick = onOpenRolePrimaryAction,
            ctaTestTag = "overview_join_roundtable_button",
          )
        }
      },
      right = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          // 3. Signature 2x2 Tactical Tonal Grid
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              IslandSignatureTile(
                title = "14 Care Circles",
                subtitle = "Active Big Island roundtables",
                icon = Icons.Filled.Diversity3,
                tone = IslandTone.SAGE,
                onClick = { onSelectCommandTab(CommandSubTab.COMMUNITY_CARE) },
                modifier = Modifier.weight(1f),
                testTagName = "overview_tile_care_circles",
              )
              IslandSignatureTile(
                title = "Watch & AI Scraper",
                subtitle = "Anti-terror & traffic monitor",
                icon = Icons.Filled.Shield,
                tone = IslandTone.KOA,
                onClick = { onSelectCommandTab(CommandSubTab.WATCH_OPS) },
                modifier = Modifier.weight(1f),
                testTagName = "overview_tile_watch_ops",
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              IslandSignatureTile(
                title = "Orchidland DICM",
                subtitle = "Network & resilience map",
                icon = Icons.Filled.Hub,
                tone = IslandTone.PACIFIC,
                onClick = { onSelectCommandTab(CommandSubTab.DICM) },
                modifier = Modifier.weight(1f),
                testTagName = "overview_tile_dicm",
              )
              IslandSignatureTile(
                title = "Community Care",
                subtitle = "Resources, shield & youth care",
                icon = Icons.Filled.VolunteerActivism,
                tone = IslandTone.LEHUA,
                onClick = { onSelectCommandTab(CommandSubTab.COMMUNITY_CARE) },
                modifier = Modifier.weight(1f),
                testTagName = "overview_tile_resources",
              )
            }
          }

          // 4. UPCOMING DIALOGUES grouped card (prominently paired on tablets)
          EditorialSectionEyebrow("Upcoming Dialogues")

          val rsvpActiveContainer = IslandTone.SAGE.resolvedSoftContainer()
          val rsvpActiveBorder = IslandTone.SAGE.resolvedBadgeTint()
          val rsvpActiveText = IslandTone.SAGE.resolvedOnSoftContainer()

          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column {
              MalamaCommunityCatalog.dialogues.forEachIndexed { idx, dialogue ->
                val isGoing = dialogue.id in rsvpedDialogueIds
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleDialogueRsvp(dialogue.id) }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("dialogue_row_${dialogue.id}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = dialogue.title,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = dialogue.scheduleAndLocation,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isGoing) rsvpActiveContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                      1.dp,
                      if (isGoing) rsvpActiveBorder else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                      .heightIn(min = 38.dp)
                      .testTag("dialogue_rsvp_${dialogue.id}"),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                      if (isGoing) {
                        Icon(
                          imageVector = Icons.Filled.CheckCircle,
                          contentDescription = "Going",
                          tint = rsvpActiveBorder,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                      Text(
                        text = if (isGoing) "Going" else "RSVP",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isGoing) rsvpActiveText else MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
                if (idx < MalamaCommunityCatalog.dialogues.lastIndex) {
                  HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                  )
                }
              }
            }
          }
        }
      },
    )

    // 5. PREVENTION & COLLABORATION editorial action rows (2-column grid on tablets)
    EditorialSectionEyebrow("Prevention & Collaboration")

    val preventionActions = listOf<@Composable () -> Unit>(
      {
        EditorialActionRowCard(
          title = "Multi-Agency Watch & AI Social Scraper",
          subtitle = "Monitor live public feeds, digital traffic & RF anomalies, Gemini briefings, and zero-PII bystander intake.",
          icon = Icons.Filled.Shield,
          tone = IslandTone.SAGE,
          onClick = { onSelectCommandTab(CommandSubTab.WATCH_OPS) },
          testTagName = "overview_action_watch_ops",
        )
      },
      {
        EditorialActionRowCard(
          title = "GroundOps Tactical HUD & 4-Tier Failover",
          subtitle = "Stay-Behind COOP posture, CRDT hub inventories, 915 MHz Meshtastic LoRa packets, and local 12V edge sync.",
          icon = Icons.Filled.Security,
          tone = IslandTone.KOA,
          onClick = { onSelectCommandTab(CommandSubTab.GROUND_OPS) },
          actionButtonLabel = "GroundOps",
          testTagName = "overview_action_ground_ops",
        )
      },
      {
        EditorialActionRowCard(
          title = "Request Community Care & Intervention",
          subtitle = "Confidential support requests for at-risk youth, residents, or kūpuna. Care-first approach.",
          icon = Icons.Filled.VolunteerActivism,
          tone = IslandTone.LEHUA,
          onClick = onRequestCommunityCare,
          actionButtonLabel = "Request Support",
          testTagName = "overview_action_request_support",
        )
      },
      {
        EditorialActionRowCard(
          title = "Big Island Community Roundtables",
          subtitle = "Register for local discussion groups: Kūpuna, students, workers & neighbors across Hawaiʻi Island.",
          icon = Icons.Filled.Forum,
          tone = IslandTone.PACIFIC,
          onClick = { onSelectCommandTab(CommandSubTab.COMMUNITY_CARE) },
          testTagName = "overview_action_roundtables",
        )
      },
      {
        EditorialActionRowCard(
          title = "Crisis & Prevention Resources",
          subtitle = "24/7 access to local Hawaiʻi Island crisis lines (988, Hawaiʻi CARES), counseling & care networks.",
          icon = Icons.Filled.Call,
          tone = IslandTone.KOA,
          onClick = { onSelectCommandTab(CommandSubTab.COMMUNITY_CARE) },
          testTagName = "overview_action_crisis_resources",
        )
      },
    )
    com.example.ui.theme.AdaptiveCardGrid(
      items = preventionActions,
      columns = adaptiveLayout.gridColumnCount,
      horizontalSpacing = 12.dp,
      verticalSpacing = 12.dp,
    ) { card -> card() }

    // 6. Quick Operational Shortcuts (connecting seamlessly to all VeriScope modules)
    EditorialSectionEyebrow("Island Operations & Monitoring")

    MalamaSurfaceCard {
      Text(
        text = "Direct access to live Hawaiʻi Island intelligence, geospatial telemetry, and digital shield modules.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = { onSelectCommandTab(CommandSubTab.THREATS) },
          modifier = Modifier
            .heightIn(min = 44.dp)
            .testTag("overview_quick_threats"),
        ) {
          Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("7-Sector Casebook ($activeThreatCount)")
        }
        OutlinedButton(
          onClick = { onSelectCommandTab(CommandSubTab.SHIELD) },
          modifier = Modifier
            .heightIn(min = 44.dp)
            .testTag("overview_quick_shield"),
        ) {
          Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Digital Shield")
        }
        OutlinedButton(
          onClick = { onSelectCommandTab(CommandSubTab.AIRSPACE) },
          modifier = Modifier
            .heightIn(min = 44.dp)
            .testTag("overview_quick_airspace"),
        ) {
          Icon(Icons.Filled.Flight, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Airspace (${forensicState.adsbTracks.size})")
        }
        OutlinedButton(
          onClick = { onSelectCommandTab(CommandSubTab.HILO_CAM) },
          modifier = Modifier
            .heightIn(min = 44.dp)
            .testTag("overview_quick_hilo_cam"),
        ) {
          Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Hilo Cam")
        }
        Button(
          onClick = onOpenFullScreenMap,
          modifier = Modifier
            .heightIn(min = 44.dp)
            .testTag("overview_quick_geomap"),
        ) {
          Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Full-Screen Map")
        }
      }
    }
  }
}

@Composable
fun CommunityCareWorkspacePanel(
  rsvpedDialogueIds: Set<String>,
  onToggleDialogueRsvp: (String) -> Unit,
  onRequestCommunityCare: () -> Unit,
  onOpenWatchDesk: () -> Unit,
  onOpenAnonymousBystanderReport: () -> Unit = {},
  activeRole: IslandRole = IslandRole.COMMUNITY_MEDIATOR,
) {
  val context = LocalContext.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("community_care_workspace_panel"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    MalamaSubScreenHeroHeader(
      eyebrow = "Mālama Hawaiʻi Island",
      title = "Care Circles & Prevention",
      subtitle = "Community-led early intervention, local roundtables, and confidential 24/7 Hawaiʻi Island support pathways.",
      icon = Icons.Filled.VolunteerActivism,
      tone = IslandTone.SAGE,
      activeRole = activeRole,
    )

    // Primary Care Request CTA Card
    EditorialActionRowCard(
      title = "Request Community Care & Intervention",
      subtitle = "Log a confidential, non-punitive support request into your private Casebook for kūpuna, youth, or neighbor outreach.",
      icon = Icons.Filled.VolunteerActivism,
      tone = IslandTone.LEHUA,
      onClick = onRequestCommunityCare,
      actionButtonLabel = "Request Support",
      testTagName = "care_workspace_request_support_button",
    )

    // Zero-Collection Anonymous Bystander Reporting Portal
    EditorialActionRowCard(
      title = "Submit Anonymous Bystander Report",
      subtitle = "Isolated zero-collection session: no account UID, GPS, device ID, or local history.",
      icon = Icons.Filled.PrivacyTip,
      tone = IslandTone.SAGE,
      onClick = onOpenAnonymousBystanderReport,
      actionButtonLabel = "Anonymous",
      testTagName = "care_open_anonymous_bystander_card",
    )

    // Active Care Circles
    EditorialSectionEyebrow("Active Big Island Care Circles (14 Groups)")
    MalamaCommunityCatalog.careCircles.forEach { circle ->
      MalamaSurfaceCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = circle.district.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = circle.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = IslandTone.SAGE.softContainer,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Icon(
                Icons.Filled.Groups,
                contentDescription = null,
                tint = IslandTone.SAGE.onSoftContainer,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "${circle.membersCount}",
                style = MaterialTheme.typography.labelMedium,
                color = IslandTone.SAGE.onSoftContainer,
              )
            }
          }
        }
        Text(
          text = circle.focus,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Schedule: ${circle.schedule}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.secondary,
        )
      }
    }

    // Upcoming Roundtables RSVP
    EditorialSectionEyebrow("Upcoming Big Island Roundtables")
    MalamaCommunityCatalog.dialogues.forEach { dialogue ->
      val isGoing = dialogue.id in rsvpedDialogueIds
      MalamaSurfaceCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = dialogue.focusTag.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.tertiary,
            )
            Text(
              text = dialogue.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = dialogue.scheduleAndLocation,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = dialogue.facilitatorNote,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedButton(
            onClick = { onToggleDialogueRsvp(dialogue.id) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .heightIn(min = 44.dp)
              .testTag("care_rsvp_${dialogue.id}"),
          ) {
            Text(if (isGoing) "Going ✓" else "RSVP")
          }
        }
      }
    }

    // 24/7 Hawaiʻi Island Crisis & Prevention Resources
    EditorialSectionEyebrow("24/7 Hawaiʻi Island Crisis & Prevention Resources")
    MalamaCommunityCatalog.crisisResources.forEach { resource ->
      MalamaSurfaceCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = resource.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = resource.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Button(
            onClick = {
              runCatching {
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${resource.dialNumber}"))
                context.startActivity(dialIntent)
              }
            },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
              .heightIn(min = 44.dp)
              .testTag("dial_resource_${resource.id}"),
          ) {
            Icon(Icons.Filled.Call, contentDescription = "Call ${resource.name}", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(resource.displayNumber)
          }
        }
      }
    }

    EditorialActionRowCard(
      title = "Open Multi-Agency Watch & AI Scraper Desk",
      subtitle = "Correlate public feeds, digital traffic anomalies, and zero-collection bystander safety reports.",
      icon = Icons.Filled.Shield,
      tone = IslandTone.KOA,
      onClick = onOpenWatchDesk,
      testTagName = "care_open_watch_card",
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RequestCommunityCareDialog(
  onDismiss: () -> Unit,
  onSubmitCareRequest: (
    title: String,
    summary: String,
    sector: ThreatSector,
    severity: ThreatSeverity,
    locationLabel: String,
  ) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var summary by remember { mutableStateOf("") }
  var selectedDistrict by remember { mutableStateOf("Hilo, Hawaiʻi Island") }
  var selectedUrgency by remember { mutableStateOf(ThreatSeverity.WARNING) }

  val districts = listOf(
    "Hilo, Hawaiʻi Island",
    "Orchidland / Puna",
    "Kailua-Kona",
    "Waimea / Kohala",
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "Request Community Care & Intervention",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Confidential, care-first support request saved directly to your encrypted AlohaIsaiah (AI) Casebook for follow-up and supportive outreach.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Care Request Subject") },
          placeholder = { Text("e.g., Kūpuna wellness check-in or youth peer support") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("care_request_title_input"),
        )
        Text("District", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          districts.forEach { district ->
            FilterChip(
              selected = selectedDistrict == district,
              onClick = { selectedDistrict = district },
              label = { Text(district, style = MaterialTheme.typography.bodySmall) },
            )
          }
        }
        Text("Support Priority", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(ThreatSeverity.INFO, ThreatSeverity.WARNING, ThreatSeverity.CRITICAL).forEach { level ->
            FilterChip(
              selected = selectedUrgency == level,
              onClick = { selectedUrgency = level },
              label = {
                Text(
                  when (level) {
                    ThreatSeverity.INFO -> "Routine Care"
                    ThreatSeverity.WARNING -> "Timely Support"
                    else -> "Urgent Care"
                  },
                )
              },
            )
          }
        }
        OutlinedTextField(
          value = summary,
          onValueChange = { summary = it },
          label = { Text("Supportive Context & Needs") },
          placeholder = { Text("Describe supportive steps, mediators, or resources helpful for this person...") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("care_request_summary_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSubmitCareRequest(
            "[Community Care] ${title.trim()}",
            summary.trim(),
            ThreatSector.GOVERNANCE,
            selectedUrgency,
            selectedDistrict,
          )
        },
        enabled = title.trim().length >= 3 && summary.trim().length >= 6,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("care_request_submit_button"),
      ) {
        Text("Save Care Request")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Cancel")
      }
    },
  )
}
