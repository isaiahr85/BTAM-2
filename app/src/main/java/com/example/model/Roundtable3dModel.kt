package com.example.model

import com.example.ui.CommandSubTab
import com.example.ui.components.IslandTone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class RoundtableLayer(
  val label: String,
  val shortLabel: String,
  val baseRadius: Float,
  val elevationZ: Float,
) {
  PARTICIPANTS("Participants", "People", 0.52f, 0.20f),
  INITIATIVES("Initiatives", "Projects", 0.82f, 0.42f),
  REGIONS("Impact Areas", "Regions", 1.08f, 0.62f),
}

data class RoundtableNode(
  val id: String,
  val title: String,
  val shortTitle: String,
  val subtitle: String,
  val layer: RoundtableLayer,
  val angleDeg: Float,
  val tone: IslandTone,
  val metricLabel: String,
  val metricValue: String,
  val storySummary: String,
  val stewardshipNote: String,
  val locationLabel: String,
  val linkedCommandTab: CommandSubTab,
  val opensFullScreenMap: Boolean = false,
)

data class RoundtableEdge(
  val fromId: String,
  val toId: String,
  val relationLabel: String,
  val strength: Float = 0.85f,
)

data class CommunityMilestone(
  val id: String,
  val title: String,
  val region: String,
  val progress: Float,
  val statusLabel: String,
  val linkedNodeId: String,
)

data class RegionalEngagementMetric(
  val id: String,
  val regionName: String,
  val activeCircles: Int,
  val stewardsCount: Int,
  val engagementRatio: Float,
  val focusHighlight: String,
  val linkedNodeId: String,
)

data class RoundtableCameraState(
  val yawDeg: Float = 0f,
  val pitchDeg: Float = 32f,
  val panX: Float = 0f,
  val panY: Float = 0f,
  val zoom: Float = 1.0f,
)

data class ProjectedRoundtablePoint(
  val screenX: Float,
  val screenY: Float,
  val depthZ: Float,
  val perspectiveScale: Float,
  val groundShadowX: Float,
  val groundShadowY: Float,
)

data class ProjectedRoundtableNode(
  val node: RoundtableNode,
  val point: ProjectedRoundtablePoint,
)

object Roundtable3dCatalog {

