package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class ParsedSocialSignal(
  val platform: String,
  val senderId: String,
  val channel: String,
  val messageText: String,
  val timestampMs: Long,
  val hasExternalLink: Boolean,
)

data class NarrativeTriageResult(
  val coordinationRiskScore: Int,
  val classifiedAgent: String,
  val summary: String,
  val disclaimer: String,
)

data class DispatchResult(
  val ok: Boolean,
  val dryRun: Boolean,
  val statusCode: Int,
  val detail: String,
)

object FacebookConnectorParser {
  fun parseWebhookPayload(rawJson: String): List<ParsedSocialSignal> {
    if (rawJson.isBlank() || !rawJson.trimStart().startsWith("{")) return emptyList()
    val root = JSONObject(rawJson)
    val entries = root.optJSONArray("entry") ?: return emptyList()
    val out = mutableListOf<ParsedSocialSignal>()
    for (i in 0 until entries.length()) {
      val entry = entries.optJSONObject(i) ?: continue
      val messaging = entry.optJSONArray("messaging")
      if (messaging != null) {
        for (j in 0 until messaging.length()) {
          val msgObj = messaging.optJSONObject(j) ?: continue
          val sender = msgObj.optJSONObject("sender")?.optString("id") ?: "fb-anon"
          val text = msgObj.optJSONObject("message")?.optString("text").orEmpty()
          if (text.isNotBlank()) {
            out.add(
              ParsedSocialSignal(
                platform = "Facebook",
                senderId = sender,
                channel = entry.optString("id", "page-webhook"),
                messageText = text,
                timestampMs = msgObj.optLong("timestamp", System.currentTimeMillis()),
                hasExternalLink = text.contains("http://") || text.contains("https://"),
              ),
            )
          }
        }
      }
      val changes = entry.optJSONArray("changes")
      if (changes != null) {
        for (j in 0 until changes.length()) {
          val ch = changes.optJSONObject(j) ?: continue
          val value = ch.optJSONObject("value") ?: continue
          val text = value.optString("message")
          if (text.isNotBlank()) {
            out.add(
              ParsedSocialSignal(
                platform = "Facebook",
                senderId = value.optString("sender_name", "feed-post"),
                channel = ch.optString("field", "feed"),
                messageText = text,
                timestampMs = value.optLong("created_time", System.currentTimeMillis() / 1000L) * 1000L,
                hasExternalLink = text.contains("http://") || text.contains("https://"),
              ),
            )
          }
        }
      }
    }
    return out
  }
}

object TelegramConnectorParser {
  fun parseUpdateJson(rawJson: String): List<ParsedSocialSignal> {
    if (rawJson.isBlank() || !rawJson.trimStart().startsWith("{")) return emptyList()
    val root = JSONObject(rawJson)
    val updates = root.optJSONArray("result")
    val items = if (updates != null) {
      (0 until updates.length()).mapNotNull { updates.optJSONObject(it) }
    } else {
      listOf(root)
    }
    val out = mutableListOf<ParsedSocialSignal>()
    for (upd in items) {
      val msg = upd.optJSONObject("message") ?: upd.optJSONObject("channel_post") ?: continue
      val text = msg.optString("text")
      if (text.isBlank()) continue
      val chatTitle = msg.optJSONObject("chat")?.optString("title")
        ?: msg.optJSONObject("chat")?.optString("username")
        ?: "telegram-channel"
      val fromName = msg.optJSONObject("from")?.optString("username") ?: chatTitle
      out.add(
        ParsedSocialSignal(
          platform = "Telegram",
          senderId = fromName,
          channel = chatTitle,
          messageText = text,
          timestampMs = msg.optLong("date", System.currentTimeMillis() / 1000L) * 1000L,
          hasExternalLink = text.contains("http://") || text.contains("https://") || text.contains("t.me/"),
        ),
      )
    }
    return out
  }
}

object SampleNarrativeAiRepository {
  // Deterministic keyword/burst triage; no external LLM call is performed unless explicitly requested.
  fun triageSignal(signal: ParsedSocialSignal): NarrativeTriageResult {
    val lower = signal.messageText.lowercase()
    val urgencyHits = listOf("evacuate", "closure", "hwy 130", "highway 130", "bridge out", "urgent", "lockdown")
      .count { lower.contains(it) }
    val spoofHits = listOf("forwarded", "audio clip", "share immediately", "deleted soon")
      .count { lower.contains(it) }
    val score = (20 + urgencyHits * 22 + spoofHits * 18 + if (signal.hasExternalLink) 15 else 0)
      .coerceIn(10, 98)

    val agent = when {
      spoofHits > 0 -> "AI-GDV-AG"
      score >= 60 -> "AI-SRX-AG"
      else -> "HUM-OPR-AG"
    }

    return NarrativeTriageResult(
      coordinationRiskScore = score,
      classifiedAgent = agent,
      summary = "${signal.platform} signal from ${signal.senderId} scored $score/100 ($agent heuristic match).",
      disclaimer = "Deterministic sample heuristic triage (no external generative AI backend enabled).",
    )
  }
}

class SocialDispatchRepository(
  private val clientProvider: () -> OkHttpClient = { SharedHttpClient.instance },
) {
  suspend fun dispatchAdvisory(
    endpointUrl: String,
    bearerToken: String,
    payloadText: String,
    dryRun: Boolean = true,
  ): DispatchResult = withContext(Dispatchers.IO) {
    if (dryRun || endpointUrl.isBlank()) {
      return@withContext DispatchResult(
        ok = true,
        dryRun = true,
        statusCode = 200,
        detail = "Dry-run validated (${payloadText.length} chars) — no external webhook transmitted.",
      )
    }
    runCatching {
      val jsonBody = JSONObject().apply {
        put("text", payloadText)
        put("source", "VeriScope")
      }.toString()
      val reqBuilder = Request.Builder()
        .url(endpointUrl.trim())
        .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
      if (bearerToken.isNotBlank()) {
        reqBuilder.header("Authorization", "Bearer ${bearerToken.trim()}")
      }
      clientProvider().newCall(reqBuilder.build()).execute().use { resp ->
        DispatchResult(
          ok = resp.isSuccessful,
          dryRun = false,
          statusCode = resp.code,
          detail = "HTTP ${resp.code} from webhook endpoint",
        )
      }
    }.getOrElse { err ->
      DispatchResult(
        ok = false,
        dryRun = false,
        statusCode = 0,
        detail = err.message ?: "Dispatch error",
      )
    }
  }
}
