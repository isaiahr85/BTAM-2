package com.example.bystander

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Dedicated, isolated OkHttpClient transport for ANONYMOUS_BYSTANDER traffic:
 * - No cookies, no disk cache, TLS-only, no redirects
 * - Strips any accidental auth, Firebase, Android package, or custom User-Agent headers
 * - Sends receipt hashes strictly in POST JSON bodies so hashes never enter URL logs
 */
class HttpZeroCollectionTransport(
  private val relayBaseUrl: String,
) : ZeroCollectionTransport {

  override val isLiveEdgeRelay: Boolean = true

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  internal val anonymousClient: OkHttpClient = OkHttpClient.Builder()
    .cookieJar(CookieJar.NO_COOKIES)
    .cache(null)
    .followRedirects(false)
    .followSslRedirects(false)
    .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .writeTimeout(20, TimeUnit.SECONDS)
    .addNetworkInterceptor(
      Interceptor { chain ->
        val cleanRequest = chain.request().newBuilder()
          .removeHeader("Authorization")
          .removeHeader("Cookie")
          .removeHeader("X-Firebase-AppCheck")
          .removeHeader("X-Android-Package")
          .removeHeader("X-Android-Cert")
          .removeHeader("X-Client-Data")
          .header("User-Agent", "VeriScope-Anonymous-Intake/1.0")
          .header("Cache-Control", "no-store")
          .header("DNT", "1")
          .build()
        chain.proceed(cleanRequest)
      },
    )
    .build()

  override suspend fun dispatchAnonymousReport(
    payload: ZeroCollectionBystanderPayload,
    strippedHeaders: Map<String, String>,
  ) = withContext(Dispatchers.IO) {
    val bodyJson = encodeSubmitPayloadJson(payload)
    executePost(
      endpoint = "${relayBaseUrl.trimEnd('/')}/bystanderSubmitReport",
      bodyJson = bodyJson,
      strippedHeaders = strippedHeaders,
    )
    Unit
  }

  override suspend fun fetchTwoWayReplies(
    receiptHashSha256: String,
    strippedHeaders: Map<String, String>,
  ): List<TwoWayAnonymousMessage> = withContext(Dispatchers.IO) {
    val bodyJson = JSONObject().put("receiptHashSha256", receiptHashSha256).toString()
    val responseBody = executePost(
      endpoint = "${relayBaseUrl.trimEnd('/')}/bystanderFetchReplies",
      bodyJson = bodyJson,
      strippedHeaders = strippedHeaders,
    )
    parseMessagesJson(responseBody)
  }

  override suspend fun sendTwoWayReply(
    receiptHashSha256: String,
    sanitizedMessage: String,
    coarseTimestampEpochMs: Long,
    strippedHeaders: Map<String, String>,
  ) = withContext(Dispatchers.IO) {
    val bodyJson = JSONObject()
      .put("receiptHashSha256", receiptHashSha256)
      .put("sanitizedMessage", sanitizedMessage)
      .put("coarseTimestampEpochMs", coarseTimestampEpochMs)
      .toString()
    executePost(
      endpoint = "${relayBaseUrl.trimEnd('/')}/bystanderPostReply",
      bodyJson = bodyJson,
      strippedHeaders = strippedHeaders,
    )
    Unit
  }

  private fun executePost(
    endpoint: String,
    bodyJson: String,
    strippedHeaders: Map<String, String>,
  ): String {
    val requestBuilder = Request.Builder()
      .url(endpoint)
      .post(bodyJson.toRequestBody(jsonMediaType))

    strippedHeaders.forEach { (k, v) -> requestBuilder.header(k, v) }

    anonymousClient.newCall(requestBuilder.build()).execute().use { response ->
      val bodyString = response.body?.string().orEmpty()
      if (!response.isSuccessful) {
        throw IOException("Anonymous relay rejected request (HTTP ${response.code}).")
      }
      return bodyString
    }
  }

  companion object {
    internal fun encodeSubmitPayloadJson(payload: ZeroCollectionBystanderPayload): String {
      val attachments = JSONArray()
      payload.sanitizedAttachmentsBase64.forEach { attachments.put(it) }
      val root = JSONObject()
        .put("receiptHashSha256", payload.receiptHashSha256)
        .put("coarseSubmittedEpochMs", payload.coarseSubmittedEpochMs)
        .put("concernCategory", payload.concernCategory.name)
        .put("isEmergencyImminent", payload.isEmergencyImminent)
        .put("incidentDescription", payload.incidentDescription)
        .put("voluntarilyMentionedLocation", payload.voluntarilyMentionedLocation ?: JSONObject.NULL)
        .put("sanitizedAttachmentsBase64", attachments)
        .put("policyAttestationVersion", payload.policyAttestationVersion)
      return root.toString()
    }

    internal fun parseMessagesJson(rawJson: String): List<TwoWayAnonymousMessage> {
      if (rawJson.isBlank()) return emptyList()
      val arr = JSONArray(rawJson)
      val out = ArrayList<TwoWayAnonymousMessage>(arr.length())
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        out.add(
          TwoWayAnonymousMessage(
            messageId = obj.optString("messageId", "msg-$i"),
            fromWatchDesk = obj.optBoolean("fromWatchDesk", obj.optBoolean("fromDesk", false)),
            body = obj.optString("body", ""),
            coarseTimestampEpochMs = obj.optLong("coarseTimestampEpochMs", 0L),
          ),
        )
      }
      return out
    }
  }
}

