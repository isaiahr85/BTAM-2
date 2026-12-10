package com.example.ai

import android.util.Log
import com.example.model.AirspaceAltitudeBand
import com.example.model.BaseMapLayerType
import com.example.model.GeospatialLayerType
import com.example.model.TemporalFilterWindow
import com.example.model.UserWaypoint
import com.example.watch.DigitalTrafficAnomaly
import com.example.watch.GeminiWatchBriefing
import com.example.watch.ScrapedSocialItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class GeoOsCopilotResponse(
  val summary: String,
  val correlatedAlerts: List<String>,
  val recommendedBaseLayer: BaseMapLayerType?,
  val recommendedEnableLayers: List<GeospatialLayerType>,
  val recommendedAltitudeBand: AirspaceAltitudeBand?,
  val recommendedTemporalWindow: TemporalFilterWindow?,
  val alternateWaypoints: List<UserWaypoint>,
  val modelUsed: String,
)

sealed interface CopilotUiState {
  data object Idle : CopilotUiState
  data class Streaming(val statusLabel: String, val receivedChars: Int) : CopilotUiState
  data class Success(val response: GeoOsCopilotResponse) : CopilotUiState
  data class Error(val message: String) : CopilotUiState
}

class GeoOsCopilotService {
  companion object {
    private const val TAG = "GeoOsCopilotService"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L
  }

  private val copilotSystemInstruction = content {
    text(
      """
      You are the AlohaIsaiah (AI) GeoOS Tactical Situational Awareness Copilot for Hawaiʻi Island aviation, transportation, weather, GroundOps, and emergency operations.
      Translate the operator's natural-language command into structured map configuration recommendations, correlated multi-source alerts (HDOT, GoAkamai, ADS-B, TFR/NOTAM, terrain obstacles, geofences, weather radar, GroundOps hazards), and optional safe alternate waypoints in Hawaiʻi Island bounds (lat 18.9..20.3, lon -156.1..-154.8).
      Only use valid enum names for recommendedBaseLayer, recommendedEnableLayers, recommendedAltitudeBand, and recommendedTemporalWindow.
      Never invent fake sensor readings; correlate only from the supplied operational snapshot.
      """.trimIndent(),
    )
  }

  private val copilotResponseSchema = Schema.obj(
    mapOf(
      "summary" to Schema.string("Concise tactical briefing answering the operator's request."),
      "correlatedAlerts" to Schema.array(Schema.string("Actionable correlated alert line.")),
      "recommendedBaseLayer" to Schema.string(
        "Optional BaseMapLayerType enum name: SATELLITE_IMAGERY, OPEN_STREET_MAP, AERONAUTICAL_CHART, TERRAIN_DEM, MARINE_NAV_CHART, or empty string.",
      ),
      "recommendedEnableLayers" to Schema.array(
        Schema.string(
          "GeospatialLayerType enum names such as DOPPLER_RADAR, LIGHTNING_CELLS, AIRSPACE_ZONES, TERRAIN_3D_HEATMAP, GEOFENCES, ADSB_TRAFFIC, FLIGHT_ROUTES, SATELLITE_GIBS, MISSION_SAR, MISSION_HAZARDS, MISSION_DRONE_CORRIDORS.",
        ),
      ),
      "recommendedAltitudeBand" to Schema.string(
        "Optional AirspaceAltitudeBand enum name: ALL, LOW_UAS, SURFACE_TO_2500, TERMINAL_2500_10K, HIGH_10K_FL180, FL180_PLUS, or empty string.",
      ),
      "recommendedTemporalWindow" to Schema.string(
        "Optional TemporalFilterWindow enum name: CURRENT, PLUS_1H, PLUS_6H, PLUS_24H, CUSTOM, or empty string.",
      ),
      "alternateWaypoints" to Schema.array(
        Schema.obj(
          mapOf(
            "label" to Schema.string("Short waypoint label."),
            "latitude" to Schema.double("Latitude in decimal degrees."),
            "longitude" to Schema.double("Longitude in decimal degrees."),
          ),
        ),
      ),
    ),
    optionalProperties = listOf(
      "recommendedBaseLayer",
      "recommendedAltitudeBand",
      "recommendedTemporalWindow",
      "alternateWaypoints",
    ),
  )

