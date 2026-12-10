package com.example.data

enum class DicmPhase(val code: String, val title: String, val subtitle: String) {
  DISSECT("D", "Dissect", "Deconstruct Task Agents, Platforms & COG"),
  IDENTIFY("I", "Identify", "Inverted MDMP, SWOT/PESTLE & Terrain"),
  CORRELATE("C", "Correlate", "Interactive SNA Centrality & Bridge Analysis"),
  MITIGATE("M", "Mitigate", "NIST CSF, Joint Targeting & Legal Guardrails"),
}

data class AgentTaxonomySpec(
  val code: String,
  val name: String,
  val domain: String,
  val signature: String,
  val orchidlandVulnerability: String,
  val countermeasure: String,
)

data class PlatformNodeSpec(
  val id: String,
  val name: String,
  val layer: String,
  val dependency: String,
  val bottleneckRisk: String,
)

data class LegalGuardrailSpec(
  val citation: String,
  val domain: String,
  val boundaryRule: String,
)

data class StrategicFrameworkItem(
  val category: String,
  val title: String,
  val detail: String,
)

data class OrchidlandNode(
  val id: String,
  val label: String,
  val role: String,
  val agentArchetype: String,
  val xNorm: Float,
  val yNorm: Float,
  val isHighDegreeTrap: Boolean = false,
  val isBridgeNode: Boolean = false,
)

data class OrchidlandEdge(
  val fromId: String,
  val toId: String,
  val channel: String,
)

object OrchidlandDicmData {
  const val ORCHIDLAND_LAT = 19.5519
  const val ORCHIDLAND_LON = -155.0131
  const val LOT_VACANCY_RANGE = "49–52% unbuilt dense ʻōhiʻa canopy parcels"
  const val ACCESS_SPINE = "Highway 130 & Pohaku Drive / Orchidland Drive gravel grid"
  const val FIRE_RESPONSE_UNIT = "HFD Tanker 10 (water catchment refill dependency)"

  val taskAgents = listOf(
    AgentTaxonomySpec(
      code = "AI-SRX-AG",
      name = "Synthetic Rumor & X-Platform Bot",
      domain = "Cognitive / Social",
      signature = "High-frequency coordinated copy-paste bursts lacking verifiable EXIF metadata",
      orchidlandVulnerability = "Fabricates Highway 130 closures or wildfire evacuations during emergencies",
      countermeasure = "Ingest webhook stream -> hash burst fingerprinting -> Civil Defense corroboration",
    ),
    AgentTaxonomySpec(
      code = "AI-GDV-AG",
      name = "Generative Deepfake & Voice Clone",
      domain = "Cognitive / Governance",
      signature = "Cloned dispatch or community leader audio lacking carrier STIR/SHAKEN attestation",
      orchidlandVulnerability = "Spoofs emergency alerts across informal neighborhood phone trees",
      countermeasure = "Spectrogram pitch-jitter screening & verified multi-channel dispatch signature",
    ),
    AgentTaxonomySpec(
      code = "AI-AUT-AG",
      name = "Autonomous Edge Orchestrator",
      domain = "Grid / Cyber",
      signature = "Automated command rotation across distributed inverters and IoT relays",
      orchidlandVulnerability = "Targets off-grid solar storage arrays & telemetry hubs on remote lots",
      countermeasure = "Zero-trust API tokens, rate limiting & local relay isolation",
    ),
    AgentTaxonomySpec(
      code = "HUM-OPR-AG",
      name = "Human Field Operative",
      domain = "Physical / Water / Access",
      signature = "Unlogged physical tampering along easements, gates, and catchment basins",
      orchidlandVulnerability = "49–52% vacant wooded lots permit concealed staging near easements",
      countermeasure = "HRS § 708-814 boundary documentation & community neighborhood watch logging",
    ),
    AgentTaxonomySpec(
      code = "DRONE-FCE-AG",
      name = "Uncrewed UAS Recon / Force",
      domain = "Airspace / Physical",
      signature = "Sub-canopy flight <400ft AGL carrying optical or RF payload across lot lines",
      orchidlandVulnerability = "Bypasses unlit gravel road checkpoints between Pohaku Dr & 40th Ave",
      countermeasure = "FAA Part 107 envelope correlation, Remote ID receiver logs & State v. Quiday rules",
    ),
    AgentTaxonomySpec(
      code = "SIGINT-AG",
      name = "Signals & RF Surveillance Bridge",
      domain = "Telecom / Ports",
      signature = "Low-degree 915MHz LoRa / SDR relay linking isolated clusters to external command",
      orchidlandVulnerability = "Exploits cellular dead zones along Orchidland Drive & Auliʻi Street",
      countermeasure = "Isolate low-degree / high-betweenness bridge node to fragment network graph",
    ),
  )

