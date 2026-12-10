package com.example.groundops.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.example.groundops.proto.HubSite
import kotlinx.coroutines.flow.Flow

@Entity(
  tableName = "outbox_packets",
  indices = [Index(value = ["transmitted", "priority", "createdEpochSec"])],
)
data class OutboxPacketEntity(
  @PrimaryKey val packetUuid: ByteArray,
  val serializedProto: ByteArray,
  val priority: Int,
  val createdEpochSec: Long,
  val transmitted: Boolean = false,
  val sentViaTier: String? = null,
  val retryCount: Int = 0,
) {
  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is OutboxPacketEntity) return false
    return packetUuid.contentEquals(other.packetUuid) &&
      serializedProto.contentEquals(other.serializedProto) &&
      priority == other.priority &&
      createdEpochSec == other.createdEpochSec &&
      transmitted == other.transmitted &&
      sentViaTier == other.sentViaTier &&
      retryCount == other.retryCount
  }

  override fun hashCode(): Int {
    var result = packetUuid.contentHashCode()
    result = 31 * result + serializedProto.contentHashCode()
    result = 31 * result + priority
    result = 31 * result + createdEpochSec.hashCode()
    result = 31 * result + transmitted.hashCode()
    return result
  }
}

/**
 * PN-Counter CRDT row: one row per (hubSite, resourceKey, actorId).
 * Total inventory for (hubSite, resourceKey) = SUM(positiveTotal) - SUM(negativeTotal).
 */
@Entity(
  tableName = "hub_resource_counters",
  primaryKeys = ["hubSite", "resourceKey", "actorId"],
)
data class HubResourceCounterEntity(
  val hubSite: String,
  val resourceKey: String,
  val actorId: String,
  val positiveTotal: Long,
  val negativeTotal: Long,
  val updatedEpochMs: Long,
)

/**
 * LWW-Register CRDT row for single-value telemetry and road/comms posture per hub.
 */
@Entity(
  tableName = "hub_status_registers",
  primaryKeys = ["hubSite", "statusKey"],
)
data class HubStatusRegisterEntity(
  val hubSite: String,
  val statusKey: String,
  val value: String,
  val timestampMs: Long,
  val actorId: String,
)

/**
 * Local hazard record synced to GeoJSON / edge hub (anonymous rows contain only 1km snapped coords).
 */
@Entity(tableName = "hazard_logs")
data class HazardLogEntity(
  @PrimaryKey val packetUuidHex: String,
  val createdEpochSec: Long,
  val roleMode: String,
  val hazardType: String,
  val latE5: Int,
  val lonE5: Int,
  val severity: Int,
  val rssiDbm: Int,
  val shortNote: String,
  val senderCallsign: String?,
)

data class HubResourceSummary(
  val hubSite: String,
  val resourceKey: String,
  val netQuantity: Long,
  val lastUpdatedMs: Long,
)

enum class ResourceKey(val key: String, val displayLabel: String, val unit: String, val stepSize: Long) {
  WATER_GALLONS("WATER_GAL", "Water Reserve", "gal", 50L),
  SOLAR_BATTERY_WH("BATTERY_WH", "LiFePO4 Solar Bank", "Wh", 500L),
  ALICE_FOOD_KITS("ALICE_FOOD_KITS", "ALICE 14-Day Kits", "kits", 5L),
  MEDICAL_TRAUMA_KITS("MED_KITS", "Medical Trauma Kits", "kits", 1L),
  SHELTER_HEADCOUNT("SHELTER_OCCUPANTS", "Shelter Occupants", "pax", 1L),
}

@Dao
interface OutboxDao {
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIfAbsent(packet: OutboxPacketEntity)

  suspend fun upsertPending(uuid: ByteArray, encryptedProto: ByteArray, priority: Int = 1) {
    insertIfAbsent(
      OutboxPacketEntity(
        packetUuid = uuid,
        serializedProto = encryptedProto,
        priority = priority,
        createdEpochSec = System.currentTimeMillis() / 1000L,
      ),
    )
  }

