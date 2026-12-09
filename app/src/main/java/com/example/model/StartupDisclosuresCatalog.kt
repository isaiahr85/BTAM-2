package com.example.model

enum class IntegrationCategory(
  val label: String,
  val filterTag: String,
) {
  GEOSPATIAL_WEATHER("APIs & Feeds", "disclosure_filter_geospatial_weather"),
  WEBHOOKS_RELAYS("Webhooks & Relays", "disclosure_filter_webhooks_relays"),
  PUBLIC_CAMERAS("Public Cams", "disclosure_filter_public_cameras"),
  CLOUD_AI_AUTH("Cloud & AI", "disclosure_filter_cloud_ai_auth"),
}

data class ApiWebhookDisclosure(
  val id: String,
  val name: String,
  val category: IntegrationCategory,
  val protocolType: String,
  val endpointOrTarget: String,
  val purpose: String,
  val subIds: List<String> = emptyList(),
)

object StartupDisclosuresCatalog {

  const val DISCLOSURE_VERSION = "VERISCOPE-NOTICE-1.0"

  const val NON_AFFILIATION_TITLE = "Independent Tool · Non-Affiliation"
  const val NON_AFFILIATION_BODY =
    "VeriScope is an independent community safety and geospatial situational-awareness application. " +
      "It is NOT affiliated with, operated by, sponsored by, or connected to NASA, NOAA, the National Weather Service (NWS), " +
      "the FAA, the USGS Hawaiian Volcano Observatory, the University of Hawaiʻi (MKWC), the Pacific Tsunami Museum, " +
      "OpenSky Network, OpenStreetMap, OpenSeaMap, Element84, ESA Copernicus, Meta/Facebook, Telegram, Google/Firebase, " +
      "Hawaiʻi County Civil Defense, or any federal, state, local, military, aviation, or emergency agency."

  const val NON_ENDORSEMENT_TITLE = "No Official Endorsement"
  const val NON_ENDORSEMENT_BODY =
    "Displaying public data feeds, satellite layers, radar imagery, camera links, airspace advisories, or webhook schemas " +
      "does NOT imply endorsement, certification, verification, or partnership by any upstream data provider, government office, " +
      "platform operator, or trademark owner. All agency names, radar codes, and service names belong to their respective owners."

  const val USE_AT_OWN_RISK_TITLE = "Use at Your Own Risk · Not for Life-Safety"
  const val USE_AT_OWN_RISK_BODY =
    "This software and all third-party feeds are provided strictly \"AS IS\" without warranty of accuracy, latency, completeness, " +
      "or uptime. Do NOT rely on VeriScope for primary aviation navigation, maritime navigation, severe-weather warnings, " +
      "evacuation orders, legal determinations, or emergency dispatch. You assume full responsibility for verifying information " +
      "with official sources. In any immediate life-safety emergency, dial 911 immediately."

