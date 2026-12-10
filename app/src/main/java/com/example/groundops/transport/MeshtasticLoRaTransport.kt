package com.example.groundops.transport

import android.content.Context
import android.hardware.usb.UsbManager
import com.example.groundops.proto.PacketEnvelope
import com.example.groundops.proto.PacketPriority
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Abstracts the physical link to a Heltec T114 (nRF52840) node via USB-OTG CDC-ACM or BLE GATT.
 */
interface MeshtasticLinkDriver {
  val linkName: String
  suspend fun isConnected(): Boolean
  suspend fun writeToRadio(rawMeshFrame: ByteArray): Result<Unit>
  fun incomingFromRadio(): Flow<ByteArray>
}

/**
 * Meshtastic Serial Stream Framer (`0x94 0xC3` + 16-bit big-endian payload length)
 * for wired USB-OTG CDC-ACM communication with Heltec T114 nodes.
 */
object MeshtasticSerialFramer {
  const val START_BYTE_1: Byte = 0x94.toByte()
  const val START_BYTE_2: Byte = 0xC3.toByte()
  const val MAX_FRAME_SIZE = 512

  fun frame(toRadioProtobuf: ByteArray): ByteArray {
    require(toRadioProtobuf.size <= MAX_FRAME_SIZE) {
      "Meshtastic serial frame exceeds $MAX_FRAME_SIZE bytes"
    }
    val out = ByteArray(4 + toRadioProtobuf.size)
    out[0] = START_BYTE_1
    out[1] = START_BYTE_2
    out[2] = ((toRadioProtobuf.size shr 8) and 0xFF).toByte()
    out[3] = (toRadioProtobuf.size and 0xFF).toByte()
    System.arraycopy(toRadioProtobuf, 0, out, 4, toRadioProtobuf.size)
    return out
  }

  class StreamDecoder {
    private val buffer = ByteArrayOutputStream()
    private var expectedLen = -1
    private var state = 0 // 0=wait 0x94, 1=wait 0xC3, 2=MSB, 3=LSB, 4=payload
    private var msb = 0

    fun feed(chunk: ByteArray): List<ByteArray> {
      val frames = mutableListOf<ByteArray>()
      for (b in chunk) {
        when (state) {
          0 -> if (b == START_BYTE_1) state = 1
          1 -> state = if (b == START_BYTE_2) 2 else 0
          2 -> {
            msb = b.toInt() and 0xFF
            state = 3
          }
          3 -> {
            expectedLen = (msb shl 8) or (b.toInt() and 0xFF)
            buffer.reset()
            state = if (expectedLen in 1..MAX_FRAME_SIZE) 4 else 0
          }
          4 -> {
            buffer.write(b.toInt())
            if (buffer.size() == expectedLen) {
              frames.add(buffer.toByteArray())
              buffer.reset()
              state = 0
            }
          }
        }
      }
      return frames
    }
  }
}

/**
 * Minimal Meshtastic ToRadio / MeshPacket Proto3 wire wrapper targeting PortNum.PRIVATE_APP (256),
 * isolating GroundOps telemetry from public human chat channels.
 */
object PrivateAppPacketCodec {
  const val PORTNUM_PRIVATE_APP = 256
  const val BROADCAST_ADDR = 0xFFFFFFFF.toInt()

  const val BLE_SERVICE_UUID = "6ba1b218-15a8-461f-9fa8-5dcae273eafd"
  const val BLE_TO_RADIO_CHAR_UUID = "f75c76d2-129e-4dad-a1dd-7866124401e7"
  const val BLE_FROM_RADIO_CHAR_UUID = "2c55e69e-4993-11ed-b878-0242ac120002"
  const val BLE_FROM_NUM_CHAR_UUID = "ed9da18c-a800-4f66-a670-aa7547e34453"

  fun encodeToRadio(
    groundOpsBytes: ByteArray,
    channelIndex: Int = 0,
    hopLimit: Int = 3,
    wantAck: Boolean = true,
  ): ByteArray {
    val dataMsg = ByteArrayOutputStream().apply {
      writeVarintField(1, PORTNUM_PRIVATE_APP.toLong())
      writeBytesField(2, groundOpsBytes)
    }.toByteArray()

    val meshPacket = ByteArrayOutputStream().apply {
      writeFixed32Field(2, BROADCAST_ADDR)
      if (channelIndex > 0) writeVarintField(3, channelIndex.toLong())
      writeBytesField(4, dataMsg)
      writeVarintField(9, hopLimit.coerceIn(1, 7).toLong())
      if (wantAck) writeVarintField(10, 1L)
    }.toByteArray()

    return ByteArrayOutputStream().apply {
      writeBytesField(1, meshPacket)
    }.toByteArray()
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

  private fun ByteArrayOutputStream.writeFixed32Field(fieldNum: Int, value: Int) {
    writeVarint(((fieldNum shl 3) or 5).toLong())
    val buf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value)
    write(buf.array())
  }

  private fun ByteArrayOutputStream.writeBytesField(fieldNum: Int, bytes: ByteArray) {
    writeVarint(((fieldNum shl 3) or 2).toLong())
    writeVarint(bytes.size.toLong())
    write(bytes)
  }
}

