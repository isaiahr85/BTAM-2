package com.example.groundops.proto

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Big Island GroundOps partitioned operational hubs (Puna & Kaʻū corridors).
 */
enum class HubSite(
  val number: Int,
  val displayName: String,
  val shortTag: String,
  val latitude: Double,
  val longitude: Double,
) {
  UPPER_AINALOA_CENTRAL(1, "Upper Ainaloa Central Hub", "AINALOA", 19.5262, -155.0046),
  HPP_EAST(2, "Hawaiian Paradise Park East", "HPP", 19.5892, -154.9722),
  NANAWALE_LEHUA(3, "Nanawale (Lehua Rd)", "NANAWALE", 19.5067, -154.9163),
  ORCHIDLAND_40TH_FOB(4, "Orchidland 40th Ave FOB", "ORCHID", 19.5519, -155.0131),
  KAU_MOBILE_RELAY(5, "Kaʻū Mobile Relay", "KAU RELAY", 19.1984, -155.4795);

  companion object {
    fun fromNumber(num: Int): HubSite = entries.firstOrNull { it.number == num } ?: ORCHIDLAND_40TH_FOB
    fun fromName(name: String?): HubSite = entries.firstOrNull { it.name == name } ?: ORCHIDLAND_40TH_FOB
  }
}

enum class RoleMode(val number: Int, val label: String) {
  ROLE_ANONYMOUS_BYSTANDER(1, "Anonymous Bystander"),
  ROLE_FIELD_OPERATOR(2, "Field Operator"),
  ROLE_FOB_LEAD(3, "FOB Lead"),
  ROLE_SECTOR_COMMAND(4, "Sector Command");

  companion object {
    fun fromNumber(num: Int): RoleMode = entries.firstOrNull { it.number == num } ?: ROLE_ANONYMOUS_BYSTANDER
  }
}

enum class PacketPriority(val number: Int, val label: String) {
  PRIORITY_ROUTINE_TELEMETRY(1, "Routine"),
  PRIORITY_HAZARD_REPORT(2, "Hazard"),
  PRIORITY_COMMAND_COOP(3, "COOP Command"),
  PRIORITY_LIFE_SAFETY_SOS(4, "Life-Safety SOS");

  companion object {
    fun fromNumber(num: Int): PacketPriority = entries.firstOrNull { it.number == num } ?: PRIORITY_ROUTINE_TELEMETRY
  }
}

enum class HazardType(val number: Int, val label: String, val hudLabel: String) {
  HAZARD_HWY130_BLOCKED(1, "Highway 130 Blocked", "HWY 130 BLOCKED"),
  HAZARD_ALBIZIA_DOWN(2, "Albizia Down on Line/Rd", "ALBIZIA ON LINE/RD"),
  HAZARD_POWER_FIBER_CUT(3, "Power / Fiber Cut", "POWER / FIBER CUT"),
  HAZARD_LAVA_ACTIVITY(4, "Lava / Fissure Activity", "LAVA / FISSURE"),
  HAZARD_WILDFIRE(5, "Wildfire / Brush Fire", "WILDFIRE"),
  HAZARD_RF_BLACKOUT(6, "Cell / RF Dead Zone", "CELL / RF DEAD ZONE"),
  HAZARD_CRITICAL_INFRA_WATCH(7, "Critical Infra Suspicious Activity", "CRITICAL INFRA WATCH");

  companion object {
    fun fromNumber(num: Int): HazardType = entries.firstOrNull { it.number == num } ?: HAZARD_HWY130_BLOCKED
  }
}

sealed interface PacketPayload {
  data class HazardReport(
    val hazardType: HazardType,
    val latE5: Int,
    val lonE5: Int,
    val severity: Int,
    val rssiDbm: Int = -95,
    val shortNote: String = "",
    val optionalThumbnailBytes: ByteArray = ByteArray(0),
  ) : PacketPayload {
    val latitude: Double get() = latE5 / 100_000.0
    val longitude: Double get() = lonE5 / 100_000.0
  }

