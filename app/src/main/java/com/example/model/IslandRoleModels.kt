package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.CommandSubTab
import com.example.ui.PrimaryDestination
import com.example.ui.components.IslandTone

enum class EmblemWheelMode(val label: String) {
  SITEMAP("Sitemap Menu"),
  ROLE_SELECTOR("Switch Role"),
}

/**
 * Six community-focused Hawaiʻi Island stewardship roles aligned 1-to-1 with the six seated figures
 * around the VeriScope circular roundtable emblem.
 */
enum class IslandRole(
  val title: String,
  val shortLabel: String,
  val seatAngleDeg: Float,
  val tone: IslandTone,
  val icon: ImageVector,
  val seatDescription: String,
  val heroHeadline: String,
  val heroLeadLine: String,
  val heroDescription: String,
  val heroCtaLabel: String,
  val primaryDestination: PrimaryDestination,
  val primaryCommandTab: CommandSubTab,
  val priorityHighlights: List<String>,
) {
  KUPUNA_CARE(
    title = "Kūpuna & ʻOhana Care",
    shortLabel = "Kūpuna Care",
    seatAngleDeg = -120f,
    tone = IslandTone.LEHUA,
    icon = Icons.Filled.VolunteerActivism,
    seatDescription = "Kūpuna wellness check-ins, family support circles, and 24/7 island care lines.",
    heroHeadline = "Mālama Kūpuna & ʻOhana",
    heroLeadLine = "Compassionate Care & Early Family Check-Ins.",
    heroDescription = "Coordinate neighbor check-ins, request confidential care support, and connect families with 24/7 Hawaiʻi Island crisis lines.",
    heroCtaLabel = "Open Care Circles & 24/7 Support",
    primaryDestination = PrimaryDestination.COMMAND,
    primaryCommandTab = CommandSubTab.COMMUNITY_CARE,
    priorityHighlights = listOf("Active Care Circles", "Confidential Care Request", "24/7 Hawaiʻi Crisis Lines"),
  ),
  COMMUNITY_MEDIATOR(
    title = "Community Mediator",
    shortLabel = "Mediator",
    seatAngleDeg = -60f,
    tone = IslandTone.SAGE,
    icon = Icons.Filled.Diversity3,
    seatDescription = "Big Island roundtables, non-punitive dialogues, and neighborhood collaboration.",
    heroHeadline = "Early Intervention & Care",
    heroLeadLine = "Our Shared Responsibility: Safe, Resilient Communities.",
    heroDescription = "Early identification, trusted care, and collaborative threat prevention across Hawaiʻi Island.",
    heroCtaLabel = "Join Next Roundtable · Hilo (Tomorrow 2:00 PM)",
    primaryDestination = PrimaryDestination.COMMAND,
    primaryCommandTab = CommandSubTab.COMMUNITY_CARE,
    priorityHighlights = listOf("14 Big Island Care Circles", "Upcoming Dialogues", "Non-Punitive Outreach"),
  ),
  FIELD_GEO_ANALYST(
    title = "Field & Geo Analyst",
    shortLabel = "Geo Analyst",
    seatAngleDeg = 0f,
    tone = IslandTone.PACIFIC,
    icon = Icons.Filled.Explore,
    seatDescription = "Multi-layer geospatial awareness, satellite feeds, weather radar, and Hawaiʻi airspace.",
    heroHeadline = "Hawaiʻi Island Geo Awareness",
    heroLeadLine = "Satellite, Airspace & Multi-Layer Terrain Telemetry.",
    heroDescription = "Monitor NASA GIBS swaths, NOAA Doppler radar, Hawaiʻi TFR/ADS-B airspace, and live field waypoints across the Big Island.",
    heroCtaLabel = "Launch Full-Screen Geo Map",
    primaryDestination = PrimaryDestination.SAT_FEED,
    primaryCommandTab = CommandSubTab.AIRSPACE,
    priorityHighlights = listOf("Full-Screen Geo Map", "NASA GIBS & EONET", "Hawaiʻi Airspace & Cams"),
  ),
  WATCH_COMMANDER(
    title = "Multi-Agency Watch Lead",
    shortLabel = "Watch Lead",
    seatAngleDeg = 60f,
    tone = IslandTone.KOA,
    icon = Icons.Filled.Shield,
    seatDescription = "AI social media scraper, digital traffic anomalies, anti-terrorist watch, and GroundOps COOP.",
    heroHeadline = "Multi-Agency Watch & GroundOps",
    heroLeadLine = "AI Social Scraper, Traffic Monitor & 4-Tier Offline Failover.",
    heroDescription = "Correlate live public social feeds, digital traffic anomalies, anonymous zero-PII bystander reports, and LoRa/CRDT continuity across Hawaiʻi Island.",
    heroCtaLabel = "Open Multi-Agency Watch Desk",
    primaryDestination = PrimaryDestination.COMMAND,
    primaryCommandTab = CommandSubTab.WATCH_OPS,
    priorityHighlights = listOf("AI Social Scraper", "Digital Traffic & RF Watch", "GroundOps COOP & LoRa"),
  ),
  DIGITAL_SHIELD_OPS(
    title = "Digital Shield Ops",
    shortLabel = "Shield Ops",
    seatAngleDeg = 120f,
    tone = IslandTone.LEHUA,
    icon = Icons.Filled.Security,
    seatDescription = "Acoustic stealth defense, Faraday zero-trust authentication, and forensic verification.",
    heroHeadline = "Converged Digital Shield",
    heroLeadLine = "Signal Integrity, Zero-Trust Identity & Forensic Audit.",
    heroDescription = "Monitor 40–110 kHz ultrasonic telemetry, Faraday identity posture, solar chronolocation, and encrypted 7-sector casebook alerts.",
    heroCtaLabel = "Open Digital Shield Console",
    primaryDestination = PrimaryDestination.COMMAND,
    primaryCommandTab = CommandSubTab.SHIELD,
    priorityHighlights = listOf("Acoustic & Faraday Shield", "Forensic Verification Lab", "7-Sector Casebook"),
  ),
  YOUTH_STUDENT_STEWARD(
    title = "Youth & Student Steward",
    shortLabel = "Youth Steward",
    seatAngleDeg = 180f,
    tone = IslandTone.SAGE,
    icon = Icons.Filled.School,
    seatDescription = "Orchidland community resilience, digital literacy, and youth peer support circles.",
    heroHeadline = "Youth Resilience & Literacy",
    heroLeadLine = "Peer Support, Network Awareness & Verification Skills.",
    heroDescription = "Explore Orchidland DICM resilience networks, practice media verification in the Forensic Lab, and join youth & kūpuna roundtables.",
    heroCtaLabel = "Explore Orchidland DICM Network",
    primaryDestination = PrimaryDestination.COMMAND,
    primaryCommandTab = CommandSubTab.DICM,
    priorityHighlights = listOf("Orchidland DICM SNA", "Youth & Kūpuna Dialogues", "Media Verification Lab"),
  );

  companion object {
    fun fromKey(raw: String?): IslandRole =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMMUNITY_MEDIATOR
  }
}

