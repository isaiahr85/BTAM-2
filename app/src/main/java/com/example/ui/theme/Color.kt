package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// ── Mālama Hawaiʻi Warm Linen Light Palette (Default) ────────────────────────
val MalamaLinenBg = Color(0xFFFAF6EE)
val MalamaShellWhite = Color(0xFFFFFFFF)
val MalamaSandSurface = Color(0xFFF3EDE0)
val MalamaNavBarBg = Color(0xFFF7F3EA)
val MalamaNavActivePill = Color(0xFFEAE1D1)
val MalamaSandBorder = Color(0xFFE6DEC8)
val MalamaSandOutline = Color(0xFFCBBFA5)
val MalamaCharcoalInk = Color(0xFF1C1B18)
val MalamaSlateMuted = Color(0xFF5A574E)

// 4 Signature Island Tones (Light)
val MalamaSagePrimary = Color(0xFF3E7861)
val MalamaSageLight = Color(0xFF549178)
val MalamaSageDeep = Color(0xFF336350)
val MalamaSageContainer = Color(0xFFE4F0EA)
val MalamaSageOnContainer = Color(0xFF153629)

val MalamaPacificSecondary = Color(0xFF1F5173)
val MalamaPacificLight = Color(0xFF2D688E)
val MalamaPacificDeep = Color(0xFF173E5A)
val MalamaPacificContainer = Color(0xFFE1ECF4)
val MalamaPacificOnContainer = Color(0xFF0E2C42)

val MalamaKoaTertiary = Color(0xFFBD7F38)
val MalamaKoaLight = Color(0xFFCC8D44)
val MalamaKoaDeep = Color(0xFFA26724)
val MalamaKoaContainer = Color(0xFFF6EAD9)
val MalamaKoaOnContainer = Color(0xFF3D2508)

val MalamaLehuaCoral = Color(0xFFCF785F)
val MalamaLehuaLight = Color(0xFFDC866D)
val MalamaLehuaDeep = Color(0xFFB56048)
val MalamaLehuaContainer = Color(0xFFF7E5DF)
val MalamaLehuaOnContainer = Color(0xFF471B10)

// Hero Banner Ocean-Forest & Hawaiian Landscape Tones
val MalamaHeroOceanDeep = Color(0xFF1C4A5B)
val MalamaHeroForestMid = Color(0xFF2F6658)
val MalamaHeroSkySoft = Color(0xFFDDECE7)
val MalamaHeroMountainLight = Color(0xFF5A8463)
val MalamaHeroMountainShadow = Color(0xFF3D6349)
val MalamaHeroWaveDeep = Color(0xFF215E7E)
val MalamaHeroWaveMid = Color(0xFF4E97B3)
val MalamaHeroWaveFoam = Color(0xFFE7F5F8)

// ── Mālama Hawaiʻi Volcanic Night Dark Palette ───────────────────────────────
val VolcanicBg = Color(0xFF121817)
val VolcanicSurface = Color(0xFF1A2321)
val VolcanicSurfaceContainer = Color(0xFF212D2A)
val VolcanicSurfaceHigh = Color(0xFF293834)
val VolcanicBorder = Color(0xFF2F403B)
val VolcanicOutline = Color(0xFF445A54)
val VolcanicInkPrimary = Color(0xFFF4EFE6)
val VolcanicInkMuted = Color(0xFFB5B0A3)

val VolcanicSagePrimary = Color(0xFF6FB597)
val VolcanicSageContainer = Color(0xFF1E3E31)
val VolcanicSageOnContainer = Color(0xFFC8EFE0)

val VolcanicPacificSecondary = Color(0xFF68A8D1)
val VolcanicPacificContainer = Color(0xFF163549)
val VolcanicPacificOnContainer = Color(0xFFCDE7F8)

val VolcanicKoaTertiary = Color(0xFFE2A861)
val VolcanicKoaContainer = Color(0xFF422F16)
val VolcanicKoaOnContainer = Color(0xFFFFE5C2)

val VolcanicLehuaCoral = Color(0xFFE5957E)
val VolcanicLehuaContainer = Color(0xFF49241B)
val VolcanicLehuaOnContainer = Color(0xFFFFDDD4)

// Legacy Tactical Aliases (retained for compatibility with tactical/map modules)
val TacticalBg = VolcanicBg
val TacticalSurface = VolcanicSurface
val TacticalSurfaceElevated = VolcanicSurfaceContainer
val TacticalSurfaceVariant = VolcanicSurfaceHigh
val TacticalOutline = VolcanicOutline
val TacticalTeal = MalamaSagePrimary
val TacticalTealBright = VolcanicSagePrimary
val TacticalCyan = MalamaPacificSecondary
val TacticalAmber = MalamaKoaTertiary
val TacticalTextPrimary = VolcanicInkPrimary
val TacticalTextMuted = VolcanicInkMuted

// Situational Awareness & Threat Severity Colors (Section 5 Standard)
val AlertCritical = Color(0xFFD32F2F)
val AlertWarning = Color(0xFFD9820B)
val AlertCaution = Color(0xFFC29B00)
val AlertInfo = Color(0xFF0284C7)
val AlertNormal = Color(0xFF2E8B57)

// Airspace Classification Colors (Section 5 Aviation Standard)
val AirspaceClassA = Color(0xFF1565C0) // Deep Blue
val AirspaceClassB = Color(0xFF8E24AA) // Purple
val AirspaceClassC = Color(0xFF00BCD4) // Cyan
val AirspaceClassD = Color(0xFF2E7D32) // Green
val AirspaceClassE = Color(0xFF78909C) // Gray
val AirspaceRestricted = Color(0xFFE53935) // Red
val AirspaceTfr = Color(0xFFFF1744) // Bright Red

fun contrastContentColor(background: Color): Color {
  return if (background.luminance() > 0.42f) Color(0xFF081018) else Color(0xFFF8FAFC)
}