  @Query("SELECT * FROM outbox_packets WHERE transmitted = 0 ORDER BY priority DESC, createdEpochSec ASC")
  suspend fun getPendingOrderedByPriority(): List<OutboxPacketEntity>

  @Query("SELECT COUNT(*) FROM outbox_packets WHERE transmitted = 0")
  fun observePendingCount(): Flow<Int>

  @Query("UPDATE outbox_packets SET transmitted = 1, sentViaTier = :tier WHERE packetUuid = :uuid")
  suspend fun markTransmitted(uuid: ByteArray, tier: String)

  @Query("UPDATE outbox_packets SET retryCount = retryCount + 1 WHERE packetUuid = :uuid")
  suspend fun incrementRetry(uuid: ByteArray)
}

@Dao
interface CrdtLedgerDao {
  @Query("SELECT * FROM hub_resource_counters WHERE hubSite = :hubSite AND resourceKey = :resourceKey AND actorId = :actorId")
  suspend fun getCounterSlot(hubSite: String, resourceKey: String, actorId: String): HubResourceCounterEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCounterSlot(entity: HubResourceCounterEntity)

  @Query(
    """
    SELECT hubSite, resourceKey,
           SUM(positiveTotal) - SUM(negativeTotal) AS netQuantity,
           MAX(updatedEpochMs) AS lastUpdatedMs
    FROM hub_resource_counters
    GROUP BY hubSite, resourceKey
    ORDER BY hubSite, resourceKey
    """,
  )
  fun observeAllHubInventories(): Flow<List<HubResourceSummary>>

  @Query("SELECT COUNT(*) FROM hub_resource_counters")
  suspend fun countCounterRows(): Int

  @Query("SELECT * FROM hub_resource_counters WHERE updatedEpochMs > :sinceEpochMs")
  suspend fun getCounterDeltasSince(sinceEpochMs: Long): List<HubResourceCounterEntity>

  @Query("SELECT * FROM hub_status_registers WHERE hubSite = :hubSite AND statusKey = :statusKey")
  suspend fun getRegister(hubSite: String, statusKey: String): HubStatusRegisterEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRegister(entity: HubStatusRegisterEntity)

  @Query("SELECT * FROM hub_status_registers ORDER BY hubSite, statusKey")
  fun observeAllRegisters(): Flow<List<HubStatusRegisterEntity>>

  @Query("SELECT * FROM hub_status_registers WHERE timestampMs > :sinceEpochMs")
  suspend fun getRegisterDeltasSince(sinceEpochMs: Long): List<HubStatusRegisterEntity>
}

@Dao
interface HazardLogDao {
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIfAbsent(hazard: HazardLogEntity)

  @Query("SELECT * FROM hazard_logs ORDER BY createdEpochSec DESC LIMIT 200")
  fun observeHazards(): Flow<List<HazardLogEntity>>

  @Query("SELECT * FROM hazard_logs ORDER BY createdEpochSec DESC LIMIT 200")
  suspend fun getAllHazards(): List<HazardLogEntity>
}

@Database(
  entities = [
    OutboxPacketEntity::class,
    HubResourceCounterEntity::class,
    HubStatusRegisterEntity::class,
    HazardLogEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class GroundOpsDatabase : RoomDatabase() {
  abstract fun outboxDao(): OutboxDao
  abstract fun crdtLedgerDao(): CrdtLedgerDao
  abstract fun hazardLogDao(): HazardLogDao

  companion object {
    private const val DB_NAME = "alohaisaiah_groundops_wal.db"

    @Volatile
    private var instance: GroundOpsDatabase? = null

    fun getInstance(context: Context): GroundOpsDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          GroundOpsDatabase::class.java,
          DB_NAME,
        )
          .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
          .fallbackToDestructiveMigration(true)
          .build()
          .also { instance = it }
      }
    }

    fun createInMemoryForTest(context: Context): GroundOpsDatabase {
      return Room.inMemoryDatabaseBuilder(context, GroundOpsDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    }
  }
}

/**
 * Conflict-Free Replicated Data Type (CRDT) sync engine for partitioned Big Island FOB hubs.
 */