  val platformNodes = listOf(
    PlatformNodeSpec("P1", "Highway 130 Logistics Corridor", "Physical / Ports", "Single arterial spine from Hilo", "Total ingress bottleneck"),
    PlatformNodeSpec("P2", "Orchidland–Pohaku Gravel Grid", "Ground Mobility", "Unpaved private easements", "High response latency"),
    PlatformNodeSpec("P3", "HELCO Puna Feeder & Microgrids", "Energy Grid", "Overhead lines + off-grid inverters", "Cascading outage on fault"),
    PlatformNodeSpec("P4", "Neighborhood Catchment Basins", "Water / Fire", "HFD Tanker 10 refill access", "Dry-season suppression risk"),
    PlatformNodeSpec("P5", "915MHz / Cellular Backhaul Towers", "Telecom", "Line-of-sight RF coverage", "Canopy multipath & dead zones"),
    PlatformNodeSpec("P6", "Community Social & Dispatch Feeds", "Cognitive / Gov", "Facebook / Telegram neighborhood groups", "Rumor amplification vector"),
  )

  val legalGuardrails = listOf(
    LegalGuardrailSpec(
      citation = "State v. Quiday (141 Hawaiʻi 116)",
      domain = "Warrantless Aerial Observation",
      boundaryRule = "Protected curtilage expectations apply against targeted low-altitude aerial surveillance; document legitimate safety/public-view basis.",
    ),
    LegalGuardrailSpec(
      citation = "FAA 14 CFR Part 107",
      domain = "Small UAS Airspace Envelope",
      boundaryRule = "Max 400ft AGL, visual line-of-sight, Remote ID compliance, and strict adherence to Hilo Class D & Kīlauea/volcano TFRs.",
    ),
    LegalGuardrailSpec(
      citation = "HRS §§ 708-813 to 708-815",
      domain = "Criminal Trespass & Property Boundaries",
      boundaryRule = "Never cross fenced/posted private lots without warrant or landowner consent; restrict ground sensors to public easements.",
    ),
    LegalGuardrailSpec(
      citation = "Haw. Code R. § 4-72-13 (DOA ROD Quarantine)",
      domain = "Rapid ʻŌhiʻa Death Biosecurity",
      boundaryRule = "Mandatory boot/tire/equipment brush & 70% isopropyl sanitation before moving between Orchidland ʻōhiʻa parcels.",
    ),
  )

  val strategicFrameworks = listOf(
    StrategicFrameworkItem("Inverted MDMP", "Center of Gravity (COG)", "Command resilience depends on the single low-degree RF/coordination bridge connecting field cells to disinformation relays."),
    StrategicFrameworkItem("SWOT", "Strength / Vulnerability", "Dense canopy + 49–52% unbuilt lots hinder visual pursuit; tight neighborhood easements create predictable ingress funnels."),
    StrategicFrameworkItem("PESTLE", "Environmental & Legal", "ROD quarantine (Haw. Code R. § 4-72-13), lava zone geology, and Hawaiʻi privacy precedent dictate non-invasive passive monitoring."),
    StrategicFrameworkItem("Mitigation OKR", "Objective K1", "Reduce cross-cluster network reachability >65% by isolating the highest-betweenness bridge node rather than chasing noisy leaf bots."),
    StrategicFrameworkItem("NIST CSF + JTC", "Detect -> Respond -> Recover", "Corroborate anomalies in AlohaIsaiah (AI) Casebook before dispatching field inspection or issuing community advisories."),
  )