/**
 * Ephemeral in-memory-only transport used when no live Cloud Function relay URL is configured.
 * Holds zero disk files, zero identity fields, and allows immediate end-to-end testing of
 * Anonymous Bystander submission, one-time receipt lookup, and Watch Desk two-way triage.
 */
class EphemeralPreviewZeroCollectionTransport : ZeroCollectionTransport {
  override val isLiveEdgeRelay: Boolean = false

  private val _queue = MutableStateFlow<List<BystanderQueueItem>>(emptyList())
  val queue: StateFlow<List<BystanderQueueItem>> = _queue.asStateFlow()

  override suspend fun dispatchAnonymousReport(
    payload: ZeroCollectionBystanderPayload,
    strippedHeaders: Map<String, String>,
  ) {
    val status = if (payload.isEmergencyImminent) {
      BystanderTriageStatus.IMMINENT_EMERGENCY_FLAGGED
    } else {
      BystanderTriageStatus.PENDING_WATCH_TRIAGE
    }
    val item = BystanderQueueItem(
      payload = payload,
      triageStatus = status,
      messages = emptyList(),
    )
    _queue.value = listOf(item) + _queue.value
  }

  override suspend fun fetchTwoWayReplies(
    receiptHashSha256: String,
    strippedHeaders: Map<String, String>,
  ): List<TwoWayAnonymousMessage> {
    return _queue.value
      .firstOrNull { it.payload.receiptHashSha256 == receiptHashSha256 }
      ?.messages
      .orEmpty()
  }

  override suspend fun sendTwoWayReply(
    receiptHashSha256: String,
    sanitizedMessage: String,
    coarseTimestampEpochMs: Long,
    strippedHeaders: Map<String, String>,
  ) {
    val msg = TwoWayAnonymousMessage(
      messageId = "anon-${UUID.randomUUID().toString().take(8)}",
      fromWatchDesk = false,
      body = sanitizedMessage,
      coarseTimestampEpochMs = coarseTimestampEpochMs,
    )
    _queue.value = _queue.value.map { item ->
      if (item.payload.receiptHashSha256 == receiptHashSha256) {
        item.copy(messages = item.messages + msg)
      } else {
        item
      }
    }
  }