  val nodes: List<RoundtableNode> = listOf(
    // Inner Ring: 6 Collaborative Roundtable Participants (mirroring the 6 seated stewards in the emblem)
    RoundtableNode(
      id = "part_kupuna_wahine",
      title = "Kūpuna Circle Steward",
      shortTitle = "Kūpuna Wahine",
      subtitle = "Elder Wisdom & Cultural Care",
      layer = RoundtableLayer.PARTICIPANTS,
      angleDeg = -118f,
      tone = IslandTone.LEHUA,
      metricLabel = "Circles Guided",
      metricValue = "6 Active",
      storySummary = "Anchors weekly intergenerational listening circles, ensuring every neighborhood safety plan begins with aloha, dignity, and cultural grounding.",
      stewardshipNote = "Co-leads Kūpuna–Youth mentorship across Hilo and Puna.",
      locationLabel = "Hilo & Puna Mauka",
      linkedCommandTab = CommandSubTab.COMMUNITY_CARE,
    ),
    RoundtableNode(
      id = "part_kupuna_kane",
      title = "ʻĀina & Watershed Elder",
      shortTitle = "Kūpuna Kāne",
      subtitle = "Land Stewardship & Readiness",
      layer = RoundtableLayer.PARTICIPANTS,
      angleDeg = -62f,
      tone = IslandTone.KOA,
      metricLabel = "Watersheds",
      metricValue = "4 Districts",
      storySummary = "Coordinates traditional land observation with modern rainfall, volcanic, and evacuation readiness across rural Big Island roads.",
      stewardshipNote = "Connects local families to clear storm and lava-zone pathways.",
      locationLabel = "Kaʻū & Volcano Mauka",
      linkedCommandTab = CommandSubTab.DICM,
    ),
    RoundtableNode(
      id = "part_field_mapper",
      title = "Field Geospatial Liaison",
      shortTitle = "Field Mapper",
      subtitle = "Live Radar, Airspace & Routes",
      layer = RoundtableLayer.PARTICIPANTS,
      angleDeg = 0f,
      tone = IslandTone.PACIFIC,
      metricLabel = "Live Feeds",
      metricValue = "NOAA + ADS-B",
      storySummary = "Translates NASA satellite passes, NOAA Doppler radar, and FAA airspace advisories into plain-language neighborhood briefings.",
      stewardshipNote = "Maintains verified route waypoints for Orchidland and Hilo Bay.",
      locationLabel = "Orchidland & Hilo Corridor",
      linkedCommandTab = CommandSubTab.AIRSPACE,
      opensFullScreenMap = true,
    ),
    RoundtableNode(
      id = "part_care_mediator",
      title = "Community Care Mediator",
      shortTitle = "Care Mediator",
      subtitle = "Non-Punitive Early Support",
      layer = RoundtableLayer.PARTICIPANTS,
      angleDeg = 60f,
      tone = IslandTone.SAGE,
      metricLabel = "Early Referrals",
      metricValue = "28 Supported",
      storySummary = "Guides non-punitive Behavioral Threat Assessment & Management (BTAM) pathways that connect distressed individuals with counselors before harm occurs.",
      stewardshipNote = "Coordinates 24/7 warm handoffs with Hawaiʻi CARES and 988.",
      locationLabel = "Kona & Waimea",
      linkedCommandTab = CommandSubTab.BTAM,
    ),
    RoundtableNode(
      id = "part_neighbor_steward",
      title = "Neighborhood Watch Steward",
      shortTitle = "Harbor Steward",
      subtitle = "Resilience & Bystander Care",
      layer = RoundtableLayer.PARTICIPANTS,
      angleDeg = 120f,
      tone = IslandTone.PACIFIC,
      metricLabel = "Zero-PII Intake",
      metricValue = "100% Private",
      storySummary = "Champions confidential zero-collection bystander reporting so residents can share safety observations without fear of exposure.",
      stewardshipNote = "Bridges coastal Hilo Bay monitors with district care circles.",
      locationLabel = "Hilo Bay & Keaukaha",
      linkedCommandTab = CommandSubTab.COMMUNITY_CARE,
    ),
    RoundtableNode(
      id = "part_youth_navigator",
      title = "Youth Peer Navigator",
      shortTitle = "Youth Lead",
      subtitle = "Student Safety & Digital Trust",
      layer = RoundtableLayer.PARTICIPANTS,
      angleDeg = 180f,
      tone = IslandTone.SAGE,
      metricLabel = "Mentored Youth",
      metricValue = "140 Students",
      storySummary = "Leads peer digital-literacy workshops that help students spot coordinated rumors, resist online isolation, and strengthen campus belonging.",
      stewardshipNote = "Active across 6 East and West Hawaiʻi high school groups.",
      locationLabel = "Keaʻau & Kailua-Kona",
      linkedCommandTab = CommandSubTab.COMMUNITY_CARE,
    ),

    // Middle Ring: 6 Collaborative Initiatives & Featured Programs
    RoundtableNode(
      id = "init_care_circles",
      title = "14 Big Island Care Circles",
      shortTitle = "Care Circles",
      subtitle = "Weekly Neighbor Roundtables",
      layer = RoundtableLayer.INITIATIVES,
      angleDeg = -148f,
      tone = IslandTone.SAGE,
      metricLabel = "Participation",
      metricValue = "312 Neighbors",
      storySummary = "Fourteen active neighborhood roundtables uniting kūpuna, parents, educators, and first-aid volunteers around shared local stewardship.",
      stewardshipNote = "94% sustained monthly attendance across East and West Hawaiʻi.",
      locationLabel = "Island-Wide Network",
      linkedCommandTab = CommandSubTab.COMMUNITY_CARE,
    ),
    RoundtableNode(
      id = "init_youth_bridge",
      title = "Kūpuna–Youth Digital Bridge",
      shortTitle = "Youth Bridge",
      subtitle = "Intergenerational Resilience",
      layer = RoundtableLayer.INITIATIVES,
      angleDeg = -88f,
      tone = IslandTone.LEHUA,
      metricLabel = "Workshops",
      metricValue = "18 Completed",
      storySummary = "Pairs students with elders to preserve oral place-based wisdom while building calm, practical media verification habits for families.",
      stewardshipNote = "Co-hosted at Hilo Public Library and Kona Community Hub.",
      locationLabel = "Hilo & Kona Schools",
      linkedCommandTab = CommandSubTab.COMMUNITY_CARE,
    ),
    RoundtableNode(
      id = "init_coastal_watch",
      title = "Hilo Bay & Puna Hazard Watch",
      shortTitle = "Hazard Watch",
      subtitle = "Doppler, Satellite & Airspace",
      layer = RoundtableLayer.INITIATIVES,
      angleDeg = -28f,
      tone = IslandTone.PACIFIC,
      metricLabel = "Live Layers",
      metricValue = "8 Active Feeds",
      storySummary = "Unifies viewport-aligned NOAA Doppler radar, OpenSky ADS-B air traffic, NASA EONET natural hazards, and USGS volcano webcams.",
      stewardshipNote = "Tap below to open the interactive full-screen geospatial map.",
      locationLabel = "Hilo Bay & East Rift",
      linkedCommandTab = CommandSubTab.AIRSPACE,
      opensFullScreenMap = true,
    ),
    RoundtableNode(
      id = "init_orchidland_dicm",
      title = "Orchidland Mesh & Resilience",
      shortTitle = "Orchidland Grid",
      subtitle = "Community Network Continuity",
      layer = RoundtableLayer.INITIATIVES,
      angleDeg = 32f,
      tone = IslandTone.KOA,
      metricLabel = "Resilience Score",
      metricValue = "99.2% Uptime",
      storySummary = "Maps structural bridge nodes and neighborhood relay continuity across Orchidland Estates so rural households stay connected during outages.",
      stewardshipNote = "Includes live DICM social-network topology and route planning.",
      locationLabel = "Orchidland, Puna",
      linkedCommandTab = CommandSubTab.DICM,
    ),
    RoundtableNode(
      id = "init_btam_shield",
      title = "Care-First BTAM Prevention",
      shortTitle = "BTAM Shield",
      subtitle = "Early Behavioral Support",
      layer = RoundtableLayer.INITIATIVES,
      angleDeg = 92f,
      tone = IslandTone.SAGE,
      metricLabel = "Care Pathways",
      metricValue = "100% Non-Punitive",
      storySummary = "Structured Section X behavioral threat identification designed to recognize early distress signals and mobilize wraparound family support.",
      stewardshipNote = "Integrates phase-6 reassessments and Gemini analytical summaries.",
      locationLabel = "County-Wide Protocol",
      linkedCommandTab = CommandSubTab.BTAM,
    ),
    RoundtableNode(
      id = "init_bystander_portal",
      title = "Zero-Collection Bystander Line",
      shortTitle = "Zero-PII Portal",
      subtitle = "Private Community Reporting",
      layer = RoundtableLayer.INITIATIVES,
      angleDeg = 152f,
      tone = IslandTone.LEHUA,
      metricLabel = "Identity Stored",
      metricValue = "0 Bytes PII",
      storySummary = "Header-stripped, EXIF-scrubbed anonymous reporting channel allowing any neighbor to alert care teams while preserving full privacy.",
      stewardshipNote = "Supports passphrase-hashed two-way follow-up without accounts.",
      locationLabel = "All Hawaiʻi Island",
      linkedCommandTab = CommandSubTab.BTAM,
    ),

    // Outer Ring: 5 Geographic Impact Areas across Hawaiʻi Island
    RoundtableNode(
      id = "reg_hilo_bay",
      title = "Hilo Bay & East Hawaiʻi",
      shortTitle = "Hilo Bay",
      subtitle = "Coastal & Harbor Stewardship",
      layer = RoundtableLayer.REGIONS,
      angleDeg = -104f,
      tone = IslandTone.PACIFIC,
      metricLabel = "Engagement",
      metricValue = "96% · 5 Circles",
      storySummary = "High-trust coastal community network combining tsunami awareness, harbor watch cameras, and weekly youth-elder gatherings.",
      stewardshipNote = "19.7260°N, 155.0866°W · 118 active stewards",
      locationLabel = "Hilo & Keaukaha",
      linkedCommandTab = CommandSubTab.HILO_CAM,
    ),
    RoundtableNode(
      id = "reg_puna_orchidland",
      title = "Puna & Orchidland Estates",
      shortTitle = "Puna / Orchidland",
      subtitle = "Rural Resilience & Mesh Hub",
      layer = RoundtableLayer.REGIONS,
      angleDeg = -32f,
      tone = IslandTone.KOA,
      metricLabel = "Engagement",
      metricValue = "92% · 4 Circles",
      storySummary = "Flagship rural community stewardship zone anchoring DICM resilience mapping, neighbor check-in chains, and storm route readiness.",
      stewardshipNote = "19.5519°N, 155.0131°W · 94 active stewards",
      locationLabel = "Orchidland & Pāhoa",
      linkedCommandTab = CommandSubTab.DICM,
    ),
    RoundtableNode(
      id = "reg_kau_volcano",
      title = "Kaʻū & Kīlauea Mauka",
      shortTitle = "Kaʻū & Volcano",
      subtitle = "Volcanic & Upland Readiness",
      layer = RoundtableLayer.REGIONS,
      angleDeg = 40f,
      tone = IslandTone.LEHUA,
      metricLabel = "Engagement",
      metricValue = "89% · 2 Circles",
      storySummary = "Links upland kūpuna households with live USGS HVO volcano monitoring, air-quality awareness, and shared rural transit mutual aid.",
      stewardshipNote = "19.4100°N, 155.2800°W · 46 active stewards",
      locationLabel = "Volcano & Nāʻālehu",
      linkedCommandTab = CommandSubTab.AIRSPACE,
      opensFullScreenMap = true,
    ),
    RoundtableNode(
      id = "reg_kona_coast",
      title = "North & South Kona",
      shortTitle = "Kona Coast",
      subtitle = "Family Care & Youth Circles",
      layer = RoundtableLayer.REGIONS,
      angleDeg = 112f,
      tone = IslandTone.SAGE,
      metricLabel = "Engagement",
      metricValue = "91% · 3 Circles",
      storySummary = "Growing West Hawaiʻi collaborative linking student peer navigators, counselors, and hospitality-worker neighborhood circles.",
      stewardshipNote = "19.6400°N, 155.9969°W · 78 active stewards",
      locationLabel = "Kailua-Kona & Captain Cook",
      linkedCommandTab = CommandSubTab.COMMUNITY_CARE,
    ),
    RoundtableNode(
      id = "reg_waimea_kohala",
      title = "Waimea & North Kohala",
      shortTitle = "Waimea / Kohala",
      subtitle = "Upland Ranch & School Network",
      layer = RoundtableLayer.REGIONS,
      angleDeg = -176f,
      tone = IslandTone.SAGE,
      metricLabel = "Engagement",
      metricValue = "88% · 2 Circles",
      storySummary = "Connects upland educators, ranchers, and families with early-support training, summit weather watches, and inter-district mutual aid.",
      stewardshipNote = "20.0234°N, 155.6728°W · 52 active stewards",
      locationLabel = "Waimea & Hawi",
      linkedCommandTab = CommandSubTab.BTAM,
    ),
  )