class HubInventoryCrdtEngine(
  private val db: GroundOpsDatabase,
  private val dao: CrdtLedgerDao,
  private val localActorId: String,
) {
  suspend fun seedBaselineIfEmpty(nowMs: Long = System.currentTimeMillis()) {
    if (dao.countCounterRows() > 0) return
    val seedActor = "BASELINE-SEED"
    val baseline = listOf(
      Triple(HubSite.UPPER_AINALOA_CENTRAL, ResourceKey.WATER_GALLONS, 30_000L),
      Triple(HubSite.UPPER_AINALOA_CENTRAL, ResourceKey.SOLAR_BATTERY_WH, 24_000L),
      Triple(HubSite.UPPER_AINALOA_CENTRAL, ResourceKey.ALICE_FOOD_KITS, 180L),
      Triple(HubSite.UPPER_AINALOA_CENTRAL, ResourceKey.MEDICAL_TRAUMA_KITS, 24L),
      Triple(HubSite.UPPER_AINALOA_CENTRAL, ResourceKey.SHELTER_HEADCOUNT, 12L),
      Triple(HubSite.ORCHIDLAND_40TH_FOB, ResourceKey.WATER_GALLONS, 12_500L),
      Triple(HubSite.ORCHIDLAND_40TH_FOB, ResourceKey.SOLAR_BATTERY_WH, 15_000L),
      Triple(HubSite.ORCHIDLAND_40TH_FOB, ResourceKey.ALICE_FOOD_KITS, 95L),
      Triple(HubSite.ORCHIDLAND_40TH_FOB, ResourceKey.MEDICAL_TRAUMA_KITS, 16L),
      Triple(HubSite.ORCHIDLAND_40TH_FOB, ResourceKey.SHELTER_HEADCOUNT, 8L),
      Triple(HubSite.HPP_EAST, ResourceKey.WATER_GALLONS, 10_000L),
      Triple(HubSite.HPP_EAST, ResourceKey.SOLAR_BATTERY_WH, 12_000L),
      Triple(HubSite.HPP_EAST, ResourceKey.ALICE_FOOD_KITS, 75L),
      Triple(HubSite.HPP_EAST, ResourceKey.MEDICAL_TRAUMA_KITS, 12L),
      Triple(HubSite.HPP_EAST, ResourceKey.SHELTER_HEADCOUNT, 4L),
      Triple(HubSite.NANAWALE_LEHUA, ResourceKey.WATER_GALLONS, 8_000L),
      Triple(HubSite.NANAWALE_LEHUA, ResourceKey.SOLAR_BATTERY_WH, 9_500L),
      Triple(HubSite.NANAWALE_LEHUA, ResourceKey.ALICE_FOOD_KITS, 60L),
      Triple(HubSite.NANAWALE_LEHUA, ResourceKey.MEDICAL_TRAUMA_KITS, 10L),
      Triple(HubSite.NANAWALE_LEHUA, ResourceKey.SHELTER_HEADCOUNT, 6L),
      Triple(HubSite.KAU_MOBILE_RELAY, ResourceKey.WATER_GALLONS, 1_500L),
      Triple(HubSite.KAU_MOBILE_RELAY, ResourceKey.SOLAR_BATTERY_WH, 6_000L),
      Triple(HubSite.KAU_MOBILE_RELAY, ResourceKey.ALICE_FOOD_KITS, 30L),
      Triple(HubSite.KAU_MOBILE_RELAY, ResourceKey.MEDICAL_TRAUMA_KITS, 8L),
      Triple(HubSite.KAU_MOBILE_RELAY, ResourceKey.SHELTER_HEADCOUNT, 2L),
    )
    db.withTransaction {
      baseline.forEach { (site, key, qty) ->
        dao.upsertCounterSlot(
          HubResourceCounterEntity(
            hubSite = site.name,
            resourceKey = key.key,
            actorId = seedActor,
            positiveTotal = qty,
            negativeTotal = 0L,
            updatedEpochMs = nowMs,
          ),
        )
      }
      HubSite.entries.forEach { site ->
        dao.upsertRegister(
          HubStatusRegisterEntity(
            hubSite = site.name,
            statusKey = "STARLINK_LINK",
            value = if (site == HubSite.UPPER_AINALOA_CENTRAL || site == HubSite.ORCHIDLAND_40TH_FOB) "ONLINE" else "STANDBY",
            timestampMs = nowMs,
            actorId = seedActor,
          ),
        )
        dao.upsertRegister(
          HubStatusRegisterEntity(
            hubSite = site.name,
            statusKey = "HWY130_STATUS",
            value = "OPEN_MONITORED",
            timestampMs = nowMs,
            actorId = seedActor,
          ),
        )
      }
    }
  }

  /**
   * Records a local restock (+delta) or distribution/usage (-delta) offline.
   * Mutates only this device's actor slot to guarantee zero write-conflicts.
   */
  suspend fun recordDelta(
    site: HubSite,
    resource: ResourceKey,
    delta: Long,
    nowMs: Long = System.currentTimeMillis(),
  ): HubResourceCounterEntity = db.withTransaction {
    val current = dao.getCounterSlot(site.name, resource.key, localActorId)
      ?: HubResourceCounterEntity(
        hubSite = site.name,
        resourceKey = resource.key,
        actorId = localActorId,
        positiveTotal = 0L,
        negativeTotal = 0L,
        updatedEpochMs = nowMs,
      )

    val updated = if (delta >= 0L) {
      current.copy(positiveTotal = current.positiveTotal + delta, updatedEpochMs = nowMs)
    } else {
      current.copy(negativeTotal = current.negativeTotal + (-delta), updatedEpochMs = nowMs)
    }

    dao.upsertCounterSlot(updated)
    updated
  }

  /**
   * Updates a scalar LWW-Register status flag for a hub.
   */
  suspend fun updateStatusRegister(
    site: HubSite,
    statusKey: String,
    value: String,
    nowMs: Long = System.currentTimeMillis(),
  ): HubStatusRegisterEntity {
    val entity = HubStatusRegisterEntity(
      hubSite = site.name,
      statusKey = statusKey,
      value = value,
      timestampMs = nowMs,
      actorId = localActorId,
    )
    mergeRemoteRegisters(listOf(entity))
    return entity
  }

  /**
   * Commutative, associative, idempotent element-wise max merge for PN-Counter slots.
   */
  suspend fun mergeRemoteCounters(remoteSlots: List<HubResourceCounterEntity>): Int =
    db.withTransaction {
      var changedCount = 0
      for (remote in remoteSlots) {
        val local = dao.getCounterSlot(remote.hubSite, remote.resourceKey, remote.actorId)
        if (local == null) {
          dao.upsertCounterSlot(remote)
          changedCount++
        } else {
          val mergedP = maxOf(local.positiveTotal, remote.positiveTotal)
          val mergedN = maxOf(local.negativeTotal, remote.negativeTotal)
          if (mergedP != local.positiveTotal || mergedN != local.negativeTotal) {
            dao.upsertCounterSlot(
              local.copy(
                positiveTotal = mergedP,
                negativeTotal = mergedN,
                updatedEpochMs = maxOf(local.updatedEpochMs, remote.updatedEpochMs),
              ),
            )
            changedCount++
          }
        }
      }
      changedCount
    }

  /**
   * LWW-Register merge with lexicographical actorId tie-breaking.
   */
  suspend fun mergeRemoteRegisters(remoteRegisters: List<HubStatusRegisterEntity>): Int =
    db.withTransaction {
      var changedCount = 0
      for (remote in remoteRegisters) {
        val local = dao.getRegister(remote.hubSite, remote.statusKey)
        val remoteWins = when {
          local == null -> true
          remote.timestampMs > local.timestampMs -> true
          remote.timestampMs == local.timestampMs -> remote.actorId > local.actorId
          else -> false
        }
        if (remoteWins) {
          dao.upsertRegister(remote)
          changedCount++
        }
      }
      changedCount
    }
}
