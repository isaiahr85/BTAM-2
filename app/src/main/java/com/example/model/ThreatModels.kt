package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ThreatSector(
  val firestoreKey: String,
  val label: String,
  val subtitle: String,
) {
  PORTS("ports", "Ports", "Maritime, Hilo Harbor & supply corridors"),
  TELECOM("telecom", "Telecom", "RF relay, microwave & mesh backhaul"),
  GRID("grid", "Grid", "HELCO substations, microgrids & feeders"),
  WATER("water", "Water", "Catchment tanks, pump stations & wells"),
  GOVERNANCE("governance", "Governance", "Emergency access, civil coordination & law"),
  COGNITIVE("cognitive", "Cognitive", "Disinfo amplification & synthetic personas"),
  CYBER("cyber", "Cyber", "Sensor spoofing, API abuse & perimeter intrusion");

  companion object {
    fun fromKey(key: String?): ThreatSector =
      entries.firstOrNull { it.firestoreKey.equals(key, ignoreCase = true) } ?: CYBER
  }
}

enum class ThreatSeverity(val label: String, val priority: Int) {
  CRITICAL("Critical", 5),
  WARNING("Warning", 4),
  CAUTION("Caution", 3),
  INFO("Info", 2),
  NORMAL("Normal", 1);

  companion object {
    fun fromKey(key: String?): ThreatSeverity =
      entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: INFO
  }
}

enum class TaskAgentArchetype(val code: String, val displayName: String) {
  AI_SRX_AG("AI-SRX-AG", "Generative Synthesis & Misinfo"),
  AI_GDV_AG("AI-GDV-AG", "Generative Deepfake & Voice Clone"),
  AI_AUT_AG("AI-AUT-AG", "Autonomous Orchestrator"),
  HUM_OPR_AG("HUM-OPR-AG", "Human Field Operative"),
  DRONE_FCE_AG("DRONE-FCE-AG", "Uncrewed UAS Recon / Force"),
  SIGINT_AG("SIGINT-AG", "Signals & RF Surveillance"),
  HYBRID("HYBRID", "Hybrid Multi-Agent Cell");

  companion object {
    fun fromCode(code: String?): TaskAgentArchetype =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: HYBRID
  }
}

enum class SnaSignature(val firestoreKey: String, val label: String) {
  HIGH_DEGREE_TRAP("HIGH_DEGREE_TRAP", "High-Degree Trap (Peripheral)"),
  LOW_DEGREE_HIGH_BETWEENNESS(
    "LOW_DEGREE_HIGH_BETWEENNESS",
    "Low-Degree / High-Betweenness Bridge",
  ),
  HIGH_CLOSENESS("HIGH_CLOSENESS", "High-Closeness Propagator"),
  HIGH_EIGENVECTOR("HIGH_EIGENVECTOR", "High-Eigenvector Core Controller");

  companion object {
    fun fromKey(key: String?): SnaSignature =
      entries.firstOrNull { it.firestoreKey.equals(key, ignoreCase = true) }
        ?: LOW_DEGREE_HIGH_BETWEENNESS
  }
}

enum class MitigationStatus(val label: String) {
  OPEN("Open"),
  CONTAINED("Contained"),
  MITIGATED("Mitigated");

  companion object {
    fun fromKey(key: String?): MitigationStatus =
      entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: OPEN
  }
}

enum class CaseStatus(val label: String) {
  OPEN("Open"),
  CORROBORATED("Corroborated"),
  ARCHIVED("Archived");

  companion object {
    fun fromKey(key: String?): CaseStatus =
      entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: OPEN
  }
}