  val edges: List<RoundtableEdge> = listOf(
    // Participants -> Initiatives
    RoundtableEdge("part_kupuna_wahine", "init_care_circles", "Guides listening circles", 0.95f),
    RoundtableEdge("part_kupuna_wahine", "init_youth_bridge", "Co-mentors youth bridge", 0.92f),
    RoundtableEdge("part_kupuna_kane", "init_orchidland_dicm", "Advises land corridors", 0.90f),
    RoundtableEdge("part_kupuna_kane", "init_coastal_watch", "Shares upland observations", 0.85f),
    RoundtableEdge("part_field_mapper", "init_coastal_watch", "Streams Doppler & ADS-B", 0.98f),
    RoundtableEdge("part_field_mapper", "init_orchidland_dicm", "Maps mesh bridge nodes", 0.92f),
    RoundtableEdge("part_care_mediator", "init_btam_shield", "Leads care-first BTAM", 0.96f),
    RoundtableEdge("part_care_mediator", "init_bystander_portal", "Triages anonymous tips", 0.88f),
    RoundtableEdge("part_neighbor_steward", "init_bystander_portal", "Promotes zero-PII intake", 0.94f),
    RoundtableEdge("part_neighbor_steward", "init_care_circles", "Hosts coastal dialogues", 0.86f),
    RoundtableEdge("part_youth_navigator", "init_youth_bridge", "Facilitates student pods", 0.95f),
    RoundtableEdge("part_youth_navigator", "init_care_circles", "Co-leads peer workshops", 0.89f),
    // Initiatives -> Regions
    RoundtableEdge("init_care_circles", "reg_hilo_bay", "5 active East Hawaiʻi circles", 0.94f),
    RoundtableEdge("init_care_circles", "reg_waimea_kohala", "2 upland school circles", 0.84f),
    RoundtableEdge("init_youth_bridge", "reg_hilo_bay", "Hilo campus workshops", 0.90f),
    RoundtableEdge("init_youth_bridge", "reg_kona_coast", "Kona student circles", 0.88f),
    RoundtableEdge("init_coastal_watch", "reg_hilo_bay", "Harbor & radar watch", 0.96f),
    RoundtableEdge("init_coastal_watch", "reg_puna_orchidland", "East Rift Doppler feed", 0.92f),
    RoundtableEdge("init_coastal_watch", "reg_kau_volcano", "USGS volcano & airspace", 0.90f),
    RoundtableEdge("init_orchidland_dicm", "reg_puna_orchidland", "18 mesh resilience nodes", 0.97f),
    RoundtableEdge("init_orchidland_dicm", "reg_kau_volcano", "Upland relay corridor", 0.82f),
    RoundtableEdge("init_btam_shield", "reg_kona_coast", "West Hawaiʻi care team", 0.93f),
    RoundtableEdge("init_btam_shield", "reg_waimea_kohala", "School early-support", 0.87f),
    RoundtableEdge("init_bystander_portal", "reg_kona_coast", "Anonymous care access", 0.85f),
    RoundtableEdge("init_bystander_portal", "reg_puna_orchidland", "Rural private reporting", 0.88f),
    // Cross-participant collaboration ring around the koa table
    RoundtableEdge("part_kupuna_wahine", "part_kupuna_kane", "Elder council", 0.72f),
    RoundtableEdge("part_field_mapper", "part_care_mediator", "Context sharing", 0.72f),
    RoundtableEdge("part_neighbor_steward", "part_youth_navigator", "Peer outreach", 0.72f),
  )

