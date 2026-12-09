package com.example.ai

import android.util.Log
import com.example.btam.BtamCaseJsonSerializer
import com.example.btam.BtamCaseRecord
import com.example.btam.GeminiBtamBriefing
import com.example.btam.NtacAssessmentTheme
import com.example.btam.WarningBehaviorIndicator
import com.example.model.AirspaceAltitudeBand
import com.example.model.BaseMapLayerType
import com.example.model.GeospatialLayerType
import com.example.model.TemporalFilterWindow
import com.example.model.UserWaypoint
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

sealed interface BtamBriefingUiState {
  data object Idle : BtamBriefingUiState
  data class Streaming(val statusLabel: String, val receivedChars: Int) : BtamBriefingUiState
  data class Success(val briefing: GeminiBtamBriefing, val modelUsed: String) : BtamBriefingUiState
  data class Error(val message: String) : BtamBriefingUiState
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
      You are the VeriScope GeoOS Tactical Situational Awareness Copilot for Hawaiʻi Island aviation, terrain, weather, and mission operations.
      Translate the operator's natural-language command into structured map configuration recommendations, correlated multi-source alerts (ADS-B, TFR/NOTAM, terrain obstacles, geofences, weather radar), and optional safe alternate waypoints in Hawaiʻi Island bounds (lat 18.9..20.3, lon -156.1..-154.8).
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

  private val btamSystemInstruction = content {
    text(
      """
      You are an analytical assistant supporting a multidisciplinary Behavioral Threat Assessment and Management (BTAM) team following U.S. Secret Service NTAC principles and Section X (Digital Ecosystem Analysis and AI-Enabled Threat Assessment).
      MANDATORY CONSTRAINTS:
      1. Focus on observable behaviors, escalation pathways, leakage indicators, context, corroboration, and credibility — never demographic profiling or deterministic prediction.
      2. Distinguish low-risk Automated Noise from Adaptive/Agentic or Human-AI Hybrid activity; explicitly note attribution uncertainty where hybrid or AI tools are suspected.
      3. Never draw conclusions from network centrality metrics alone; pair with behavioral context.
      4. Recommend ONLY prevention, safety planning, welfare checks, mediation, and supportive management interventions. NEVER recommend offensive intelligence, disruption, or targeting.
      """.trimIndent(),
    )
  }

  private val btamResponseSchema = Schema.obj(
    mapOf(
      "behavioralSignificanceSummary" to Schema.string("Contextual behavioral significance summary."),
      "detectedWarningBehaviors" to Schema.array(
        Schema.string("WarningBehaviorIndicator enum names: LEAKAGE, FIXATION, IDENTIFICATION, NOVEL_AGGRESSION, ENERGY_BURST, DIGITAL_ESCALATION_PATTERN."),
      ),
      "detectedNtacThemes" to Schema.array(
        Schema.string("NtacAssessmentTheme enum names such as STRESSORS, INTERPERSONAL_DIFFICULTIES, CONCERNING_OR_THREATENING_COMMUNICATIONS, FIXATIONS, ELICITED_CONCERN_IN_OTHERS."),
      ),
      "aiEcosystemAssessment" to Schema.string("Review of automated noise vs. adaptive/agentic or hybrid ecosystem patterns."),
      "attributionUncertaintyNotes" to Schema.string("Explicit civil-liberties and attribution uncertainty caveats."),
      "recommendedSupportiveInterventions" to Schema.array(Schema.string("Prevention-oriented supportive intervention.")),
      "protectiveFactorsToReinforce" to Schema.array(Schema.string("Protective factor to sustain or strengthen.")),
    ),
  )

