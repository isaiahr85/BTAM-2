package com.example.watch

enum class WatchCategory(val label: String) {
  CRITICAL_INFRASTRUCTURE("Critical Infra"),
  COUNTER_TERROR_WATCH("Anti-Terror Watch"),
  CORRIDOR_DISRUPTION("Traffic & Corridors"),
  RF_CYBER_ANOMALY("RF & Digital"),
  COORDINATED_DISINFO("Disinfo & Rumor"),
}

enum class WatchRiskLevel(val label: String) {
  LOW("Low"),
  MODERATE("Moderate"),
  ELEVATED("Elevated"),
  HIGH("High"),
  CRITICAL("Critical"),
}

data class ScrapedSocialItem(
  val id: String,
  val sourcePlatform: String,
  val channelLabel: String,
  val headline: String,
  val excerpt: String,
  val publishedEpochMs: Long,
  val watchCategory: WatchCategory,
  val riskScore: Int,
  val riskLevel: WatchRiskLevel,
  val matchedIndicators: List<String>,
  val corroborated: Boolean = false,
  val latitude: Double? = null,
  val longitude: Double? = null,
  val aiTriageNote: String? = null,
)

data class WatchConvergencePoint(
  val id: String,
  val label: String,
  val latitude: Double,
  val longitude: Double,
  val category: WatchCategory,
  val signalCount: Int,
  val summary: String,
)

data class DigitalTrafficAnomaly(
  val id: String,
  val corridor: String,
  val domain: String,
  val statusLabel: String,
  val riskLevel: WatchRiskLevel,
  val detail: String,
  val latitude: Double,
  val longitude: Double,
)

data class GeminiWatchBriefing(
  val watchSummary: String,
  val elevatedWatchIndicators: List<String>,
  val criticalInfrastructureRisks: List<String>,
  val digitalTrafficAnomalies: List<String>,
  val multiAgencyActions: List<String>,
  val corroborationCaveats: String,
)

sealed interface WatchBriefingUiState {
  data object Idle : WatchBriefingUiState
  data class Streaming(val statusLabel: String, val receivedChars: Int) : WatchBriefingUiState
  data class Success(val briefing: GeminiWatchBriefing, val modelUsed: String) : WatchBriefingUiState
  data class Error(val message: String) : WatchBriefingUiState
}

data class MultiAgencyWatchState(
  val scrapedItems: List<ScrapedSocialItem> = emptyList(),
  val selectedCategory: WatchCategory? = null,
  val convergencePoints: List<WatchConvergencePoint> = emptyList(),
  val trafficAnomalies: List<DigitalTrafficAnomaly> = emptyList(),
  val isScraping: Boolean = false,
  val lastScrapeSummary: String = "Ready to scrape public Hawaiʻi feeds & social streams",
  val lastScrapeEpochMs: Long? = null,
  val briefingState: WatchBriefingUiState = WatchBriefingUiState.Idle,
)