  val milestones: List<CommunityMilestone> = listOf(
    CommunityMilestone(
      id = "ms_14_circles",
      title = "14 Active Island Care Circles",
      region = "Island-Wide",
      progress = 0.94f,
      statusLabel = "312 neighbors engaged",
      linkedNodeId = "init_care_circles",
    ),
    CommunityMilestone(
      id = "ms_orchidland_mesh",
      title = "Orchidland Mesh Resilience Parity",
      region = "Puna & Orchidland",
      progress = 0.88f,
      statusLabel = "18 / 20 relay points live",
      linkedNodeId = "init_orchidland_dicm",
    ),
    CommunityMilestone(
      id = "ms_youth_bridge",
      title = "Kūpuna–Youth Digital Literacy Series",
      region = "Hilo & Kona",
      progress = 0.82f,
      statusLabel = "18 workshops completed",
      linkedNodeId = "init_youth_bridge",
    ),
    CommunityMilestone(
      id = "ms_zero_pii",
      title = "Zero-Collection Bystander Care Rollout",
      region = "All Districts",
      progress = 1.0f,
      statusLabel = "Verified zero-PII relay",
      linkedNodeId = "init_bystander_portal",
    ),
  )

  val regionalMetrics: List<RegionalEngagementMetric> = listOf(
    RegionalEngagementMetric(
      id = "rm_hilo",
      regionName = "Hilo Bay & East Hawaiʻi",
      activeCircles = 5,
      stewardsCount = 118,
      engagementRatio = 0.96f,
      focusHighlight = "Harbor watch & weekly elder-youth circles",
      linkedNodeId = "reg_hilo_bay",
    ),
    RegionalEngagementMetric(
      id = "rm_puna",
      regionName = "Puna & Orchidland",
      activeCircles = 4,
      stewardsCount = 94,
      engagementRatio = 0.92f,
      focusHighlight = "DICM mesh resilience & storm check-ins",
      linkedNodeId = "reg_puna_orchidland",
    ),
    RegionalEngagementMetric(
      id = "rm_kona",
      regionName = "North & South Kona",
      activeCircles = 3,
      stewardsCount = 78,
      engagementRatio = 0.91f,
      focusHighlight = "BTAM early-support & student navigators",
      linkedNodeId = "reg_kona_coast",
    ),
    RegionalEngagementMetric(
      id = "rm_kau",
      regionName = "Kaʻū & Kīlauea Mauka",
      activeCircles = 2,
      stewardsCount = 46,
      engagementRatio = 0.89f,
      focusHighlight = "Volcano readiness & upland kūpuna aid",
      linkedNodeId = "reg_kau_volcano",
    ),
    RegionalEngagementMetric(
      id = "rm_waimea",
      regionName = "Waimea & North Kohala",
      activeCircles = 2,
      stewardsCount = 52,
      engagementRatio = 0.88f,
      focusHighlight = "School prevention & summit weather alerts",
      linkedNodeId = "reg_waimea_kohala",
    ),
  )