  private val primaryCopilotModel: GenerativeModel by lazy {
    buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, copilotSystemInstruction, copilotResponseSchema)
  }

  private val fallbackCopilotModel: GenerativeModel by lazy {
    buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, copilotSystemInstruction, copilotResponseSchema)
  }

  private val primaryBtamModel: GenerativeModel by lazy {
    buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, btamSystemInstruction, btamResponseSchema)
  }

  private val fallbackBtamModel: GenerativeModel by lazy {
    buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, btamSystemInstruction, btamResponseSchema)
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
  ): Result<GeoOsCopilotResponse> = runCatching {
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
    parseCopilotResponse(rawJson, modelName)
  }

  suspend fun runBtamBriefing(
    caseRecord: BtamCaseRecord,
    onProgress: (String, Int) -> Unit,
  ): Result<Pair<GeminiBtamBriefing, String>> = runCatching {
    val caseJson = BtamCaseJsonSerializer.toJsonString(caseRecord)
    val fullPrompt = """
      Review the following legally authorized BTAM Section X case record and return a structured prevention-oriented briefing covering:
      - Contextual behavioral significance (NTAC Contextual, Behavioral, and Summative themes)
      - AI ecosystem classification review (noise vs. agentic/hybrid)
      - Attribution uncertainty and civil-liberties caveats
      - Multidisciplinary, prevention-oriented intervention recommendations

      CASE RECORD:
      $caseJson
    """.trimIndent()

    val (rawJson, modelName) = streamWithFailover(
      primary = primaryBtamModel,
      fallback = fallbackBtamModel,
      prompt = fullPrompt,
      onProgress = onProgress,
    )
    parseBtamBriefing(rawJson) to modelName
  }

  internal fun parseCopilotResponse(rawJson: String, modelUsed: String): GeoOsCopilotResponse {
    val obj = JSONObject(rawJson)
    val alerts = mutableListOf<String>()
    obj.optJSONArray("correlatedAlerts")?.let { arr ->
      for (i in 0 until arr.length()) {
        val line = arr.optString(i).trim()
        if (line.isNotEmpty()) alerts.add(line)
      }
    }
    val baseLayer = obj.optString("recommendedBaseLayer", "")
      .takeIf { it.isNotBlank() }
      ?.let { runCatching { BaseMapLayerType.valueOf(it) }.getOrNull() }
    val enableLayers = mutableListOf<GeospatialLayerType>()
    obj.optJSONArray("recommendedEnableLayers")?.let { arr ->
      for (i in 0 until arr.length()) {
        runCatching { GeospatialLayerType.valueOf(arr.optString(i)) }.getOrNull()
          ?.let { enableLayers.add(it) }
      }
    }
    val altBand = obj.optString("recommendedAltitudeBand", "")
      .takeIf { it.isNotBlank() }
      ?.let { runCatching { AirspaceAltitudeBand.valueOf(it) }.getOrNull() }
    val tempWindow = obj.optString("recommendedTemporalWindow", "")
      .takeIf { it.isNotBlank() }
      ?.let { runCatching { TemporalFilterWindow.valueOf(it) }.getOrNull() }
    val waypoints = mutableListOf<UserWaypoint>()
    obj.optJSONArray("alternateWaypoints")?.let { arr ->
      for (i in 0 until arr.length()) {
        val wpObj = arr.optJSONObject(i) ?: continue
        val lat = wpObj.optDouble("latitude", Double.NaN)
        val lon = wpObj.optDouble("longitude", Double.NaN)
        if (!lat.isNaN() && !lon.isNaN() && lat in 18.2..22.8 && lon in -160.8..-154.2) {
          waypoints.add(
            UserWaypoint(
              id = "ai-wp-${i + 1}",
              label = wpObj.optString("label", "ALT-${i + 1}").ifBlank { "ALT-${i + 1}" },
              latitude = lat,
              longitude = lon,
            ),
          )
        }
      }
    }
    return GeoOsCopilotResponse(
      summary = obj.optString("summary", "Operational assessment complete."),
      correlatedAlerts = alerts,
      recommendedBaseLayer = baseLayer,
      recommendedEnableLayers = enableLayers.distinct(),
      recommendedAltitudeBand = altBand,
      recommendedTemporalWindow = tempWindow,
      alternateWaypoints = waypoints,
      modelUsed = modelUsed,
    )
  }

  internal fun parseBtamBriefing(rawJson: String): GeminiBtamBriefing {
    val obj = JSONObject(rawJson)
    val behaviors = mutableListOf<WarningBehaviorIndicator>()
    obj.optJSONArray("detectedWarningBehaviors")?.let { arr ->
      for (i in 0 until arr.length()) {
        runCatching { WarningBehaviorIndicator.valueOf(arr.optString(i)) }.getOrNull()
          ?.let { behaviors.add(it) }
      }
    }
    val themes = mutableListOf<NtacAssessmentTheme>()
    obj.optJSONArray("detectedNtacThemes")?.let { arr ->
      for (i in 0 until arr.length()) {
        runCatching { NtacAssessmentTheme.valueOf(arr.optString(i)) }.getOrNull()
          ?.let { themes.add(it) }
      }
    }
    val interventions = mutableListOf<String>()
    obj.optJSONArray("recommendedSupportiveInterventions")?.let { arr ->
      for (i in 0 until arr.length()) {
        val item = arr.optString(i).trim()
        if (item.isNotEmpty()) interventions.add(item)
      }
    }
    val protective = mutableListOf<String>()
    obj.optJSONArray("protectiveFactorsToReinforce")?.let { arr ->
      for (i in 0 until arr.length()) {
        val item = arr.optString(i).trim()
        if (item.isNotEmpty()) protective.add(item)
      }
    }
    return GeminiBtamBriefing(
      behavioralSignificanceSummary = obj.optString("behavioralSignificanceSummary", ""),
      detectedWarningBehaviors = behaviors.distinct(),
      detectedNtacThemes = themes.distinct(),
      aiEcosystemAssessment = obj.optString("aiEcosystemAssessment", ""),
      attributionUncertaintyNotes = obj.optString("attributionUncertaintyNotes", ""),
      recommendedSupportiveInterventions = interventions,
      protectiveFactorsToReinforce = protective,
    )
  }
}