  private val watchSystemInstruction = content {
    text(
      """
      You are the AlohaIsaiah (AI) Multi-Agency Situational Awareness & Anti-Terrorist Watch Analyst for Hawaiʻi Island.
      Analyze scraped public social streams, anonymous zero-collection bystander hazard reports, digital/roadway traffic anomalies (HDOT, GoAkamai, ADS-B), RF/link degradation, and COOP posture.
      MANDATORY PRINCIPLES:
      1. Focus strictly on observable critical-infrastructure threats, corridor blockages, suspicious physical/cyber/RF anomalies, and public safety verification.
      2. Distinguish unverified social noise or rumors from corroborated multi-agency telemetry; explicitly call out corroboration gaps and zero-PII bystander privacy boundaries.
      3. Recommend lawful multi-agency coordination, infrastructure hardening, public safety advisories, and GroundOps continuity actions (Upper Ainaloa, HPP East, Nanawale, Orchidland 40th FOB, Kaʻū).
      """.trimIndent(),
    )
  }

  private val watchResponseSchema = Schema.obj(
    mapOf(
      "watchSummary" to Schema.string("Executive multi-agency situational awareness & anti-terror watch summary."),
      "elevatedWatchIndicators" to Schema.array(Schema.string("Observed threat, suspicious activity, or disruption indicator.")),
      "criticalInfrastructureRisks" to Schema.array(Schema.string("Power, fiber, Highway 130, harbor, airport, or RF risk.")),
      "digitalTrafficAnomalies" to Schema.array(Schema.string("Correlated roadway, ADS-B, social velocity, or RF anomaly.")),
      "multiAgencyActions" to Schema.array(Schema.string("Recommended multi-agency verification, safety, or COOP action.")),
      "corroborationCaveats" to Schema.string("Attribution uncertainty, unverified rumor caveats, and privacy compliance notes."),
    ),
  )