  fun findNodeById(id: String?): RoundtableNode? = nodes.firstOrNull { it.id == id }

  fun connectedEdgesFor(nodeId: String?): List<RoundtableEdge> {
    if (nodeId == null) return emptyList()
    return edges.filter { it.fromId == nodeId || it.toId == nodeId }
  }

  fun connectedNodeIds(nodeId: String?): Set<String> {
    if (nodeId == null) return emptySet()
    return connectedEdgesFor(nodeId)
      .flatMap { listOf(it.fromId, it.toId) }
      .filter { it != nodeId }
      .toSet()
  }
}

object Roundtable3dProjector {

  const val MIN_PITCH_DEG = 14f
  const val MAX_PITCH_DEG = 56f
  const val MIN_ZOOM = 0.78f
  const val MAX_ZOOM = 1.60f
  private const val CAMERA_DISTANCE = 4.2f

  /**
   * Projects a normalized 3D tabletop point (x, y on horizontal plane; z elevated vertically upward)
   * into 2D screen coordinates with perspective scaling and ground-shadow coordinates.
   */
  fun projectPoint(
    worldX: Float,
    worldY: Float,
    worldZ: Float,
    yawDeg: Float,
    pitchDeg: Float,
    panX: Float,
    panY: Float,
    zoom: Float,
    viewportWidth: Float,
    viewportHeight: Float,
  ): ProjectedRoundtablePoint {
    val yawRad = yawDeg * (PI / 180.0)
    val pitchRad = pitchDeg.coerceIn(MIN_PITCH_DEG, MAX_PITCH_DEG) * (PI / 180.0)
    val baseRadiusPx = minOf(viewportWidth, viewportHeight) * 0.40f * zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
    val centerX = viewportWidth * 0.5f + panX
    val centerY = viewportHeight * 0.49f + panY

    fun projectRaw(wx: Float, wy: Float, wz: Float): Triple<Float, Float, Float> {
      // Rotate around vertical Z axis by yaw
      val rx = (wx * cos(yawRad) - wy * sin(yawRad)).toFloat()
      val ry = (wx * sin(yawRad) + wy * cos(yawRad)).toFloat()
      // Tilt tabletop plane by pitch around horizontal X axis
      // At pitch = 0: top-down view (screenY = ry). As pitch increases: foreshortens ry and lifts wz upward.
      val screenPlaneY = (ry * cos(pitchRad) - wz * sin(pitchRad)).toFloat()
      val depth = (ry * sin(pitchRad) + wz * cos(pitchRad)).toFloat()
      val persp = (CAMERA_DISTANCE / (CAMERA_DISTANCE - depth)).coerceIn(0.62f, 1.55f)
      val sx = centerX + rx * baseRadiusPx * persp
      val sy = centerY + screenPlaneY * baseRadiusPx * persp
      return Triple(sx, sy, depth)
    }

    val (sx, sy, depth) = projectRaw(worldX, worldY, worldZ)
    val perspScale = (CAMERA_DISTANCE / (CAMERA_DISTANCE - depth)).coerceIn(0.68f, 1.48f)
    val (gx, gy, _) = projectRaw(worldX, worldY, 0f)

    return ProjectedRoundtablePoint(
      screenX = sx,
      screenY = sy,
      depthZ = depth,
      perspectiveScale = perspScale,
      groundShadowX = gx,
      groundShadowY = gy,
    )
  }

