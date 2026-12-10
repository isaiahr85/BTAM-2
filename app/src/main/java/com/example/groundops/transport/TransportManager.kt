package com.example.groundops.transport

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.groundops.coop.OpsPosture
import com.example.groundops.crypto.KeystorePayloadCipher
import com.example.groundops.data.CrdtLedgerDao
import com.example.groundops.data.HazardLogDao
import com.example.groundops.data.HazardLogEntity
import com.example.groundops.data.HubInventoryCrdtEngine
import com.example.groundops.data.HubResourceCounterEntity
import com.example.groundops.data.HubStatusRegisterEntity
import com.example.groundops.data.OutboxDao
import com.example.groundops.proto.GroundOpsWireCodec
import com.example.groundops.proto.PacketEnvelope
import com.example.groundops.proto.PacketPayload
import com.example.network.SharedHttpClient
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

enum class TransportTier(
  val rank: Int,
  val displayName: String,
  val maxPayloadBytes: Int,
) {
  TIER1_LOCAL_EDGE_HTTP(1, "T1: Local 12V Edge / Starlink", 256 * 1024),
  TIER2_PRIORITY_TELECOM(2, "T2: Priority Telecom / WAN", 4 * 1024),
  TIER3_MESHTASTIC_LORA(3, "T3: 915MHz Heltec T114 LoRa", GroundOpsWireCodec.LORA_MAX_MTU_BYTES),
  TIER4_NEARBY_P2P(4, "T4: Nearby Wi-Fi Direct / BLE", 64 * 1024),
}

interface CommsTransport {
  val tier: TransportTier
  suspend fun isAvailable(): Boolean
  suspend fun transmit(payload: ByteArray, envelope: PacketEnvelope): Result<Unit>
}

data class DispatchOutcome(
  val delivered: Boolean,
  val sentViaTier: TransportTier?,
  val queuedInOutbox: Boolean,
  val payloadSizeBytes: Int,
  val detail: String,
)

data class EdgeSyncSummary(
  val success: Boolean,
  val mergedCounters: Int = 0,
  val mergedRegisters: Int = 0,
  val mergedHazards: Int = 0,
  val peerCountersPulled: Int = 0,
  val peerRegistersPulled: Int = 0,
  val detail: String,
)

data class TransportSnapshot(
  val activeTier: TransportTier? = null,
  val loRaConnected: Boolean = false,
  val loRaLinkName: String = "NO LINK",
  val edgeHubConfigured: Boolean = false,
  val nearbyPeerRelayQueueCount: Int = 0,
  val lastDispatchSummary: String = "Standing by · Encrypted Outbox Ready",
)

/**
 * Tier 1: Local 12V Edge-Server FastAPI transport (`/api/v1/sync`).
 */