  data class HubStatusBeacon(
    val hubSite: HubSite,
    val waterGallons: Int,
    val batteryWh: Int,
    val aliceFoodKits: Int,
    val shelterOccupants: Int,
    val starlinkOnline: Boolean,
    val hwy130Passable: Boolean,
    val generatorFuelPct: Int,
  ) : PacketPayload

  data class AuthorityDelegation(
    val targetPostureCode: Int,
    val authorityCode: Int,
    val sequenceNum: Long,
    val designatedLeadCallsign: String,
    val activeFobSite: HubSite,
    val reason: String,
  ) : PacketPayload
}

/**
 * Compact Proto3 wire-compatible GroundOps packet (<200 bytes for Tier 3 LoRa).
 */
data class PacketEnvelope(
  val packetUuid: ByteArray = randomUuidBytes(),
  val createdEpochSec: Long = System.currentTimeMillis() / 1000L,
  val roleMode: RoleMode = RoleMode.ROLE_FIELD_OPERATOR,
  val priority: PacketPriority = PacketPriority.PRIORITY_HAZARD_REPORT,
  val hopTtl: Int = 3,
  val senderCallsign: String = "",
  val payload: PacketPayload,
  val ed25519Signature: ByteArray = ByteArray(0),
) {
  fun uuidHex(): String = packetUuid.joinToString("") { "%02x".format(it) }

  /**
   * Produces a degraded copy safe for strict low-MTU links (e.g. 200B LoRa) by removing
   * binary thumbnails and truncating text notes to 48 printable ASCII characters.
   */
  fun degradeForMtu(maxPayloadBytes: Int): PacketEnvelope {
    val currentEncoded = GroundOpsWireCodec.encode(this)
    if (currentEncoded.size <= maxPayloadBytes) return this

    val degradedPayload = when (val p = payload) {
      is PacketPayload.HazardReport -> p.copy(
        shortNote = p.shortNote
          .filter { it.code in 32..126 }
          .take(48),
        optionalThumbnailBytes = ByteArray(0),
      )
      is PacketPayload.AuthorityDelegation -> p.copy(
        reason = p.reason.filter { it.code in 32..126 }.take(40),
      )
      is PacketPayload.HubStatusBeacon -> p
    }
    val candidate = copy(
      payload = degradedPayload,
      senderCallsign = if (roleMode == RoleMode.ROLE_ANONYMOUS_BYSTANDER) "" else senderCallsign.take(16),
    )
    if (GroundOpsWireCodec.encode(candidate).size <= maxPayloadBytes) return candidate

    // Extreme fallback: shorten note further if signature + headers are present
    val ultraCompactPayload = when (val p = degradedPayload) {
      is PacketPayload.HazardReport -> p.copy(shortNote = p.shortNote.take(24))
      is PacketPayload.AuthorityDelegation -> p.copy(reason = p.reason.take(20))
      is PacketPayload.HubStatusBeacon -> p
    }
    return candidate.copy(payload = ultraCompactPayload)
  }

  companion object {
    fun randomUuidBytes(): ByteArray {
      val uuid = UUID.randomUUID()
      return ByteBuffer.allocate(16)
        .putLong(uuid.mostSignificantBits)
        .putLong(uuid.leastSignificantBits)
        .array()
    }

    fun toFixedPointE5(degrees: Double): Int = (degrees * 100_000.0).roundToInt()

    fun parseFrom(bytes: ByteArray): PacketEnvelope = GroundOpsWireCodec.decode(bytes)
  }
}

/**
 * Pure-Kotlin Proto3 wire-format encoder/decoder for `ground_ops.proto` messages.
 * Uses standard Proto3 field tags and ZigZag sint32 encoding for fixed-point lat_e5/lon_e5.
 */