  /**
   * Projects all visible nodes with gentle breathing bob and returns them sorted back-to-front
   * (lowest depthZ first) so nearer elevated nodes paint cleanly over farther ones.
   */
  fun projectNodesSorted(
    nodes: List<RoundtableNode>,
    yawDeg: Float,
    pitchDeg: Float,
    panX: Float,
    panY: Float,
    zoom: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    ambientPhaseRad: Float = 0f,
    ambientAmplitude: Float = 1f,
  ): List<ProjectedRoundtableNode> {
    return nodes.mapIndexed { idx, node ->
      val rad = node.angleDeg * (PI / 180.0)
      val wx = (node.layer.baseRadius * cos(rad)).toFloat()
      val wy = (node.layer.baseRadius * sin(rad)).toFloat()
      val bob = (sin(ambientPhaseRad.toDouble() + idx * 0.72) * 0.032 * ambientAmplitude).toFloat()
      val wz = node.layer.elevationZ + bob
      ProjectedRoundtableNode(
        node = node,
        point = projectPoint(
          worldX = wx,
          worldY = wy,
          worldZ = wz,
          yawDeg = yawDeg,
          pitchDeg = pitchDeg,
          panX = panX,
          panY = panY,
          zoom = zoom,
          viewportWidth = viewportWidth,
          viewportHeight = viewportHeight,
        ),
      )
    }.sortedBy { it.point.depthZ }
  }

