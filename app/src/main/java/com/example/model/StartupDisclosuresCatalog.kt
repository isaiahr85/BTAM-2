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

  const val DISCLOSURE_VERSION = "ALOHAISAIAH-AI-2.0"

  const val NON_AFFILIATION_TITLE = "Independent Tool · Non-Affiliation"
  const val NON_AFFILIATION_BODY =
    "AlohaIsaiah (AI) is an independent community safety and geospatial situational-awareness application. " +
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
      "or uptime. Do NOT rely on AlohaIsaiah (AI) for primary aviation navigation, maritime navigation, severe-weather warnings, " +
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
      purpose = "Fetches viewport-aligned Earth observation satellite imagery underlays for Hawaiʻi Island map views and Sat Feed snapshots with automatic cloud-free fallback.",
      subIds = listOf(
        "Layers: VIIRS_SNPP_CorrectedReflectance_TrueColor, VIIRS_NOAA20_CorrectedReflectance_TrueColor, MODIS_Terra_CorrectedReflectance_TrueColor, BlueMarble_NextGeneration",
        "Presets: orchidland, kilauea, mauna_loa, hilo_bay, pta_saddle, big_island",
      ),
    ),
    ApiWebhookDisclosure(
      id = "NOAA-GOES18-STAR",
      name = "NOAA NESDIS STAR GOES-18 Hawaiʻi Satellite Feed",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "HTTPS Satellite Imagery",
      endpointOrTarget = "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/SECTOR/hi/{band}/1200x1200.jpg",
      purpose = "Displays near-real-time GOES-West (GOES-18) Hawaiʻi sector GeoColor, Visible, Clean IR, Water Vapor, Cloud-Top Microphysics, Fire Detection, and Cloud Motion satellite imagery.",
      subIds = listOf("Bands: GEOCOLOR, 02 (Visible), 13 (Clean IR), 09 (Water Vapor), DayNightCloudMicroCombo (Cloud-Top), FireTemperature (Fire Detect), Cloud Motion"),
    ),
    ApiWebhookDisclosure(
      id = "IEM-GOES-WEST-WMS",
      name = "Iowa Mesonet NOAA GOES-West Live Satellite WMS",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "WMS Imagery API",
      endpointOrTarget = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_{vis|ir}.cgi",
      purpose = "Streams viewport-aligned live GOES-West visible and infrared satellite map overlays onto the interactive tactical map.",
      subIds = listOf("Layers: goes_west_vis, goes_west_ir"),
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
      name = "NOAA / NWS GeoServer & nowCOAST Hawaiʻi Doppler Radar WMS",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "WMS Radar API",
      endpointOrTarget = "https://opengeo.ncep.noaa.gov/geoserver/{workspace}/wms",
      purpose = "Renders viewport-aligned live Hawaiʻi Doppler weather radar reflectivity and base-velocity overlays with automatic GeoServer root and NOAA nowCOAST NEXRAD failover.",
      subIds = listOf(
        "Site MRMS: hawaii/hawaii_bref_qcd",
        "Site PHWA: phwa/phwa_sr_bref, phwa/phwa_sr_bvel",
        "Site PHKM: phkm/phkm_sr_bref",
        "Fallback: https://nowcoast.noaa.gov/arcgis/services/nowcoast/radar_meteo_imagery_nexrad_time/MapServer/WmsServer",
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
    ApiWebhookDisclosure(
      id = "NWS-ALERTS-HI",
      name = "National Weather Service (NWS) Hawaiʻi Active Alerts API",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "REST GeoJSON API",
      endpointOrTarget = "https://api.weather.gov/alerts/active?area=HI",
      purpose = "Streams active Hawaiʻi weather watches, warnings, advisories, and warning polygons (Flash Flood, High Surf, Wind, Hurricane, Tsunami, Red Flag) into the 8-step Weather Webhook Engine.",
      subIds = listOf("Zones: HIC001, HIZ019–HIZ028", "NOAA nowCOAST Forecast WMS (Wind, QPF Rainfall, Cyclone, Surf)"),
    ),
    ApiWebhookDisclosure(
      id = "HDOT-HIGIS-TRANSPORT",
      name = "Hawaiʻi DOT (HDOT) & Statewide GIS Transportation MapServer",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "ArcGIS REST GIS API",
      endpointOrTarget = "https://geodata.hawaii.gov/arcgis/rest/services/Transportation/MapServer",
      purpose = "Provides Hawaiʻi highway conditions, road work zones, lane closures, evacuation/emergency routes, harbor operations, and airport surface status with 1–5 min cadence.",
      subIds = listOf("11 HDOT Overlay Categories", "Optional Google Maps Key via Encrypted Secret Vault"),
    ),
    ApiWebhookDisclosure(
      id = "NOAA-SATELLITEMAPS-24H",
      name = "NOAA Satellite Maps 24-Hour Merged GeoColor ImageServer",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "ArcGIS REST ImageServer API",
      endpointOrTarget = "https://satellitemaps.nesdis.noaa.gov/arcgis/rest/services/MERGEDGC_Last_24hr/ImageServer/exportImage",
      purpose = "Provides time-enabled 24-hour rolling merged GOES-West & GOES-East GeoColor satellite imagery with 15-minute historical time-scrubbing.",
      subIds = listOf("GOES-18 Primary -> GOES-19 / NASA GIBS Failover", "9-Band STAR Direct CDN + AirMass & GLM"),
    ),
    ApiWebhookDisclosure(
      id = "IEM-NEXRAD-RIDGE-4SITE",
      name = "Iowa Environmental Mesonet (IEM) Hawaiʻi 4-Site NEXRAD RIDGE TMS/WMS",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "Web Mercator TMS & RIDGE WMS API",
      endpointOrTarget = "https://mesonet.agron.iastate.edu/cache/tile.py/1.0.0/ridge::{PHWA|PHKM|PHMO|PHKI}-{N0B|N0Q|N0U|N0S|NET}-{TIME}/{z}/{x}/{y}.png",
      purpose = "Layers all four official Hawaiʻi WSR-88D Doppler radar sites (PHWA, PHKM, PHMO, PHKI) in Big Island priority z-order with 5-minute loop scrubbing and IEM storm attributes GeoJSON.",
      subIds = listOf("Sites: PHWA, PHKM, PHMO, PHKI", "Products: N0B, N0Q, N0U, N0S, NET", "Storm Attributes: nexrad_attr.py"),
    ),
    ApiWebhookDisclosure(
      id = "NWS-RADAR-STATION-API",
      name = "NWS Radar Station Health & Point Grid Metadata API",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "REST GeoJSON API",
      endpointOrTarget = "https://api.weather.gov/radar/stations/{PHWA|PHKM|PHMO|PHKI} · https://api.weather.gov/points/{lat},{lon}",
      purpose = "Monitors live RDA operational status, scan age, and latency for all four Hawaiʻi NEXRAD stations and resolves NWS Honolulu (HFO) forecast gridpoints.",
      subIds = listOf("Automatic GOES-18 IR degradation on radar outage", "Compliant AlohaIsaiah User-Agent header"),
    ),
    ApiWebhookDisclosure(
      id = "HAWAII-COUNTY-GIS-CD",
      name = "Hawaiʻi County GIS & Civil Defense REST Services (with Statewide GIS Failover)",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "ArcGIS REST Feature & Map Services",
      endpointOrTarget = "https://gis.hawaiicounty.gov/arcgis/rest/services · Failover: https://geodata.hawaii.gov/arcgis/rest/services",
      purpose = "Provides official Hawaiʻi County Civil Defense road closures, shelters, volcanic/tsunami hazard zones, and switchable Oʻahu (HoLIS), Maui, and Kauaʻi county GIS portals.",
      subIds = listOf("Primary: Hawaiʻi County GIS", "Auto-Failover: State of Hawaiʻi Statewide GIS"),
    ),
    ApiWebhookDisclosure(
      id = "FEMA-OPENFEMA-HI",
      name = "FEMA OpenFEMA Hawaiʻi Disaster Declarations API v2",
      category = IntegrationCategory.GEOSPATIAL_WEATHER,
      protocolType = "REST JSON API",
      endpointOrTarget = "https://www.fema.gov/api/open/v2/DisasterDeclarationsSummaries?\$filter=state eq 'HI'",
      purpose = "Retrieves official federal disaster declarations, incident classifications, and designated Hawaiʻi county areas for multi-agency situational awareness.",
      subIds = listOf("Optional ADS-B Exchange Failover Slot in Local Secret Vault"),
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
      purpose = "Polls Multi-Agency Watch Desk follow-up questions for an anonymous report by sending only a locally computed SHA-256 receipt hash in the POST body so hashes never appear in URL logs.",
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
      id = "PUBLIC-SOCIAL-SCRAPER",
      name = "Public Social & Hazard Scraper (Mastodon, NWS & RSS/Atom)",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Public Read-Only HTTPS Scraper",
      endpointOrTarget = "https://mastodon.social/api/v1/timelines/tag/hawaii · https://api.weather.gov/alerts/active?area=HI · Operator HTTPS RSS/JSON",
      purpose = "Ingests live public social advisories, NWS hazard bulletins, and operator-supplied RSS/Atom/JSON feeds for anti-terrorist, critical-infrastructure, and traffic watch classification.",
      subIds = listOf("Engine: AiSocialScraperEngine", "Zero PII retention"),
    ),
    ApiWebhookDisclosure(
      id = "GROUNDOPS-EDGE-SYNC",
      name = "GroundOps 12V Local Edge Hub & 4-Tier Failover Sync",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Bidirectional LAN HTTP + Meshtastic 915 MHz LoRa",
      endpointOrTarget = "Operator-configured Local LAN Edge Hub (/api/v1/sync) · USB-OTG/BLE Heltec T114 (PortNum 256)",
      purpose = "Replicates encrypted CRDT hub inventories and <200-byte hazard packets over local Wi-Fi, priority telecom, 915 MHz LoRa, or sneakernet during island WAN outages.",
      subIds = listOf("Slot: EDGE_HUB_SYNC_URL", "Proto3 Wire MTU <= 200B"),
    ),
    ApiWebhookDisclosure(
      id = "WEBHOOK-FB-GRAPH-INGEST",
      name = "Facebook Page / Feed Webhook Parser (Inbound)",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Inbound Webhook Schema Parser",
      endpointOrTarget = "Local JSON ingestion (entry[].messaging / entry[].changes)",
      purpose = "Parses operator-supplied Facebook webhook JSON payloads on-device for Multi-Agency Watch narrative triage and infrastructure correlation.",
      subIds = listOf("Parser: FacebookConnectorParser"),
    ),
    ApiWebhookDisclosure(
      id = "WEBHOOK-TG-BOT-INGEST",
      name = "Telegram Bot API Update Webhook Parser (Inbound)",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Inbound Webhook Schema Parser",
      endpointOrTarget = "Local JSON ingestion (result[].message / channel_post)",
      purpose = "Parses operator-supplied Telegram Bot update webhook JSON payloads on-device for Multi-Agency Watch triage and threat correlation.",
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
    ApiWebhookDisclosure(
      id = "WEBHOOK-WEATHER-AUTOMATION",
      name = "Weather Intelligence 8-Step Webhook & Rules Engine",
      category = IntegrationCategory.WEBHOOKS_RELAYS,
      protocolType = "Event-Driven Rule Engine & Optional Outbound POST",
      endpointOrTarget = "Local 8-stage pipeline + optional Vault-stored HTTPS relay (WEATHER_WEBHOOK_RELAY_URL)",
      purpose = "Processes NWS Hawaiʻi alerts through Receive → Validate → Geofence → Map Object → Overlay → Notify → Log → Execute Actions (Rules #1 Flood, #2 High Wind, #3 Heavy Rain) and optionally relays JSON payloads to an operator webhook.",
      subIds = listOf("Engine: WeatherWebhookEngine", "Slot: WEATHER_WEBHOOK_RELAY_URL"),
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
    ApiWebhookDisclosure(
      id = "GOAKAMAI-TRAFFIC-CAMS",
      name = "GoAkamai Hawaiʻi Corridor Traffic & Camera Network",
      category = IntegrationCategory.PUBLIC_CAMERAS,
      protocolType = "Public Traffic & Corridor Camera Portal",
      endpointOrTarget = "https://goakamai.org/",
      purpose = "Supplies map-linked Hawaiʻi traffic camera metadata, corridor health status, active incidents, lane closures, and ADT counts across Hawaiʻi Island arteries.",
      subIds = listOf("6 GoAkamai Overlay Categories", "Big Island Corridor Cameras"),
    ),

    // D. Cloud Authentication, Persistence & Generative AI
    ApiWebhookDisclosure(
      id = "FIREBASE-AI-LOGIC",
      name = "Firebase AI Logic (Gemini API)",
      category = IntegrationCategory.CLOUD_AI_AUTH,
      protocolType = "Cloud Generative AI SDK",
      endpointOrTarget = "Firebase.ai.generativeModel(...) · Protected by Firebase App Check",
      purpose = "Powers the GeoOS Situational Awareness Copilot and Multi-Agency Watch & AI Social Scraper analytical briefings using live context.",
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