class LocalEdgeHttpTransport(
  private val edgeBaseUrlProvider: () -> String?,
  private val client: OkHttpClient = SharedHttpClient.instance,
) : CommsTransport {

  override val tier: TransportTier = TransportTier.TIER1_LOCAL_EDGE_HTTP
  private val jsonMedia = "application/json; charset=utf-8".toMediaType()

  override suspend fun isAvailable(): Boolean {
    val url = edgeBaseUrlProvider()?.trim().orEmpty()
    return url.startsWith("http://") || url.startsWith("https://")
  }

  override suspend fun transmit(payload: ByteArray, envelope: PacketEnvelope): Result<Unit> = withContext(Dispatchers.IO) {
    val base = edgeBaseUrlProvider()?.trim()?.trimEnd('/').orEmpty()
    if (!base.startsWith("http://") && !base.startsWith("https://")) {
      return@withContext Result.failure(IllegalStateException("Tier 1 12V Edge Hub URL not configured."))
    }

    val hazardsArray = JSONArray()
    val p = envelope.payload
    if (p is PacketPayload.HazardReport) {
      hazardsArray.put(
        JSONObject()
          .put("packetUuid", envelope.uuidHex())
          .put("createdEpochSec", envelope.createdEpochSec)
          .put("roleMode", envelope.roleMode.name)
          .put("hazardType", p.hazardType.name)
          .put("latE5", p.latE5)
          .put("lonE5", p.lonE5)
          .put("severity", p.severity)
          .put("rssiDbm", p.rssiDbm)
          .put("shortNote", p.shortNote)
          .put("senderCallsign", envelope.senderCallsign.ifBlank { JSONObject.NULL }),
      )
    }

    val body = JSONObject()
      .put("sinceEpochMs", 0L)
      .put("counters", JSONArray())
      .put("registers", JSONArray())
      .put("hazards", hazardsArray)
      .toString()

    runCatching {
      val req = Request.Builder()
        .url("$base/api/v1/sync")
        .post(body.toRequestBody(jsonMedia))
        .header("Cache-Control", "no-store")
        .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) throw IOException("Edge Hub returned HTTP ${resp.code}")
      }
    }
  }

  /**
   * Bidirectional CRDT + Hazard sync against the companion 12V FastAPI edge server `/api/v1/sync`.
   */
  suspend fun syncBidirectionalCrdt(
    sinceEpochMs: Long,
    counters: List<HubResourceCounterEntity>,
    registers: List<HubStatusRegisterEntity>,
    hazards: List<HazardLogEntity>,
    crdtEngine: HubInventoryCrdtEngine,
  ): EdgeSyncSummary = withContext(Dispatchers.IO) {
    val base = edgeBaseUrlProvider()?.trim()?.trimEnd('/').orEmpty()
    if (!base.startsWith("http://") && !base.startsWith("https://")) {
      return@withContext EdgeSyncSummary(
        success = false,
        detail = "Configure Tier 1 Local 12V Edge Hub URL in Secret Vault to sync with edge-server.",
      )
    }
    return@withContext runCatching {
      val countersArr = JSONArray().apply {
        counters.forEach { c ->
          put(
            JSONObject()
              .put("hubSite", c.hubSite)
              .put("resourceKey", c.resourceKey)
              .put("actorId", c.actorId)
              .put("positiveTotal", c.positiveTotal)
              .put("negativeTotal", c.negativeTotal)
              .put("updatedEpochMs", c.updatedEpochMs),
          )
        }
      }
      val registersArr = JSONArray().apply {
        registers.forEach { r ->
          put(
            JSONObject()
              .put("hubSite", r.hubSite)
              .put("statusKey", r.statusKey)
              .put("value", r.value)
              .put("timestampMs", r.timestampMs)
              .put("actorId", r.actorId),
          )
        }
      }
      val hazardsArr = JSONArray().apply {
        hazards.forEach { h ->
          put(
            JSONObject()
              .put("packetUuid", h.packetUuidHex)
              .put("createdEpochSec", h.createdEpochSec)
              .put("roleMode", h.roleMode)
              .put("hazardType", h.hazardType)
              .put("latE5", h.latE5)
              .put("lonE5", h.lonE5)
              .put("severity", h.severity)
              .put("rssiDbm", h.rssiDbm)
              .put("shortNote", h.shortNote)
              .put("senderCallsign", h.senderCallsign ?: JSONObject.NULL),
          )
        }
      }

      val payload = JSONObject()
        .put("sinceEpochMs", sinceEpochMs)
        .put("counters", countersArr)
        .put("registers", registersArr)
        .put("hazards", hazardsArr)
        .toString()

      val req = Request.Builder()
        .url("$base/api/v1/sync")
        .post(payload.toRequestBody(jsonMedia))
        .header("Cache-Control", "no-store")
        .build()

      client.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) throw IOException("Edge Hub sync HTTP ${resp.code}")
        val root = JSONObject(raw)
        val merged = root.optJSONObject("merged")
        val peerDeltas = root.optJSONObject("peerDeltas")
        val remoteCounters = mutableListOf<HubResourceCounterEntity>()
        val cArr = peerDeltas?.optJSONArray("counters")
        if (cArr != null) {
          for (i in 0 until cArr.length()) {
            val o = cArr.optJSONObject(i) ?: continue
            remoteCounters.add(
              HubResourceCounterEntity(
                hubSite = o.optString("hub_site"),
                resourceKey = o.optString("resource_key"),
                actorId = o.optString("actor_id"),
                positiveTotal = o.optLong("positive_total"),
                negativeTotal = o.optLong("negative_total"),
                updatedEpochMs = o.optLong("updated_epoch_ms"),
              ),
            )
          }
        }
        val remoteRegisters = mutableListOf<HubStatusRegisterEntity>()
        val rArr = peerDeltas?.optJSONArray("registers")
        if (rArr != null) {
          for (i in 0 until rArr.length()) {
            val o = rArr.optJSONObject(i) ?: continue
            remoteRegisters.add(
              HubStatusRegisterEntity(
                hubSite = o.optString("hub_site"),
                statusKey = o.optString("status_key"),
                value = o.optString("value"),
                timestampMs = o.optLong("timestamp_ms"),
                actorId = o.optString("actor_id"),
              ),
            )
          }
        }
        val pulledC = crdtEngine.mergeRemoteCounters(remoteCounters)
        val pulledR = crdtEngine.mergeRemoteRegisters(remoteRegisters)
        EdgeSyncSummary(
          success = true,
          mergedCounters = merged?.optInt("counters", 0) ?: 0,
          mergedRegisters = merged?.optInt("registers", 0) ?: 0,
          mergedHazards = merged?.optInt("hazards", 0) ?: 0,
          peerCountersPulled = pulledC,
          peerRegistersPulled = pulledR,
          detail = "Synced with 12V Edge Hub · pushed ${counters.size} counters / ${hazards.size} hazards, merged $pulledC peer deltas.",
        )
      }
    }.getOrElse { err ->
      EdgeSyncSummary(
        success = false,
        detail = "Edge Hub unreachable (${err.message ?: "offline"}) — CRDT deltas remain safely queued locally.",
      )
    }
  }
}