  /**
   * Watch Desk analyst side: posts an anonymous two-way follow-up question to the bystander's
   * hashed thread without ever knowing the reporter's identity.
   */
  fun postWatchDeskQuestion(receiptHashSha256: String, questionBody: String) {
    val cleaned = questionBody.trim()
    if (cleaned.length < 2) return
    val coarseTime = ZeroCollectionSanitizer.quantizeTimestamp(System.currentTimeMillis(), 60)
    val msg = TwoWayAnonymousMessage(
      messageId = "watch-${UUID.randomUUID().toString().take(8)}",
      fromWatchDesk = true,
      body = cleaned,
      coarseTimestampEpochMs = coarseTime,
    )
    _queue.value = _queue.value.map { item ->
      if (item.payload.receiptHashSha256 == receiptHashSha256) {
        item.copy(messages = item.messages + msg)
      } else {
        item
      }
    }
  }

  fun markPromotedToWatch(receiptHashSha256: String) {
    _queue.value = _queue.value.map { item ->
      if (item.payload.receiptHashSha256 == receiptHashSha256) {
        item.copy(triageStatus = BystanderTriageStatus.PROMOTED_TO_WATCH_CASE)
      } else {
        item
      }
    }
  }
}

/**
 * Shared provider wiring the live HTTPS edge relay automatically when configured via
 * either the on-device Secret Manager runtime override or BuildConfig.VERISCOPE_ANONYMOUS_RELAY_URL,
 * falling back cleanly to the ephemeral in-memory preview transport otherwise.
 */
object AnonymousBystanderProvider {
  val previewTransport = EphemeralPreviewZeroCollectionTransport()

  @Volatile
  private var runtimeRelayBaseUrl: String? = null

  private fun resolveTransport(): ZeroCollectionTransport {
    val runtimeUrl = runtimeRelayBaseUrl?.trim().orEmpty()
    if (runtimeUrl.startsWith("https://")) {
      return HttpZeroCollectionTransport(relayBaseUrl = runtimeUrl)
    }
    val buildUrl = BuildConfig.VERISCOPE_ANONYMOUS_RELAY_URL.trim()
    if (buildUrl.startsWith("https://")) {
      return HttpZeroCollectionTransport(relayBaseUrl = buildUrl)
    }
    return previewTransport
  }

  val activeTransport: ZeroCollectionTransport
    get() = resolveTransport()

  val isUsingLiveHttpsRelay: Boolean
    get() = resolveTransport() is HttpZeroCollectionTransport

  fun updateRuntimeRelayUrl(httpsUrl: String?) {
    val cleaned = httpsUrl?.trim()
    runtimeRelayBaseUrl = if (!cleaned.isNullOrBlank() && cleaned.startsWith("https://")) {
      cleaned.trimEnd('/')
    } else {
      null
    }
  }

  private val dynamicTransport = object : ZeroCollectionTransport {
    override val isLiveEdgeRelay: Boolean
      get() = resolveTransport().isLiveEdgeRelay

    override suspend fun dispatchAnonymousReport(
      payload: ZeroCollectionBystanderPayload,
      strippedHeaders: Map<String, String>,
    ) {
      resolveTransport().dispatchAnonymousReport(payload, strippedHeaders)
    }

    override suspend fun fetchTwoWayReplies(
      receiptHashSha256: String,
      strippedHeaders: Map<String, String>,
    ): List<TwoWayAnonymousMessage> =
      resolveTransport().fetchTwoWayReplies(receiptHashSha256, strippedHeaders)

    override suspend fun sendTwoWayReply(
      receiptHashSha256: String,
      sanitizedMessage: String,
      coarseTimestampEpochMs: Long,
      strippedHeaders: Map<String, String>,
    ) {
      resolveTransport().sendTwoWayReply(
        receiptHashSha256 = receiptHashSha256,
        sanitizedMessage = sanitizedMessage,
        coarseTimestampEpochMs = coarseTimestampEpochMs,
        strippedHeaders = strippedHeaders,
      )
    }
  }

  val gateway: AnonymousBystanderGateway by lazy {
    AnonymousBystanderGateway(transport = dynamicTransport)
  }
}