@Keep
@IgnoreExtraProperties
data class ThreatRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val sector: String = ThreatSector.CYBER.firestoreKey,
  val title: String = "",
  val summary: String? = null,
  val severity: String = ThreatSeverity.INFO.name,
  val agentArchetype: String = TaskAgentArchetype.HYBRID.code,
  val snaSignature: String = SnaSignature.LOW_DEGREE_HIGH_BETWEENNESS.firestoreKey,
  val indicators: List<String>? = emptyList(),
  val mitigationStatus: String = MitigationStatus.OPEN.name,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  // Null-safe accessor fixing Error 5 ("threat.indicators || []")
  fun safeIndicators(): List<String> = indicators.orEmpty()
  fun sectorEnum(): ThreatSector = ThreatSector.fromKey(sector)
  fun severityEnum(): ThreatSeverity = ThreatSeverity.fromKey(severity)
  fun agentEnum(): TaskAgentArchetype = TaskAgentArchetype.fromCode(agentArchetype)
  fun snaEnum(): SnaSignature = SnaSignature.fromKey(snaSignature)
  fun statusEnum(): MitigationStatus = MitigationStatus.fromKey(mitigationStatus)

  fun toCreateMap(ownerUid: String): Map<String, Any> {
    val cleanTitle = title.trim().take(120)
    val cleanSummary = summary?.trim()?.takeIf { it.isNotEmpty() }?.take(600)
    val cleanIndicators = safeIndicators()
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .take(25)
    return buildMap {
      put("userId", ownerUid)
      put("sector", ThreatSector.fromKey(sector).firestoreKey)
      put("title", cleanTitle)
      if (cleanSummary != null) put("summary", cleanSummary)
      put("severity", ThreatSeverity.fromKey(severity).name)
      put("agentArchetype", TaskAgentArchetype.fromCode(agentArchetype).code)
      put("snaSignature", SnaSignature.fromKey(snaSignature).firestoreKey)
      put("indicators", cleanIndicators)
      put("mitigationStatus", MitigationStatus.fromKey(mitigationStatus).name)
      put("createdAt", FieldValue.serverTimestamp())
      put("updatedAt", FieldValue.serverTimestamp())
    }
  }

  fun toUpdateMap(): Map<String, Any> {
    val cleanTitle = title.trim().take(120)
    val cleanSummary = summary?.trim()?.take(600)
    val cleanIndicators = safeIndicators()
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .take(25)
    return buildMap {
      put("title", cleanTitle)
      if (!cleanSummary.isNullOrEmpty()) put("summary", cleanSummary)
      put("severity", ThreatSeverity.fromKey(severity).name)
      put("agentArchetype", TaskAgentArchetype.fromCode(agentArchetype).code)
      put("snaSignature", SnaSignature.fromKey(snaSignature).firestoreKey)
      put("indicators", cleanIndicators)
      put("mitigationStatus", MitigationStatus.fromKey(mitigationStatus).name)
      put("updatedAt", FieldValue.serverTimestamp())
    }
  }
}

@Keep
@IgnoreExtraProperties
data class CaseDossierRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val caseNumber: String = "",
  val title: String = "",
  val sector: String = ThreatSector.GOVERNANCE.firestoreKey,
  val status: String = CaseStatus.OPEN.name,
  val latitude: Double = 19.5519,
  val longitude: Double = -155.0131,
  val notes: String? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun sectorEnum(): ThreatSector = ThreatSector.fromKey(sector)
  fun statusEnum(): CaseStatus = CaseStatus.fromKey(status)

  fun toCreateMap(ownerUid: String): Map<String, Any> {
    val cleanCaseNum = caseNumber.trim().take(40)
    val cleanTitle = title.trim().take(140)
    val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1200)
    return buildMap {
      put("userId", ownerUid)
      put("caseNumber", cleanCaseNum)
      put("title", cleanTitle)
      put("sector", ThreatSector.fromKey(sector).firestoreKey)
      put("status", CaseStatus.fromKey(status).name)
      put("latitude", latitude.coerceIn(-90.0, 90.0))
      put("longitude", longitude.coerceIn(-180.0, 180.0))
      if (cleanNotes != null) put("notes", cleanNotes)
      put("createdAt", FieldValue.serverTimestamp())
      put("updatedAt", FieldValue.serverTimestamp())
    }
  }

  fun toUpdateMap(): Map<String, Any> {
    val cleanTitle = title.trim().take(140)
    val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1200)
    return buildMap {
      put("title", cleanTitle)
      put("sector", ThreatSector.fromKey(sector).firestoreKey)
      put("status", CaseStatus.fromKey(status).name)
      put("latitude", latitude.coerceIn(-90.0, 90.0))
      put("longitude", longitude.coerceIn(-180.0, 180.0))
      if (cleanNotes != null) put("notes", cleanNotes)
      put("updatedAt", FieldValue.serverTimestamp())
    }
  }
}