  val snaNodes = listOf(
    OrchidlandNode("BOT-1", "Bot Leaf A", "Cognitive Amp", "AI-SRX-AG", 0.14f, 0.22f, isHighDegreeTrap = true),
    OrchidlandNode("BOT-2", "Bot Leaf B", "Cognitive Amp", "AI-SRX-AG", 0.22f, 0.12f, isHighDegreeTrap = true),
    OrchidlandNode("BOT-3", "Bot Leaf C", "Cognitive Amp", "AI-SRX-AG", 0.10f, 0.40f, isHighDegreeTrap = true),
    OrchidlandNode("HUB-TRAP", "Rumormill Hub", "High-Degree Trap", "AI-SRX-AG", 0.26f, 0.30f, isHighDegreeTrap = true),
    OrchidlandNode("DEEP-1", "Voice Spoof", "Cognitive Proxy", "AI-GDV-AG", 0.22f, 0.50f),
    OrchidlandNode("BRIDGE-RF", "Orchidland RF Bridge", "Critical Bridge", "SIGINT-AG", 0.50f, 0.48f, isBridgeNode = true),
    OrchidlandNode("AUT-CTRL", "Edge Orchestrator", "Core Scheduler", "AI-AUT-AG", 0.72f, 0.30f),
    OrchidlandNode("UAS-1", "Canopy UAS-1", "Aerial Recon", "DRONE-FCE-AG", 0.84f, 0.18f),
    OrchidlandNode("UAS-2", "Canopy UAS-2", "Aerial Recon", "DRONE-FCE-AG", 0.88f, 0.42f),
    OrchidlandNode("OPR-NORTH", "Pohaku Scout", "Field Operative", "HUM-OPR-AG", 0.74f, 0.68f),
    OrchidlandNode("OPR-SOUTH", "36th Ave Cache", "Field Logistics", "HUM-OPR-AG", 0.54f, 0.80f),
    OrchidlandNode("CATCHMENT", "Basin Node", "Infrastructure Target", "HUM-OPR-AG", 0.30f, 0.78f),
    OrchidlandNode("HWY130-OBS", "Hwy 130 Look", "Corridor Watcher", "SIGINT-AG", 0.84f, 0.82f),
  )

  val snaEdges = listOf(
    // Cluster A: Noisy Cognitive Bot Mesh (HUB-TRAP has highest degree = 5, but redundant ring paths mean low single-point bridge criticality)
    OrchidlandEdge("HUB-TRAP", "BOT-1", "Social Webhook"),
    OrchidlandEdge("HUB-TRAP", "BOT-2", "Social Webhook"),
    OrchidlandEdge("HUB-TRAP", "BOT-3", "Social Webhook"),
    OrchidlandEdge("HUB-TRAP", "DEEP-1", "Audio Payload"),
    OrchidlandEdge("BOT-1", "BOT-2", "Bot Mesh"),
    OrchidlandEdge("BOT-2", "BOT-3", "Bot Mesh"),
    OrchidlandEdge("BOT-3", "DEEP-1", "Bot Mesh"),
    OrchidlandEdge("DEEP-1", "BOT-1", "Bot Mesh"),
    // Sole Low-Degree (deg=3) / High-Betweenness Bridge linking Cognitive, Autonomous UAS, and Ground Field clusters
    OrchidlandEdge("HUB-TRAP", "BRIDGE-RF", "Encrypted Relay"),
    OrchidlandEdge("BRIDGE-RF", "AUT-CTRL", "915MHz LoRa"),
    OrchidlandEdge("BRIDGE-RF", "OPR-NORTH", "Field Sync"),
    // Cluster B1: Autonomous UAS Cell
    OrchidlandEdge("AUT-CTRL", "UAS-1", "Part 107 Telemetry"),
    OrchidlandEdge("AUT-CTRL", "UAS-2", "Part 107 Telemetry"),
    // Cluster B2: Ground Field Cell
    OrchidlandEdge("OPR-NORTH", "OPR-SOUTH", "Easement Drop"),
    OrchidlandEdge("OPR-NORTH", "HWY130-OBS", "Ingress Watch"),
    OrchidlandEdge("OPR-NORTH", "CATCHMENT", "Visual Check"),
    OrchidlandEdge("OPR-SOUTH", "CATCHMENT", "Basin Relay"),
  )
}