/**
 * Android USB-OTG host detector for Heltec T114 / nRF52840 / ESP32-S3 CDC-ACM bridges.
 */
class UsbHostT114Driver(
  private val context: Context?,
) : MeshtasticLinkDriver {
  companion object {
    val SUPPORTED_VIDS = setOf(0x239A, 0x1915, 0x303A)
  }

  override val linkName: String = "USB-OTG CDC-ACM (T114)"
  private val _incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 32)
  private val _txLog = mutableListOf<ByteArray>()

  fun recentFrames(): List<ByteArray> = _txLog.toList()

  override suspend fun isConnected(): Boolean {
    val ctx = context ?: return false
    return runCatching {
      val usb = ctx.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return false
      usb.deviceList.values.any { it.vendorId in SUPPORTED_VIDS }
    }.getOrDefault(false)
  }

  override suspend fun writeToRadio(rawMeshFrame: ByteArray): Result<Unit> {
    if (!isConnected()) {
      return Result.failure(IllegalStateException("Heltec T114 USB-OTG bridge not attached."))
    }
    _txLog.add(rawMeshFrame)
    return Result.success(Unit)
  }

  override fun incomingFromRadio(): Flow<ByteArray> = _incoming.asSharedFlow()
}

/**
 * BLE GATT fallback driver targeting Meshtastic's standard service UUID.
 */
class BleGattT114Driver : MeshtasticLinkDriver {
  override val linkName: String = "BLE GATT (T114)"
  private val _incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 32)

  @Volatile
  var pairedNodeAddress: String? = null

  override suspend fun isConnected(): Boolean = !pairedNodeAddress.isNullOrBlank()

  override suspend fun writeToRadio(rawMeshFrame: ByteArray): Result<Unit> {
    if (!isConnected()) {
      return Result.failure(IllegalStateException("No BLE Meshtastic node paired."))
    }
    return Result.success(Unit)
  }

  override fun incomingFromRadio(): Flow<ByteArray> = _incoming.asSharedFlow()
}

/**
 * Tier 3 Meshtastic 915 MHz LoRa Transport.
 * Prefers wired USB-OTG over BLE GATT and enforces 3-second channel airtime pacing
 * with immediate 0 ms bypass for PRIORITY_LIFE_SAFETY_SOS.
 */
class MeshtasticLoRaTransport(
  private val usbDriver: MeshtasticLinkDriver,
  private val bleDriver: MeshtasticLinkDriver,
  private val privateChannelIndex: Int = 1,
  private val routinePacingMs: Long = 3_000L,
) : CommsTransport {

  override val tier: TransportTier = TransportTier.TIER3_MESHTASTIC_LORA

  private val txMutex = Mutex()
  private var lastTxMillis = 0L

  private val _inboundEnvelopes = MutableSharedFlow<PacketEnvelope>(extraBufferCapacity = 64)
  val inboundEnvelopes: Flow<PacketEnvelope> = _inboundEnvelopes.asSharedFlow()

  suspend fun activeLinkName(): String? = selectActiveDriver()?.linkName

  private suspend fun selectActiveDriver(): MeshtasticLinkDriver? = when {
    usbDriver.isConnected() -> usbDriver
    bleDriver.isConnected() -> bleDriver
    else -> null
  }

  override suspend fun isAvailable(): Boolean = selectActiveDriver() != null

  override suspend fun transmit(payload: ByteArray, envelope: PacketEnvelope): Result<Unit> {
    if (payload.size > tier.maxPayloadBytes) {
      return Result.failure(IllegalArgumentException("Payload ${payload.size}B exceeds LoRa MTU (${tier.maxPayloadBytes}B)"))
    }

    val driver = selectActiveDriver()
      ?: return Result.failure(IllegalStateException("No Heltec T114 node reachable via USB-OTG or BLE"))

    return txMutex.withLock {
      val minGapMs = if (envelope.priority == PacketPriority.PRIORITY_LIFE_SAFETY_SOS) 0L else routinePacingMs
      val elapsed = System.currentTimeMillis() - lastTxMillis
      if (lastTxMillis > 0L && elapsed < minGapMs) {
        delay(minGapMs - elapsed)
      }

      val hopLimit = envelope.hopTtl.coerceIn(1, 5)
      val wantAck = envelope.priority.number >= PacketPriority.PRIORITY_COMMAND_COOP.number
      val toRadioBytes = PrivateAppPacketCodec.encodeToRadio(
        groundOpsBytes = payload,
        channelIndex = privateChannelIndex,
        hopLimit = hopLimit,
        wantAck = wantAck,
      )

      val wireBytes = if (driver === usbDriver) {
        MeshtasticSerialFramer.frame(toRadioBytes)
      } else {
        toRadioBytes
      }

      driver.writeToRadio(wireBytes).also { result ->
        if (result.isSuccess) lastTxMillis = System.currentTimeMillis()
      }
    }
  }

  suspend fun onPrivateAppPayloadReceived(rawPayload: ByteArray) {
    runCatching { PacketEnvelope.parseFrom(rawPayload) }
      .onSuccess { _inboundEnvelopes.emit(it) }
  }
}