object OrchidlandSampleFactory {
  fun sampleThreatForSector(sector: ThreatSector, userId: String): ThreatRecord {
    return when (sector) {
      ThreatSector.PORTS -> ThreatRecord(
        userId = userId,
        sector = sector.firestoreKey,
        title = "Hilo Bay Dock Logistics Spoofing",
        summary = "AIS beacon drift flagged adjacent to Pier 1 container laydown affecting Highway 130 freight timing.",
        severity = ThreatSeverity.WARNING.name,
        agentArchetype = TaskAgentArchetype.SIGINT_AG.code,
        snaSignature = SnaSignature.LOW_DEGREE_HIGH_BETWEENNESS.firestoreKey,
        indicators = listOf("AIS MMSI mismatch", "Hwy 130 staging delay"),
        mitigationStatus = MitigationStatus.OPEN.name,
      )
      ThreatSector.TELECOM -> ThreatRecord(
        userId = userId,
        sector = sector.firestoreKey,
        title = "Orchidland Drive 915MHz LoRa Relay Probe",
        summary = "Low-degree bridge node observed relaying burst telemetry across dead-zone parcels between 36th and 40th Ave.",
        severity = ThreatSeverity.CRITICAL.name,
        agentArchetype = TaskAgentArchetype.SIGINT_AG.code,
        snaSignature = SnaSignature.LOW_DEGREE_HIGH_BETWEENNESS.firestoreKey,
        indicators = listOf("915MHz burst chirp", "Parcel edge dead-zone", "Relay Hop-3"),
        mitigationStatus = MitigationStatus.OPEN.name,
      )
      ThreatSector.GRID -> ThreatRecord(
        userId = userId,
        sector = sector.firestoreKey,
        title = "Puna Feeder Voltage Sag Anomaly",
        summary = "Irregular inverter telemetry reported on off-grid solar storage cluster near Pohaku Drive.",
        severity = ThreatSeverity.CAUTION.name,
        agentArchetype = TaskAgentArchetype.AI_AUT_AG.code,
        snaSignature = SnaSignature.HIGH_CLOSENESS.firestoreKey,
        indicators = listOf("Harmonic spike 60.4Hz", "Inverter telemetry drop"),
        mitigationStatus = MitigationStatus.OPEN.name,
      )
      ThreatSector.WATER -> ThreatRecord(
        userId = userId,
        sector = sector.firestoreKey,
        title = "Unsealed Catchment Ingress Alert",
        summary = "HFD Tanker 10 refill basin staging point requires perimeter biosecurity inspection per ROD protocol.",
        severity = ThreatSeverity.WARNING.name,
        agentArchetype = TaskAgentArchetype.HUM_OPR_AG.code,
        snaSignature = SnaSignature.LOW_DEGREE_HIGH_BETWEENNESS.firestoreKey,
        indicators = listOf("Basin valve seal", "ROD brush check"),
        mitigationStatus = MitigationStatus.OPEN.name,
      )
      ThreatSector.GOVERNANCE -> ThreatRecord(
        userId = userId,
        sector = sector.firestoreKey,
        title = "Emergency Egress Route Encroachment",
        summary = "Unpermitted barricade blocking secondary gravel easement feeding Pohaku Drive access.",
        severity = ThreatSeverity.WARNING.name,
        agentArchetype = TaskAgentArchetype.HUM_OPR_AG.code,
        snaSignature = SnaSignature.HIGH_EIGENVECTOR.firestoreKey,
        indicators = listOf("HRS 708-814 boundary", "Easement clearance"),
        mitigationStatus = MitigationStatus.OPEN.name,
      )
      ThreatSector.COGNITIVE -> ThreatRecord(
        userId = userId,
        sector = sector.firestoreKey,
        title = "Synthetic Evacuation Rumor Cluster",
        summary = "High-degree bot accounts amplifying fabricated Highway 130 closure bulletins ahead of civil defense briefing.",
        severity = ThreatSeverity.CRITICAL.name,
        agentArchetype = TaskAgentArchetype.AI_SRX_AG.code,
        snaSignature = SnaSignature.HIGH_DEGREE_TRAP.firestoreKey,
        indicators = listOf("Copy-paste cadence 12s", "Zero local EXIF", "Bot cluster A"),
        mitigationStatus = MitigationStatus.OPEN.name,
      )
      ThreatSector.CYBER -> ThreatRecord(
        userId = userId,
        sector = sector.firestoreKey,
        title = "Low-Altitude UAS Optical Sweep",
        summary = "Part 107 altitude envelope monitoring flagged hovering rotorcraft below tree canopy over dense ʻōhiʻa parcel.",
        severity = ThreatSeverity.CRITICAL.name,
        agentArchetype = TaskAgentArchetype.DRONE_FCE_AG.code,
        snaSignature = SnaSignature.HIGH_EIGENVECTOR.firestoreKey,
        indicators = listOf("2.4GHz OcuSync", "Canopy hover <180ft AGL"),
        mitigationStatus = MitigationStatus.OPEN.name,
      )
    }
  }
}