  /**
   * Computes a smooth target camera posture that rotates the selected node cleanly toward the
   * foreground-right showcase arc and zooms gently in so its glowing relationship web stands out.
   */
  fun computeFocusCamera(node: RoundtableNode): RoundtableCameraState {
    // Bring node's world angle near +68° (front-center-right foreground) for dramatic near-3D focus
    val desiredFrontAngle = 68f
    val rawYaw = desiredFrontAngle - node.angleDeg
    val normalizedYaw = (((rawYaw % 360f) + 540f) % 360f) - 180f
    val targetPitch = when (node.layer) {
      RoundtableLayer.PARTICIPANTS -> 36f
      RoundtableLayer.INITIATIVES -> 32f
      RoundtableLayer.REGIONS -> 28f
    }
    val targetZoom = when (node.layer) {
      RoundtableLayer.PARTICIPANTS -> 1.24f
      RoundtableLayer.INITIATIVES -> 1.16f
      RoundtableLayer.REGIONS -> 1.08f
    }
    return RoundtableCameraState(
      yawDeg = normalizedYaw,
      pitchDeg = targetPitch,
      panX = 0f,
      panY = -18f,
      zoom = targetZoom,
    )
  }

  /**
   * Returns the front-most projected node within [hitRadiusPx] of (tapX, tapY), or null.
   */
  fun hitTestNode(
    projectedBackToFront: List<ProjectedRoundtableNode>,
    tapX: Float,
    tapY: Float,
    hitRadiusPx: Float,
  ): RoundtableNode? {
    // Iterate front-to-back so closer nodes win clicks when overlapping
    for (i in projectedBackToFront.lastIndex downTo 0) {
      val item = projectedBackToFront[i]
      val effectiveRadius = hitRadiusPx * item.point.perspectiveScale.coerceIn(0.85f, 1.3f)
      if (hypot(tapX - item.point.screenX, tapY - item.point.screenY) <= effectiveRadius) {
        return item.node
      }
    }
    return null
  }
}
