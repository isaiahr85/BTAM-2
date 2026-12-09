package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AirspaceAltitudeBand
import com.example.model.BaseMapLayerType
import com.example.model.GeospatialLayerType
import com.example.model.IslandRole
import com.example.model.MapSplitMode
import com.example.model.MapVisualThemeMode
import com.example.model.TemporalFilterWindow
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemePosture
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.mapPrefsDataStore by preferencesDataStore(name = "veriscope_map_prefs")

data class PersistedMapSettings(
  val centerLat: Double = OrchidlandDicmData.ORCHIDLAND_LAT,
  val centerLon: Double = OrchidlandDicmData.ORCHIDLAND_LON,
  val zoomLevel: Float = 12.5f,
  val rotationDeg: Float = 0f,
  val baseLayer: BaseMapLayerType = BaseMapLayerType.SATELLITE_IMAGERY,
  val visualMode: MapVisualThemeMode = MapVisualThemeMode.MALAMA_WARM_LINEN,
  val splitMode: MapSplitMode = MapSplitMode.SINGLE,
  val altitudeBand: AirspaceAltitudeBand = AirspaceAltitudeBand.ALL,
  val temporalWindow: TemporalFilterWindow = TemporalFilterWindow.CURRENT,
  val activeLayers: Set<GeospatialLayerType> = setOf(
    GeospatialLayerType.TOPO_TERRAIN,
    GeospatialLayerType.TERRAIN_3D_HEATMAP,
    GeospatialLayerType.AIRSPACE_ZONES,
    GeospatialLayerType.DOPPLER_RADAR,
    GeospatialLayerType.ADSB_TRAFFIC,
    GeospatialLayerType.FLIGHT_ROUTES,
    GeospatialLayerType.GEOFENCES,
    GeospatialLayerType.WEBCAM_MARKERS,
  ),
  val selectedDopplerSite: HawaiiDopplerUrlBuilder.RadarSite = HawaiiDopplerUrlBuilder.RadarSite.MRMS_HAWAII,
  val dopplerOpacity: Float = 0.62f,
  val adsbAutoRefreshEnabled: Boolean = true,
  val pipEnabled: Boolean = false,
  val visualAudioEnabled: Boolean = false,
  val textScalePreset: TextScalePreset = TextScalePreset.STANDARD,
  val themePosture: ThemePosture = ThemePosture.WARM_LIGHT,
  val activeRole: IslandRole = IslandRole.COMMUNITY_MEDIATOR,
)

class MapPreferencesStore(context: Context) {
  private val dataStore = context.applicationContext.mapPrefsDataStore

  private object Keys {
    val CENTER_LAT = doublePreferencesKey("center_lat")
    val CENTER_LON = doublePreferencesKey("center_lon")
    val ZOOM = floatPreferencesKey("zoom_level")
    val ROTATION = floatPreferencesKey("rotation_deg")
    val BASE_LAYER = stringPreferencesKey("base_layer")
    val VISUAL_MODE = stringPreferencesKey("visual_mode")
    val SPLIT_MODE = stringPreferencesKey("split_mode")
    val ALT_BAND = stringPreferencesKey("altitude_band")
    val TEMPORAL = stringPreferencesKey("temporal_window")
    val ACTIVE_LAYERS = stringSetPreferencesKey("active_layers")
    val DOPPLER_SITE = stringPreferencesKey("doppler_site")
    val DOPPLER_OPACITY = floatPreferencesKey("doppler_opacity")
    val ADSB_AUTO_REFRESH = booleanPreferencesKey("adsb_auto_refresh")
    val PIP_ENABLED = booleanPreferencesKey("pip_enabled")
    val VISUAL_AUDIO = booleanPreferencesKey("visual_audio")
    val TEXT_SCALE = stringPreferencesKey("text_scale_preset")
    val THEME_POSTURE = stringPreferencesKey("theme_posture")
    val ACTIVE_ROLE = stringPreferencesKey("active_island_role")
  }