  val allIntegrations: List<ApiWebhookDisclosure> = listOf(
    // A. Geospatial, Weather, Aviation & Satellite APIs
    ApiWebhookDisclosure(
      id = "NASA-GIBS-WMS",
      name = "NASA GIBS WMS Satellite Imagery",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "WMS Imagery API",
      endpointOrTarget = "https://gibs.earthdata.nasa.gov/wms/epsg4326/best/wms.cgi",
      purpose = "Fetches true-color Earth observation satellite imagery underlays for Hawaiʻi Island map views and Sat Feed snapshots.",
      subIds = listOf(
        "Layer: VIIRS_SNPP_CorrectedReflectance_TrueColor",
        "Presets: orchidland, kilauea, mauna_loa, hilo_bay, pta_saddle, big_island",
      ),
    ),
    ApiWebhookDisclosure(
      id = "NASA-EONET-V3",
      name = "NASA EONET Open Natural Hazards API v3",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "REST GeoJSON API",
      endpointOrTarget = "https://eonet.gsfc.nasa.gov/api/v3/events/geojson",
      purpose = "Retrieves live open natural hazard events (volcanoes, wildfires, severe storms) in GeoJSON format for situational awareness and case promotion.",
    ),
    ApiWebhookDisclosure(
      id = "NOAA-NCEP-WMS",
      name = "NOAA / NWS GeoServer Hawaiʻi Doppler Radar WMS",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "WMS Radar API",
      endpointOrTarget = "https://opengeo.ncep.noaa.gov/geoserver/{layerId}/ows",
      purpose = "Renders viewport-aligned live Hawaiʻi Doppler weather radar reflectivity and base-velocity overlays on the tactical map.",
      subIds = listOf(
        "Site MRMS: hawaii_bref_qcd",
        "Site PHWA: phwa_sr_bvel",
        "Site PHKM: phkm_sr_bref",
      ),
    ),
    ApiWebhookDisclosure(
      id = "OPENSKY-ADSB-STATES",
      name = "OpenSky Network Live ADS-B Air Traffic API",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "REST JSON API",
      endpointOrTarget = "https://opensky-network.org/api/states/all",
      purpose = "Auto-refreshes live aircraft positions, ICAO24 transponders, callsigns, altitudes, ground speeds, and headings across Hawaiʻi airspace.",
      subIds = listOf("BBox: lamin=18.8, lomin=-160.5, lamax=22.4, lomax=-154.6"),
    ),
    ApiWebhookDisclosure(
      id = "FAA-TFR-EXPORT",
      name = "FAA Temporary Flight Restrictions (TFR) Feed",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "REST JSON API",
      endpointOrTarget = "https://tfr.faa.gov/tfrapi/exportTfrList",
      purpose = "Checks active FAA Temporary Flight Restriction advisories filtered to Hawaiʻi facilities for airspace awareness.",
      subIds = listOf("Filters: HI, HCF, ITO"),
    ),
    ApiWebhookDisclosure(
      id = "STAC-SENTINEL-2-L2A",
      name = "Element84 Earth Search STAC (Sentinel-2 L2A)",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "REST STAC API",
      endpointOrTarget = "https://earth-search.aws.element84.com/v1/collections/sentinel-2-l2a/items",
      purpose = "Queries Sentinel-2 multispectral satellite observation metadata and cloud-cover metrics over Puna and Hawaiʻi Island.",
      subIds = listOf("Collection: sentinel-2-l2a"),
    ),
    ApiWebhookDisclosure(
      id = "OSM-RASTER-TILES",
      name = "OpenStreetMap Raster Tile Server",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "XYZ Tile API",
      endpointOrTarget = "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
      purpose = "Provides street, road, and landmark base map tiles for the geospatial map viewer.",
    ),
    ApiWebhookDisclosure(
      id = "OPENSEAMAP-SEAMARKS",
      name = "OpenSeaMap Marine Seamark Tile Overlay",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "XYZ Tile API",
      endpointOrTarget = "https://tiles.openseamap.org/seamark/{z}/{x}/{y}.png",
      purpose = "Overlays nautical buoys, harbor beacons, and coastal navigation seamarks when Marine Nav Chart mode is selected.",
    ),

    // B. Webhooks & Zero-Collection Privacy Relays
    ApiWebhookDisclosure(
      id = "bystanderSubmitReport",
      name = "Anonymous Bystander Intake Edge Relay",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Edge Privacy Relay Webhook (POST)",
      endpointOrTarget = "{BYSTANDER_RELAY_BASE_URL}/bystanderSubmitReport",
      purpose = "Receives voluntary anonymous bystander safety reports via an isolated header/cookie/IP-stripping Cloud Functions v2 relay (or local ephemeral preview mode when unconfigured) with on-device JPEG EXIF stripping.",
      subIds = listOf("Region: us-west1", "Policy: VERISCOPE-ZERO-COLLECT-1.0"),
    ),
    ApiWebhookDisclosure(
      id = "bystanderFetchReplies",
      name = "Anonymous Bystander Reply Lookup Relay",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Edge Privacy Relay Webhook (POST)",
      endpointOrTarget = "{BYSTANDER_RELAY_BASE_URL}/bystanderFetchReplies",
      purpose = "Polls BTAM follow-up questions for an anonymous report by sending only a locally computed SHA-256 receipt hash in the POST body so hashes never appear in URL logs.",
      subIds = listOf("Region: us-west1", "Collection: anonymous_bystander_reports/messages"),
    ),
    ApiWebhookDisclosure(
      id = "bystanderPostReply",
      name = "Anonymous Bystander Follow-Up Reply Relay",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Edge Privacy Relay Webhook (POST)",
      endpointOrTarget = "{BYSTANDER_RELAY_BASE_URL}/bystanderPostReply",
      purpose = "Submits optional anonymous reporter follow-up messages tied solely to the hashed receipt passphrase without storing identity, cookies, or IP metadata.",
      subIds = listOf("Region: us-west1", "Transport: HttpZeroCollectionTransport"),
    ),
    ApiWebhookDisclosure(
      id = "WEBHOOK-FB-GRAPH-INGEST",
      name = "Facebook Page / Feed Webhook Parser (Inbound)",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Inbound Webhook Schema Parser",
      endpointOrTarget = "Local JSON ingestion (entry[].messaging / entry[].changes)",
      purpose = "Parses operator-supplied Facebook webhook JSON payloads on-device for narrative coordination triage and BTAM correlation.",
      subIds = listOf("Parser: FacebookConnectorParser"),
    ),
    ApiWebhookDisclosure(
      id = "WEBHOOK-TG-BOT-INGEST",
      name = "Telegram Bot API Update Webhook Parser (Inbound)",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Inbound Webhook Schema Parser",
      endpointOrTarget = "Local JSON ingestion (result[].message / channel_post)",
      purpose = "Parses operator-supplied Telegram Bot update webhook JSON payloads on-device for narrative triage and BTAM correlation.",
      subIds = listOf("Parser: TelegramConnectorParser"),
    ),
    ApiWebhookDisclosure(
      id = "WEBHOOK-ADVISORY-DISPATCH",
      name = "Operator Outbound Advisory Webhook Dispatcher",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Outbound Webhook (POST)",
      endpointOrTarget = "Operator-configured HTTPS webhook URL (defaults to dryRun = true)",
      purpose = "Sends verified advisory summaries to an operator-specified external HTTPS webhook only when explicitly triggered with Dry-Run disabled.",
      subIds = listOf("Dispatcher: SocialDispatchRepository", "Optional Bearer Auth"),
    ),

    // C. Public Camera Feeds
    ApiWebhookDisclosure(
      id = "USGS-HVO-WEBCAMS",
      name = "USGS Hawaiian Volcano Observatory (HVO) Webcams",
      category = IntegrationCategory.PUBLIC_CAMERAS,
      protocolType = "Public Still Image Feed",
      endpointOrTarget = "https://volcanoes.usgs.gov/observatories/hvo/cams/{PGcam|F1cam|MLcam}/images/M.jpg",
      purpose = "Displays official public volcanic monitoring still imagery from Kīlauea East Rift, Halemaʻumaʻu Thermal, and Mauna Loa North Rim.",
      subIds = listOf("hvo-pgcam", "hvo-f1cam", "hvo-mlcam"),
    ),
    ApiWebhookDisclosure(
      id = "faa-hilo-e",
      name = "FAA WeatherCams — Hilo East",
      category = IntegrationCategory.PUBLIC_CAMERAS,
      protocolType = "Public WeatherCam API",
      endpointOrTarget = "https://weathercams.faa.gov/api/sites/291/camera/1/latest-image",
      purpose = "Shows current aviation weather and sky visibility imagery looking east from Hilo.",
      subIds = listOf("Site: 291", "Camera: 1"),
    ),
    ApiWebhookDisclosure(
      id = "UH-MKWC-WEBCAMS",
      name = "University of Hawaiʻi Maunakea Weather Center Webcams",
      category = IntegrationCategory.PUBLIC_CAMERAS,
      protocolType = "Public Still Image Feed",
      endpointOrTarget = "https://mkwc.ifa.hawaii.edu/current/cams/{cfht|gemini}/",
      purpose = "Provides high-elevation summit atmospheric and horizon sky-condition imagery from Mauna Kea.",
      subIds = listOf("uh-maunakea (CFHT North)", "uh-gemini (Gemini West)"),
    ),
    ApiWebhookDisclosure(
      id = "HILO-BAY-CAM",
      name = "Pacific Tsunami Museum — Hilo Bay Live Cam Portal",
      category = IntegrationCategory.PUBLIC_CAMERAS,
      protocolType = "Public Web Reference Portal",
      endpointOrTarget = "https://tsunami.org/hilobaycam/",
      purpose = "Links directly to the public Hilo Bay coastal reference webcam portal.",
    ),

    // D. Cloud Authentication, Persistence & Generative AI
    ApiWebhookDisclosure(
      id = "FIREBASE-AI-LOGIC",
      name = "Firebase AI Logic (Gemini API)",
      category = IntegrationCategory.CLOUD_AI_AUTH,
      protocolType = "Cloud Generative AI SDK",
      endpointOrTarget = "Firebase.ai.generativeModel(...) · Protected by Firebase App Check",
      purpose = "Powers the GeoOS Situational Awareness Copilot and BTAM Section X analytical briefings using live context.",
      subIds = listOf("Primary: gemini-4-hydrogen", "Fallback: gemini-3.5-flash-lite"),
    ),
    ApiWebhookDisclosure(
      id = "FIREBASE-AUTH-GOOGLE-CM",
      name = "Firebase Authentication & Google Credential Manager",
      category = IntegrationCategory.CLOUD_AI_AUTH,
      protocolType = "Identity & Auth SDK",
      endpointOrTarget = "Firebase Auth · Android Jetpack Credential Manager (GetSignInWithGoogleOption)",
      purpose = "Authenticates signed-in analysts for per-user workspace sync (completely bypassed by the Anonymous Bystander portal).",
    ),
    ApiWebhookDisclosure(
      id = "FIREBASE-FIRESTORE",
      name = "Cloud Firestore Database",
      category = IntegrationCategory.CLOUD_AI_AUTH,
      protocolType = "Cloud NoSQL Database SDK",
      endpointOrTarget = "Google Cloud Firestore (Owner-scoped rules + Admin-SDK anonymous intake)",
      purpose = "Persists user-authored 7-sector threat records, case dossiers, and relayed anonymous intake triage items.",
      subIds = listOf("threats", "cases", "anonymous_bystander_reports"),
    ),
  )

  fun filterIntegrations(
    category: IntegrationCategory?,
    query: String = "",
  ): List<ApiWebhookDisclosure> {
    val trimmed = query.trim().lowercase()
    return allIntegrations.filter { item ->
      val categoryMatch = category == null || item.category == category
      val queryMatch = trimmed.isEmpty() ||
        item.id.lowercase().contains(trimmed) ||
        item.name.lowercase().contains(trimmed) ||
        item.protocolType.lowercase().contains(trimmed) ||
        item.endpointOrTarget.lowercase().contains(trimmed) ||
        item.purpose.lowercase().contains(trimmed) ||
        item.subIds.any { it.lowercase().contains(trimmed) }
      categoryMatch && queryMatch
    }
  }
}