object GroundOpsWireCodec {
  const val LORA_MAX_MTU_BYTES = 200

  fun encode(envelope: PacketEnvelope): ByteArray {
    val out = ByteArrayOutputStream(128)
    if (envelope.packetUuid.isNotEmpty()) out.writeBytesField(1, envelope.packetUuid)
    if (envelope.createdEpochSec != 0L) out.writeVarintField(2, envelope.createdEpochSec)
    out.writeVarintField(3, envelope.roleMode.number.toLong())
    out.writeVarintField(4, envelope.priority.number.toLong())
    out.writeVarintField(5, envelope.hopTtl.coerceIn(1, 7).toLong())
    if (envelope.senderCallsign.isNotEmpty() && envelope.roleMode != RoleMode.ROLE_ANONYMOUS_BYSTANDER) {
      out.writeBytesField(6, envelope.senderCallsign.toByteArray(Charsets.UTF_8))
    }
    when (val p = envelope.payload) {
      is PacketPayload.HazardReport -> out.writeBytesField(10, encodeHazard(p))
      is PacketPayload.HubStatusBeacon -> out.writeBytesField(11, encodeBeacon(p))
      is PacketPayload.AuthorityDelegation -> out.writeBytesField(12, encodeDelegation(p))
    }
    if (envelope.ed25519Signature.isNotEmpty() && envelope.roleMode != RoleMode.ROLE_ANONYMOUS_BYSTANDER) {
      out.writeBytesField(15, envelope.ed25519Signature)
    }
    return out.toByteArray()
  }

  fun decode(bytes: ByteArray): PacketEnvelope {
    val reader = ProtoReader(bytes)
    var uuid = ByteArray(0)
    var createdSec = 0L
    var role = RoleMode.ROLE_ANONYMOUS_BYSTANDER
    var priority = PacketPriority.PRIORITY_ROUTINE_TELEMETRY
    var hopTtl = 3
    var callsign = ""
    var payload: PacketPayload? = null
    var sig = ByteArray(0)

    while (reader.hasRemaining()) {
      val tag = reader.readVarint().toInt()
      val fieldNum = tag ushr 3
      val wireType = tag and 0x07
      when (fieldNum) {
        1 -> uuid = reader.readLengthDelimited()
        2 -> createdSec = reader.readVarint()
        3 -> role = RoleMode.fromNumber(reader.readVarint().toInt())
        4 -> priority = PacketPriority.fromNumber(reader.readVarint().toInt())
        5 -> hopTtl = reader.readVarint().toInt().coerceIn(1, 7)
        6 -> callsign = reader.readLengthDelimited().toString(Charsets.UTF_8)
        10 -> payload = decodeHazard(reader.readLengthDelimited())
        11 -> payload = decodeBeacon(reader.readLengthDelimited())
        12 -> payload = decodeDelegation(reader.readLengthDelimited())
        15 -> sig = reader.readLengthDelimited()
        else -> reader.skipField(wireType)
      }
    }

    return PacketEnvelope(
      packetUuid = if (uuid.isEmpty()) PacketEnvelope.randomUuidBytes() else uuid,
      createdEpochSec = createdSec,
      roleMode = role,
      priority = priority,
      hopTtl = hopTtl,
      senderCallsign = if (role == RoleMode.ROLE_ANONYMOUS_BYSTANDER) "" else callsign,
      payload = payload ?: PacketPayload.HazardReport(
        hazardType = HazardType.HAZARD_HWY130_BLOCKED,
        latE5 = 1_955_190,
        lonE5 = -15_501_310,
        severity = 1,
      ),
      ed25519Signature = if (role == RoleMode.ROLE_ANONYMOUS_BYSTANDER) ByteArray(0) else sig,
    )
  }

