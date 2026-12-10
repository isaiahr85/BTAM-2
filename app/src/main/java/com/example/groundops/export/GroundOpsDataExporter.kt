package com.example.groundops.export

import android.content.Context
import com.example.groundops.data.HazardLogEntity
import com.example.groundops.data.HubResourceSummary
import java.io.File
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class GroundOpsExportResult(
  val format: String,
  val filePath: String,
  val recordCount: Int,
  val contentPreview: String,
)

/**
 * Generates RFC 7946 GeoJSON hazard layers and County Civil Defense CSV inventory exports
 * matching the 12V FastAPI Edge Server schema. Writes only to app-scoped export directory.
 */
object GroundOpsDataExporter {

  fun buildHazardsGeoJson(hazards: List<HazardLogEntity>): String {
    val features = JSONArray()
    hazards.forEach { h ->
      val isBystander = h.roleMode == "ROLE_ANONYMOUS_BYSTANDER"
      val lat = h.latE5 / 100_000.0
      val lon = h.lonE5 / 100_000.0
      val props = JSONObject()
        .put("packet_uuid", h.packetUuidHex)
        .put("created_epoch_sec", h.createdEpochSec)
        .put("role_mode", h.roleMode)
        .put("hazard_type", h.hazardType)
        .put("severity", h.severity)
        .put("rssi_dbm", h.rssiDbm)
        .put("short_note", h.shortNote)
        .put("sender_callsign", if (isBystander) JSONObject.NULL else (h.senderCallsign ?: JSONObject.NULL))

      val geometry = JSONObject()
        .put("type", "Point")
        .put("coordinates", JSONArray().put(lon).put(lat))

      features.put(
        JSONObject()
          .put("type", "Feature")
          .put("geometry", geometry)
          .put("properties", props),
      )
    }
    return JSONObject()
      .put("type", "FeatureCollection")
      .put("features", features)
      .toString(2)
  }

  fun buildInventoriesCsv(summaries: List<HubResourceSummary>): String {
    val sb = StringBuilder()
    sb.appendLine("hub_site,resource_key,net_quantity,last_updated_ms")
    summaries.forEach { row ->
      sb.append(csvEscape(row.hubSite)).append(',')
      sb.append(csvEscape(row.resourceKey)).append(',')
      sb.append(row.netQuantity).append(',')
      sb.appendLine(row.lastUpdatedMs)
    }
    return sb.toString()
  }

  fun writeGeoJsonToAppExports(context: Context, hazards: List<HazardLogEntity>): GroundOpsExportResult {
    val content = buildHazardsGeoJson(hazards)
    val dir = File(context.filesDir, "groundops_exports").apply { mkdirs() }
    val stamp = System.currentTimeMillis() / 1000L
    val file = File(dir, "puna_groundops_hazards_$stamp.geojson")
    file.writeText(content, Charsets.UTF_8)
    return GroundOpsExportResult(
      format = "GeoJSON (RFC 7946)",
      filePath = file.absolutePath,
      recordCount = hazards.size,
      contentPreview = content.take(420),
    )
  }

  fun writeInventoriesCsvToAppExports(context: Context, summaries: List<HubResourceSummary>): GroundOpsExportResult {
    val content = buildInventoriesCsv(summaries)
    val dir = File(context.filesDir, "groundops_exports").apply { mkdirs() }
    val stamp = System.currentTimeMillis() / 1000L
    val file = File(dir, "puna_hub_inventories_$stamp.csv")
    file.writeText(content, Charsets.UTF_8)
    return GroundOpsExportResult(
      format = "Civil Defense CSV",
      filePath = file.absolutePath,
      recordCount = summaries.size,
      contentPreview = content.take(420),
    )
  }

  private fun csvEscape(raw: String): String {
    val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n')
    val escaped = raw.replace("\"", "\"\"")
    return if (needsQuotes) "\"$escaped\"" else escaped.uppercase(Locale.US)
  }
}