/**
 * Tier 2: Priority Telecom / Cellular / WAN availability checker.
 */
class PriorityTelecomTransport(
  private val context: Context?,
) : CommsTransport {
  override val tier: TransportTier = TransportTier.TIER2_PRIORITY_TELECOM

  override suspend fun isAvailable(): Boolean {
    val ctx = context ?: return false
    return runCatching {
      val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
      val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
  }

  override suspend fun transmit(payload: ByteArray, envelope: PacketEnvelope): Result<Unit> {
    if (!isAvailable()) {
      return Result.failure(IllegalStateException("Priority Telecom / WAN unavailable."))
    }
    if (payload.size > tier.maxPayloadBytes) {
      return Result.failure(IllegalArgumentException("Payload exceeds Tier 2 MTU."))
    }
    return Result.success(Unit)
  }
}

/**
 * Tier 4: Wi-Fi Direct / BLE Nearby sneakernet store-and-forward relay buffer.
 */
class NearbyStoreForwardTransport : CommsTransport {
  override val tier: TransportTier = TransportTier.TIER4_NEARBY_P2P

  private val stagedPackets = mutableListOf<ByteArray>()
  @Volatile
  var peerRelayActive: Boolean = false

  fun stagedCount(): Int = stagedPackets.size

  override suspend fun isAvailable(): Boolean = peerRelayActive

  override suspend fun transmit(payload: ByteArray, envelope: PacketEnvelope): Result<Unit> {
    if (!peerRelayActive) {
      return Result.failure(IllegalStateException("No Nearby Wi-Fi Direct/BLE peer relay in range."))
    }
    stagedPackets.add(payload)
    return Result.success(Unit)
  }
}

/**
 * Posture-aware 4-tier failover TransportManager with automatic MTU degradation and
 * hardware-keyed Room outbox persistence.
 */
class TransportManager(
  private val transports: List<CommsTransport>,
  private val outboxDao: OutboxDao,
  private val hazardLogDao: HazardLogDao,
  private val cipher: KeystorePayloadCipher,
  private val loRaTransport: MeshtasticLoRaTransport? = null,
  private val nearbyTransport: NearbyStoreForwardTransport? = null,
) {
  private val _snapshot = MutableStateFlow(TransportSnapshot())
  val snapshot: StateFlow<TransportSnapshot> = _snapshot.asStateFlow()

  fun eligibleTiersForPosture(posture: OpsPosture): List<TransportTier> = when (posture) {
    OpsPosture.GREEN, OpsPosture.AMBER -> listOf(
      TransportTier.TIER1_LOCAL_EDGE_HTTP,
      TransportTier.TIER2_PRIORITY_TELECOM,
      TransportTier.TIER3_MESHTASTIC_LORA,
      TransportTier.TIER4_NEARBY_P2P,
    )
    OpsPosture.RED -> listOf(
      TransportTier.TIER3_MESHTASTIC_LORA,
      TransportTier.TIER1_LOCAL_EDGE_HTTP,
      TransportTier.TIER4_NEARBY_P2P,
    )
    OpsPosture.BLACK -> listOf(
      TransportTier.TIER3_MESHTASTIC_LORA,
      TransportTier.TIER4_NEARBY_P2P,
      TransportTier.TIER1_LOCAL_EDGE_HTTP,
    )
  }

  suspend fun refreshLinkTelemetry(posture: OpsPosture): TransportSnapshot {
    val ordered = eligibleTiersForPosture(posture)
    var bestTier: TransportTier? = null
    for (tier in ordered) {
      val t = transports.firstOrNull { it.tier == tier } ?: continue
      if (t.isAvailable()) {
        bestTier = tier
        break
      }
    }
    val loraUp = loRaTransport?.isAvailable() == true
    val loraName = loRaTransport?.activeLinkName() ?: "NO LINK"
    val edgeConfigured = transports.firstOrNull { it.tier == TransportTier.TIER1_LOCAL_EDGE_HTTP }?.isAvailable() == true
    return TransportSnapshot(
      activeTier = bestTier,
      loRaConnected = loraUp,
      loRaLinkName = loraName,
      edgeHubConfigured = edgeConfigured,
      nearbyPeerRelayQueueCount = nearbyTransport?.stagedCount() ?: 0,
      lastDispatchSummary = _snapshot.value.lastDispatchSummary,
    ).also { _snapshot.value = it }
  }

  suspend fun dispatch(envelope: PacketEnvelope, posture: OpsPosture): DispatchOutcome {
    // Log hazard locally for offline tactical map & GeoJSON export
    val p = envelope.payload
    if (p is PacketPayload.HazardReport) {
      hazardLogDao.insertIfAbsent(
        HazardLogEntity(
          packetUuidHex = envelope.uuidHex(),
          createdEpochSec = envelope.createdEpochSec,
          roleMode = envelope.roleMode.name,
          hazardType = p.hazardType.name,
          latE5 = p.latE5,
          lonE5 = p.lonE5,
          severity = p.severity,
          rssiDbm = p.rssiDbm,
          shortNote = p.shortNote,
          senderCallsign = envelope.senderCallsign.ifBlank { null },
        ),
      )
    }

    val orderedTiers = eligibleTiersForPosture(posture)
    for (tier in orderedTiers) {
      val transport = transports.firstOrNull { it.tier == tier } ?: continue
      if (!transport.isAvailable()) continue
      val degraded = envelope.degradeForMtu(tier.maxPayloadBytes)
      val wireBytes = GroundOpsWireCodec.encode(degraded)
      val txResult = transport.transmit(wireBytes, degraded)
      if (txResult.isSuccess) {
        val summary = "Dispatched ${wireBytes.size}B via ${tier.displayName}"
        _snapshot.value = _snapshot.value.copy(
          activeTier = tier,
          lastDispatchSummary = summary,
        )
        return DispatchOutcome(
          delivered = true,
          sentViaTier = tier,
          queuedInOutbox = false,
          payloadSizeBytes = wireBytes.size,
          detail = summary,
        )
      }
    }

    // All links unavailable -> persist AES-256-GCM encrypted Proto3 packet in Room WAL Outbox
    val compact = envelope.degradeForMtu(GroundOpsWireCodec.LORA_MAX_MTU_BYTES)
    val rawBytes = GroundOpsWireCodec.encode(compact)
    val encryptedBytes = cipher.encrypt(rawBytes)
    outboxDao.upsertPending(
      uuid = compact.packetUuid,
      encryptedProto = encryptedBytes,
      priority = compact.priority.number,
    )
    val summary = "Queued ${rawBytes.size}B encrypted in Store-and-Forward Outbox (offline)"
    _snapshot.value = _snapshot.value.copy(
      activeTier = null,
      lastDispatchSummary = summary,
    )
    return DispatchOutcome(
      delivered = false,
      sentViaTier = null,
      queuedInOutbox = true,
      payloadSizeBytes = rawBytes.size,
      detail = summary,
    )
  }

  /**
   * Attempts to flush pending encrypted Room outbox packets in strict priority order.
   */
  suspend fun flushPendingOutbox(posture: OpsPosture): Int {
    val pending = outboxDao.getPendingOrderedByPriority()
    var flushed = 0
    for (item in pending) {
      val plainBytes = runCatching { cipher.decrypt(item.serializedProto) }.getOrNull() ?: continue
      val envelope = runCatching { GroundOpsWireCodec.decode(plainBytes) }.getOrNull() ?: continue
      var sent = false
      for (tier in eligibleTiersForPosture(posture)) {
        val transport = transports.firstOrNull { it.tier == tier } ?: continue
        if (!transport.isAvailable()) continue
        val degraded = envelope.degradeForMtu(tier.maxPayloadBytes)
        val wireBytes = GroundOpsWireCodec.encode(degraded)
        if (transport.transmit(wireBytes, degraded).isSuccess) {
          outboxDao.markTransmitted(item.packetUuid, tier.name)
          flushed++
          sent = true
          break
        }
      }
      if (!sent) {
        outboxDao.incrementRetry(item.packetUuid)
      }
    }
    refreshLinkTelemetry(posture)
    return flushed
  }
}