  val settingsFlow: Flow<PersistedMapSettings> = dataStore.data
    .catch { err ->
      if (err is IOException) emit(emptyPreferences()) else throw err
    }
    .map { prefs ->
    val default = PersistedMapSettings()
    val layers = prefs[Keys.ACTIVE_LAYERS]?.mapNotNull { name ->
      runCatching { GeospatialLayerType.valueOf(name) }.getOrNull()
    }?.toSet() ?: default.activeLayers

    PersistedMapSettings(
      centerLat = prefs[Keys.CENTER_LAT] ?: default.centerLat,
      centerLon = prefs[Keys.CENTER_LON] ?: default.centerLon,
      zoomLevel = prefs[Keys.ZOOM] ?: default.zoomLevel,
      rotationDeg = prefs[Keys.ROTATION] ?: default.rotationDeg,
      baseLayer = prefs[Keys.BASE_LAYER]?.let {
        runCatching { BaseMapLayerType.valueOf(it) }.getOrNull()
      } ?: default.baseLayer,
      visualMode = prefs[Keys.VISUAL_MODE]?.let {
        runCatching { MapVisualThemeMode.valueOf(it) }.getOrNull()
      } ?: default.visualMode,
      splitMode = prefs[Keys.SPLIT_MODE]?.let {
        runCatching { MapSplitMode.valueOf(it) }.getOrNull()
      } ?: default.splitMode,
      altitudeBand = prefs[Keys.ALT_BAND]?.let {
        runCatching { AirspaceAltitudeBand.valueOf(it) }.getOrNull()
      } ?: default.altitudeBand,
      temporalWindow = prefs[Keys.TEMPORAL]?.let {
        runCatching { TemporalFilterWindow.valueOf(it) }.getOrNull()
      } ?: default.temporalWindow,
      activeLayers = layers,
      selectedDopplerSite = prefs[Keys.DOPPLER_SITE]?.let {
        runCatching { HawaiiDopplerUrlBuilder.RadarSite.valueOf(it) }.getOrNull()
      } ?: default.selectedDopplerSite,
      dopplerOpacity = (prefs[Keys.DOPPLER_OPACITY] ?: default.dopplerOpacity).coerceIn(0.2f, 0.95f),
      adsbAutoRefreshEnabled = prefs[Keys.ADSB_AUTO_REFRESH] ?: default.adsbAutoRefreshEnabled,
      pipEnabled = prefs[Keys.PIP_ENABLED] ?: false,
      visualAudioEnabled = prefs[Keys.VISUAL_AUDIO] ?: false,
      textScalePreset = prefs[Keys.TEXT_SCALE]?.let {
        runCatching { TextScalePreset.valueOf(it) }.getOrNull()
      } ?: default.textScalePreset,
      themePosture = prefs[Keys.THEME_POSTURE]?.let {
        runCatching { ThemePosture.valueOf(it) }.getOrNull()
      } ?: default.themePosture,
      activeRole = IslandRole.fromKey(prefs[Keys.ACTIVE_ROLE]),
    )
  }

  suspend fun saveViewport(lat: Double, lon: Double, zoom: Float, rotation: Float) {
    dataStore.edit { prefs ->
      prefs[Keys.CENTER_LAT] = lat
      prefs[Keys.CENTER_LON] = lon
      prefs[Keys.ZOOM] = zoom
      prefs[Keys.ROTATION] = rotation
    }
  }

  suspend fun saveDisplayPreferences(
    baseLayer: BaseMapLayerType,
    visualMode: MapVisualThemeMode,
    splitMode: MapSplitMode,
    altitudeBand: AirspaceAltitudeBand,
    temporalWindow: TemporalFilterWindow,
    activeLayers: Set<GeospatialLayerType>,
  ) {
    dataStore.edit { prefs ->
      prefs[Keys.BASE_LAYER] = baseLayer.name
      prefs[Keys.VISUAL_MODE] = visualMode.name
      prefs[Keys.SPLIT_MODE] = splitMode.name
      prefs[Keys.ALT_BAND] = altitudeBand.name
      prefs[Keys.TEMPORAL] = temporalWindow.name
      prefs[Keys.ACTIVE_LAYERS] = activeLayers.map { it.name }.toSet()
    }
  }

  suspend fun saveAccessibilityPreferences(
    pipEnabled: Boolean,
    visualAudioEnabled: Boolean,
    textScalePreset: TextScalePreset,
  ) {
    dataStore.edit { prefs ->
      prefs[Keys.PIP_ENABLED] = pipEnabled
      prefs[Keys.VISUAL_AUDIO] = visualAudioEnabled
      prefs[Keys.TEXT_SCALE] = textScalePreset.name
    }
  }

  suspend fun saveThemePosture(posture: ThemePosture) {
    dataStore.edit { prefs ->
      prefs[Keys.THEME_POSTURE] = posture.name
    }
  }

  suspend fun saveActiveRole(role: IslandRole) {
    dataStore.edit { prefs ->
      prefs[Keys.ACTIVE_ROLE] = role.name
    }
  }

  suspend fun saveRadarAndTrafficPreferences(
    dopplerSite: HawaiiDopplerUrlBuilder.RadarSite,
    dopplerOpacity: Float,
    adsbAutoRefreshEnabled: Boolean,
  ) {
    dataStore.edit { prefs ->
      prefs[Keys.DOPPLER_SITE] = dopplerSite.name
      prefs[Keys.DOPPLER_OPACITY] = dopplerOpacity.coerceIn(0.2f, 0.95f)
      prefs[Keys.ADSB_AUTO_REFRESH] = adsbAutoRefreshEnabled
    }
  }
}