/**
 * Six radial Sitemap destinations orbiting the centerpiece Emblem Wheel on the main dashboard
 * and Global Quick Emblem Sheet.
 */
enum class EmblemSitemapSpoke(
  val title: String,
  val shortLabel: String,
  val angleDeg: Float,
  val tone: IslandTone,
  val icon: ImageVector,
  val subtitle: String,
) {
  CARE_CIRCLES(
    title = "Care & Circles",
    shortLabel = "Care",
    angleDeg = -120f,
    tone = IslandTone.SAGE,
    icon = Icons.Filled.VolunteerActivism,
    subtitle = "Roundtables, care requests & 24/7 lines",
  ),
  WATCH_DESK(
    title = "Watch & AI Scraper",
    shortLabel = "Watch Ops",
    angleDeg = -60f,
    tone = IslandTone.KOA,
    icon = Icons.Filled.Shield,
    subtitle = "AI social scraper, anti-terror watch & bystander triage",
  ),
  GEO_MAP(
    title = "Full-Screen Map",
    shortLabel = "Geo Map",
    angleDeg = 0f,
    tone = IslandTone.PACIFIC,
    icon = Icons.Filled.Map,
    subtitle = "Multi-layer Hawaiʻi geospatial engine",
  ),
  ORCHIDLAND_DICM(
    title = "Orchidland DICM",
    shortLabel = "DICM",
    angleDeg = 60f,
    tone = IslandTone.PACIFIC,
    icon = Icons.Filled.Hub,
    subtitle = "4-phase SNA bridge & resilience map",
  ),
  DIGITAL_SHIELD(
    title = "Digital Shield",
    shortLabel = "Shield",
    angleDeg = 120f,
    tone = IslandTone.LEHUA,
    icon = Icons.Filled.Security,
    subtitle = "Acoustic stealth & Faraday auth defense",
  ),
  INTEL_CASEBOOK(
    title = "Intel & Casebook",
    shortLabel = "Intel",
    angleDeg = 180f,
    tone = IslandTone.KOA,
    icon = Icons.Filled.FolderSpecial,
    subtitle = "Firestore dossiers, STAC & 7-sector threats",
  ),
}