  private val primaryCopilotModel: GenerativeModel by lazy {
    buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, copilotSystemInstruction, copilotResponseSchema)
  }

  private val fallbackCopilotModel: GenerativeModel by lazy {
    buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, copilotSystemInstruction, copilotResponseSchema)
  }

  private val primaryWatchModel: GenerativeModel by lazy {
    buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, watchSystemInstruction, watchResponseSchema)
  }

  private val fallbackWatchModel: GenerativeModel by lazy {
    buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, watchSystemInstruction, watchResponseSchema)
  }

  private fun buildStructuredModel(
    modelName: String,
    thinkingLevel: ThinkingLevel,
    sysInstruction: com.google.firebase.ai.type.Content,
    schema: Schema,
  ): GenerativeModel {
    return Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = sysInstruction,
      generationConfig = generationConfig {
        temperature = 0.2f
        maxOutputTokens = 4096
        responseMimeType = "application/json"
        responseSchema = schema
        thinkingConfig = thinkingConfig {
          this.thinkingLevel = thinkingLevel
        }
      },
    )
  }

  private fun isTransientFailoverError(err: Throwable): Boolean {
    if (err is TimeoutCancellationException || err is RequestTimeoutException || err is QuotaExceededException) {
      return true
    }
    if (err is ServerException) {
      val msg = err.message.orEmpty()
      return msg.contains("429") || msg.contains("503") || msg.contains("504") ||
        msg.contains("UNAVAILABLE", ignoreCase = true) ||
        msg.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
        msg.contains("DEADLINE_EXCEEDED", ignoreCase = true)
    }
    return false
  }

  private suspend fun streamWithFailover(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    prompt: String,
    onProgress: (String, Int) -> Unit,
  ): Pair<String, String> {
    try {
      val text = withTimeout(PRIMARY_TIMEOUT_MS) {
        val sb = StringBuilder()
        onProgress("Streaming $PRIMARY_MODEL...", 0)
        primary.generateContentStream(prompt).collect { chunk ->
          chunk.text?.let { part ->
            sb.append(part)
            onProgress("Streaming $PRIMARY_MODEL...", sb.length)
          }
        }
        sb.toString()
      }
      if (text.isBlank()) error("Empty structured response from $PRIMARY_MODEL.")
      return text to PRIMARY_MODEL
    } catch (timeout: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", timeout)
    } catch (ce: CancellationException) {
      throw ce
    } catch (err: Throwable) {
      if (!isTransientFailoverError(err)) {
        Log.e(TAG, "Non-transient Firebase AI Logic error on $PRIMARY_MODEL", err)
        throw err
      }
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Transient Firebase AI Logic error; failing over to $FALLBACK_MODEL", err)
    }

    val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
      val sb = StringBuilder()
      onProgress("Failover streaming $FALLBACK_MODEL...", 0)
      fallback.generateContentStream(prompt).collect { chunk ->
        chunk.text?.let { part ->
          sb.append(part)
          onProgress("Failover streaming $FALLBACK_MODEL...", sb.length)
        }
      }
      sb.toString()
    }
    if (fallbackText.isBlank()) error("Empty structured response from $FALLBACK_MODEL.")
    return fallbackText to FALLBACK_MODEL
  }

  suspend fun runCopilotQuery(
    operatorPrompt: String,
    mapContextJson: String,
    onProgress: (String, Int) -> Unit,
  ): Result<GeoOsCopilotResponse> = try {
    val fullPrompt = """
      OPERATOR COMMAND:
      $operatorPrompt

      CURRENT GEOOS OPERATIONAL SNAPSHOT:
      $mapContextJson
    """.trimIndent()

    val (rawJson, modelName) = streamWithFailover(
      primary = primaryCopilotModel,
      fallback = fallbackCopilotModel,
      prompt = fullPrompt,
      onProgress = onProgress,
    )
    Result.success(parseCopilotResponse(rawJson, modelName))
  } catch (ce: CancellationException) {
    throw ce
  } catch (err: Throwable) {
    Result.failure(err)
  }

  suspend fun runMultiAgencyWatchBriefing(
    coopPostureLabel: String,
    scrapedItems: List<ScrapedSocialItem>,
    trafficAnomalies: List<DigitalTrafficAnomaly>,
    onProgress: (String, Int) -> Unit,
  ): Result<Pair<GeminiWatchBriefing, String>> = try {
    val snapshotJson = buildWatchContextJson(coopPostureLabel, scrapedItems, trafficAnomalies)
    val prompt = """
      Analyze this live Hawaiʻi Island Multi-Agency Situational Awareness snapshot combining scraped social feeds, zero-collection bystander reports, digital/roadway traffic monitors, and COOP posture.
      Return structured JSON for the Watch Desk.

      OPERATIONAL SNAPSHOT JSON:
      $snapshotJson
    """.trimIndent()

    val (rawJson, modelName) = streamWithFailover(
      primary = primaryWatchModel,
      fallback = fallbackWatchModel,
      prompt = prompt,
      onProgress = onProgress,
    )
    Result.success(parseWatchBriefing(rawJson) to modelName)
  } catch (ce: CancellationException) {
    throw ce
  } catch (err: Throwable) {
    Result.failure(err)
  }

  internal fun buildWatchContextJson(
    coopPostureLabel: String,
    scrapedItems: List<ScrapedSocialItem>,
    trafficAnomalies: List<DigitalTrafficAnomaly>,
  ): String {
    val itemsArr = JSONArray().apply {
      scrapedItems.take(15).forEach { item ->
        put(
          JSONObject()
            .put("platform", item.sourcePlatform)
            .put("category", item.watchCategory.name)
            .put("riskScore", item.riskScore)
            .put("corroborated", item.corroborated)
            .put("headline", item.headline)
            .put("indicators", JSONArray(item.matchedIndicators)),
        )
      }
    }
    val trafficArr = JSONArray().apply {
      trafficAnomalies.forEach { a ->
        put(
          JSONObject()
            .put("corridor", a.corridor)
            .put("domain", a.domain)
            .put("status", a.statusLabel)
            .put("risk", a.riskLevel.name)
            .put("detail", a.detail),
        )
      }
    }
    return JSONObject()
      .put("coopPosture", coopPostureLabel)
      .put("scrapedSocialCount", scrapedItems.size)
      .put("scrapedItems", itemsArr)
      .put("digitalTrafficAnomalies", trafficArr)
      .toString()
  }

  internal fun parseCopilotResponse(rawJson: String, modelUsed: String): GeoOsCopilotResponse {
    val root = JSONObject(rawJson)
    val summary = root.optString("summary", "Operational snapshot analyzed.")
    val alerts = buildList {
      val arr = root.optJSONArray("correlatedAlerts")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val line = arr.optString(i).trim()
          if (line.isNotEmpty()) add(line)
        }
      }
    }
    val baseLayer = root.optString("recommendedBaseLayer", "")
      .takeIf { it.isNotBlank() }
      ?.let { name -> BaseMapLayerType.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } }

    val enableLayers = buildList {
      val arr = root.optJSONArray("recommendedEnableLayers")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val name = arr.optString(i).trim()
          GeospatialLayerType.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { add(it) }
        }
      }
    }
    val altBand = root.optString("recommendedAltitudeBand", "")
      .takeIf { it.isNotBlank() }
      ?.let { name -> AirspaceAltitudeBand.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } }

    val tempWindow = root.optString("recommendedTemporalWindow", "")
      .takeIf { it.isNotBlank() }
      ?.let { name -> TemporalFilterWindow.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } }

    val waypoints = buildList {
      val arr = root.optJSONArray("alternateWaypoints")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val label = obj.optString("label", "Alt WP ${i + 1}")
          val lat = obj.optDouble("latitude", Double.NaN)
          val lon = obj.optDouble("longitude", Double.NaN)
          if (!lat.isNaN() && !lon.isNaN() && lat in 18.5..22.5 && lon in -161.0..-154.0) {
            add(UserWaypoint(id = "ai-wp-$i", label = label, latitude = lat, longitude = lon))
          }
        }
      }
    }

    return GeoOsCopilotResponse(
      summary = summary,
      correlatedAlerts = alerts,
      recommendedBaseLayer = baseLayer,
      recommendedEnableLayers = enableLayers,
      recommendedAltitudeBand = altBand,
      recommendedTemporalWindow = tempWindow,
      alternateWaypoints = waypoints,
      modelUsed = modelUsed,
    )
  }

  internal fun parseWatchBriefing(rawJson: String): GeminiWatchBriefing {
    val root = JSONObject(rawJson)
    fun readStrings(key: String): List<String> {
      val arr = root.optJSONArray(key) ?: return emptyList()
      return (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
    }
    return GeminiWatchBriefing(
      watchSummary = root.optString("watchSummary", "Multi-agency watch telemetry analyzed."),
      elevatedWatchIndicators = readStrings("elevatedWatchIndicators"),
      criticalInfrastructureRisks = readStrings("criticalInfrastructureRisks"),
      digitalTrafficAnomalies = readStrings("digitalTrafficAnomalies"),
      multiAgencyActions = readStrings("multiAgencyActions"),
      corroborationCaveats = root.optString(
        "corroborationCaveats",
        "Corroborate all unverified social and anonymous bystander signals against official Hawaiʻi multi-agency telemetry before escalation.",
      ),
    )
  }
}