  private fun encodeHazard(h: PacketPayload.HazardReport): ByteArray {
    val out = ByteArrayOutputStream(64)
    out.writeVarintField(1, h.hazardType.number.toLong())
    out.writeVarintField(2, encodeZigZag32(h.latE5))
    out.writeVarintField(3, encodeZigZag32(h.lonE5))
    out.writeVarintField(4, h.severity.coerceIn(1, 5).toLong())
    out.writeVarintField(5, encodeZigZag32(h.rssiDbm))
    if (h.shortNote.isNotEmpty()) out.writeBytesField(6, h.shortNote.toByteArray(Charsets.UTF_8))
    if (h.optionalThumbnailBytes.isNotEmpty()) out.writeBytesField(7, h.optionalThumbnailBytes)
    return out.toByteArray()
  }

  private fun decodeHazard(bytes: ByteArray): PacketPayload.HazardReport {
    val reader = ProtoReader(bytes)
    var type = HazardType.HAZARD_HWY130_BLOCKED
    var latE5 = 0
    var lonE5 = 0
    var severity = 1
    var rssi = -95
    var note = ""
    var thumb = ByteArray(0)
    while (reader.hasRemaining()) {
      val tag = reader.readVarint().toInt()
      when (tag ushr 3) {
        1 -> type = HazardType.fromNumber(reader.readVarint().toInt())
        2 -> latE5 = decodeZigZag32(reader.readVarint())
        3 -> lonE5 = decodeZigZag32(reader.readVarint())
        4 -> severity = reader.readVarint().toInt().coerceIn(1, 5)
        5 -> rssi = decodeZigZag32(reader.readVarint())
        6 -> note = reader.readLengthDelimited().toString(Charsets.UTF_8)
        7 -> thumb = reader.readLengthDelimited()
        else -> reader.skipField(tag and 0x07)
      }
    }
    return PacketPayload.HazardReport(type, latE5, lonE5, severity, rssi, note, thumb)
  }

  private fun encodeBeacon(b: PacketPayload.HubStatusBeacon): ByteArray {
    val out = ByteArrayOutputStream(48)
    out.writeVarintField(1, b.hubSite.number.toLong())
    out.writeVarintField(2, b.waterGallons.coerceAtLeast(0).toLong())
    out.writeVarintField(3, b.batteryWh.coerceAtLeast(0).toLong())
    out.writeVarintField(4, b.aliceFoodKits.coerceAtLeast(0).toLong())
    out.writeVarintField(5, b.shelterOccupants.coerceAtLeast(0).toLong())
    if (b.starlinkOnline) out.writeVarintField(6, 1L)
    if (b.hwy130Passable) out.writeVarintField(7, 1L)
    out.writeVarintField(8, b.generatorFuelPct.coerceIn(0, 100).toLong())
    return out.toByteArray()
  }

  private fun decodeBeacon(bytes: ByteArray): PacketPayload.HubStatusBeacon {
    val reader = ProtoReader(bytes)
    var site = HubSite.UPPER_AINALOA_CENTRAL
    var water = 0
    var battery = 0
    var food = 0
    var shelter = 0
    var starlink = false
    var hwy = false
    var fuel = 0
    while (reader.hasRemaining()) {
      val tag = reader.readVarint().toInt()
      when (tag ushr 3) {
        1 -> site = HubSite.fromNumber(reader.readVarint().toInt())
        2 -> water = reader.readVarint().toInt()
        3 -> battery = reader.readVarint().toInt()
        4 -> food = reader.readVarint().toInt()
        5 -> shelter = reader.readVarint().toInt()
        6 -> starlink = reader.readVarint() != 0L
        7 -> hwy = reader.readVarint() != 0L
        8 -> fuel = reader.readVarint().toInt().coerceIn(0, 100)
        else -> reader.skipField(tag and 0x07)
      }
    }
    return PacketPayload.HubStatusBeacon(site, water, battery, food, shelter, starlink, hwy, fuel)
  }

  private fun encodeDelegation(d: PacketPayload.AuthorityDelegation): ByteArray {
    val out = ByteArrayOutputStream(64)
    out.writeVarintField(1, d.targetPostureCode.toLong())
    out.writeVarintField(2, d.authorityCode.toLong())
    out.writeVarintField(3, d.sequenceNum)
    if (d.designatedLeadCallsign.isNotEmpty()) out.writeBytesField(4, d.designatedLeadCallsign.toByteArray(Charsets.UTF_8))
    out.writeVarintField(5, d.activeFobSite.number.toLong())
    if (d.reason.isNotEmpty()) out.writeBytesField(6, d.reason.toByteArray(Charsets.UTF_8))
    return out.toByteArray()
  }

  private fun decodeDelegation(bytes: ByteArray): PacketPayload.AuthorityDelegation {
    val reader = ProtoReader(bytes)
    var postureCode = 0
    var authCode = 0
    var seq = 0L
    var callsign = ""
    var site = HubSite.UPPER_AINALOA_CENTRAL
    var reason = ""
    while (reader.hasRemaining()) {
      val tag = reader.readVarint().toInt()
      when (tag ushr 3) {
        1 -> postureCode = reader.readVarint().toInt()
        2 -> authCode = reader.readVarint().toInt()
        3 -> seq = reader.readVarint()
        4 -> callsign = reader.readLengthDelimited().toString(Charsets.UTF_8)
        5 -> site = HubSite.fromNumber(reader.readVarint().toInt())
        6 -> reason = reader.readLengthDelimited().toString(Charsets.UTF_8)
        else -> reader.skipField(tag and 0x07)
      }
    }
    return PacketPayload.AuthorityDelegation(postureCode, authCode, seq, callsign, site, reason)
  }

  private fun encodeZigZag32(n: Int): Long = ((n shl 1) xor (n shr 31)).toLong() and 0xFFFFFFFFL
  private fun decodeZigZag32(v: Long): Int {
    val u = v.toInt()
    return (u ushr 1) xor -(u and 1)
  }

  private fun ByteArrayOutputStream.writeVarint(value: Long) {
    var v = value
    while (v and 0x7FL.inv() != 0L) {
      write(((v and 0x7F) or 0x80).toInt())
      v = v ushr 7
    }
    write((v and 0x7F).toInt())
  }

  private fun ByteArrayOutputStream.writeVarintField(fieldNum: Int, value: Long) {
    writeVarint(((fieldNum shl 3) or 0).toLong())
    writeVarint(value)
  }

  private fun ByteArrayOutputStream.writeBytesField(fieldNum: Int, bytes: ByteArray) {
    writeVarint(((fieldNum shl 3) or 2).toLong())
    writeVarint(bytes.size.toLong())
    write(bytes)
  }

  private class ProtoReader(private val data: ByteArray) {
    private var pos = 0

    fun hasRemaining(): Boolean = pos < data.size

    fun readVarint(): Long {
      var shift = 0
      var result = 0L
      while (pos < data.size && shift < 64) {
        val b = data[pos++].toInt() and 0xFF
        result = result or ((b and 0x7F).toLong() shl shift)
        if ((b and 0x80) == 0) return result
        shift += 7
      }
      return result
    }

    fun readLengthDelimited(): ByteArray {
      val len = readVarint().toInt().coerceIn(0, (data.size - pos).coerceAtLeast(0))
      val slice = data.copyOfRange(pos, pos + len)
      pos += len
      return slice
    }

    fun skipField(wireType: Int) {
      when (wireType) {
        0 -> readVarint()
        1 -> pos = (pos + 8).coerceAtMost(data.size)
        2 -> {
          val len = readVarint().toInt().coerceAtLeast(0)
          pos = (pos + len).coerceAtMost(data.size)
        }
        5 -> pos = (pos + 4).coerceAtMost(data.size)
        else -> pos = data.size
      }
    }
  }
}
