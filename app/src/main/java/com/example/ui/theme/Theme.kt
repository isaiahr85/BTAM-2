package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography as M3Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.groundops.coop.OpsPosture

enum class ThemePosture(val label: String) {
  SPACE_FORCE_GALACTIC("Space Force Galactic"),
  VOLCANIC_DARK("Obsidian Space"),
  OLED_TACTICAL("OLED Tactical"),
  WARM_LIGHT("Warm Mālama"),
  SYSTEM("System"),
}

val LocalIsSpaceForceTheme = compositionLocalOf { true }
val LocalIsDarkThemePosture = compositionLocalOf { true }

/**
 * Battery-hardened OLED Tactical HUD palette (#000000 pixels off + #00FF41 glare-legible green).
 */
object HudColors {
  val TrueBlack = Color(0xFF000000)
  val PanelSurface = Color(0xFF0A0F0A)
  val PixelGreen = Color(0xFF00FF41)
  val DimGreen = Color(0xFF007A1F)
  val AmberWarn = Color(0xFFFFB300)
  val AlertRed = Color(0xFFFF2A2A)
  val BlackAutonomy = Color(0xFFFF0055)
}

fun OpsPosture.hudColor(): Color = when (this) {
  OpsPosture.GREEN -> HudColors.PixelGreen
  OpsPosture.AMBER -> HudColors.AmberWarn
  OpsPosture.RED -> HudColors.AlertRed
  OpsPosture.BLACK -> HudColors.BlackAutonomy
}

private val SpaceForceGalacticColorScheme = darkColorScheme(
  primary = SpaceOrbitalCobalt,
  onPrimary = Color(0xFF020814),
  primaryContainer = SpaceCobaltContainer,
  onPrimaryContainer = SpaceCobaltOnContainer,
  secondary = SpaceStarlightCyan,
  onSecondary = Color(0xFF001C24),
  secondaryContainer = SpaceCyanContainer,
  onSecondaryContainer = SpaceCyanOnContainer,
  tertiary = SpaceIonIndigo,
  onTertiary = Color(0xFF0B0E2A),
  tertiaryContainer = SpaceIndigoContainer,
  onTertiaryContainer = SpaceIndigoOnContainer,
  background = SpaceVoidBg,
  onBackground = SpaceStarlightIce,
  surface = SpaceHullSurface,
  onSurface = SpaceStarlightIce,
  surfaceVariant = SpaceCardContainer,
  onSurfaceVariant = SpaceTelemetrySlate,
  surfaceContainerLowest = Color(0xFF02040A),
  surfaceContainerLow = SpaceDeckLow,
  surfaceContainer = SpaceCardContainer,
  surfaceContainerHigh = SpaceCardHigh,
  surfaceContainerHighest = SpacePlateHighest,
  outline = SpaceOutlineRim,
  outlineVariant = SpaceBorderHairline,
  error = SpaceAlertCrimson,
  onError = Color(0xFF28040C),
  errorContainer = SpaceAlertContainer,
  onErrorContainer = SpaceAlertOnContainer,
)

private val MalamaWarmLightColorScheme = lightColorScheme(
  primary = MalamaSagePrimary,
  onPrimary = Color.White,
  primaryContainer = MalamaSageContainer,
  onPrimaryContainer = MalamaSageOnContainer,
  secondary = MalamaPacificSecondary,
  onSecondary = Color.White,
  secondaryContainer = MalamaPacificContainer,
  onSecondaryContainer = MalamaPacificOnContainer,
  tertiary = MalamaKoaTertiary,
  onTertiary = Color.White,
  tertiaryContainer = MalamaKoaContainer,
  onTertiaryContainer = MalamaKoaOnContainer,
  background = MalamaLinenBg,
  onBackground = MalamaCharcoalInk,
  surface = MalamaShellWhite,
  onSurface = MalamaCharcoalInk,
  surfaceVariant = MalamaSandSurface,
  onSurfaceVariant = MalamaSlateMuted,
  surfaceContainerLowest = MalamaShellWhite,
  surfaceContainerLow = MalamaNavBarBg,
  surfaceContainer = MalamaSandSurface,
  surfaceContainerHigh = MalamaNavActivePill,
  surfaceContainerHighest = Color(0xFFE3D8C3),
  outline = MalamaSandOutline,
  outlineVariant = MalamaSandBorder,
  error = Color(0xFFB3382C),
  onError = Color.White,
  errorContainer = MalamaLehuaContainer,
  onErrorContainer = MalamaLehuaOnContainer,
)

private val MalamaVolcanicDarkColorScheme = darkColorScheme(
  primary = VolcanicSagePrimary,
  onPrimary = Color(0xFF04221A),
  primaryContainer = VolcanicSageContainer,
  onPrimaryContainer = VolcanicSageOnContainer,
  secondary = VolcanicPacificSecondary,
  onSecondary = Color(0xFF041D2E),
  secondaryContainer = VolcanicPacificContainer,
  onSecondaryContainer = VolcanicPacificOnContainer,
  tertiary = VolcanicKoaTertiary,
  onTertiary = Color(0xFF281904),
  tertiaryContainer = VolcanicKoaContainer,
  onTertiaryContainer = VolcanicKoaOnContainer,
  background = VolcanicBg,
  onBackground = VolcanicInkPrimary,
  surface = VolcanicSurface,
  onSurface = VolcanicInkPrimary,
  surfaceVariant = VolcanicSurfaceContainer,
  onSurfaceVariant = VolcanicInkMuted,
  surfaceContainerLowest = Color(0xFF05090E),
  surfaceContainerLow = VolcanicSurface,
  surfaceContainer = VolcanicSurfaceContainer,
  surfaceContainerHigh = VolcanicSurfaceHigh,
  surfaceContainerHighest = Color(0xFF283E54),
  outline = VolcanicOutline,
  outlineVariant = VolcanicBorder,
  error = VolcanicLehuaCoral,
  onError = Color(0xFF2D0D07),
  errorContainer = VolcanicLehuaContainer,
  onErrorContainer = VolcanicLehuaOnContainer,
)

private val OledTacticalColorScheme = darkColorScheme(
  primary = HudColors.PixelGreen,
  onPrimary = HudColors.TrueBlack,
  primaryContainer = Color(0xFF08240E),
  onPrimaryContainer = HudColors.PixelGreen,
  secondary = HudColors.AmberWarn,
  onSecondary = HudColors.TrueBlack,
  secondaryContainer = Color(0xFF241B00),
  onSecondaryContainer = HudColors.AmberWarn,
  tertiary = HudColors.BlackAutonomy,
  onTertiary = HudColors.TrueBlack,
  tertiaryContainer = Color(0xFF2B0010),
  onTertiaryContainer = HudColors.BlackAutonomy,
  background = HudColors.TrueBlack,
  onBackground = HudColors.PixelGreen,
  surface = HudColors.TrueBlack,
  onSurface = HudColors.PixelGreen,
  surfaceVariant = HudColors.PanelSurface,
  onSurfaceVariant = Color(0xFF8CFF9F),
  surfaceContainerLowest = HudColors.TrueBlack,
  surfaceContainerLow = HudColors.TrueBlack,
  surfaceContainer = HudColors.PanelSurface,
  surfaceContainerHigh = Color(0xFF0E180E),
  surfaceContainerHighest = Color(0xFF132213),
  outline = HudColors.PixelGreen,
  outlineVariant = HudColors.DimGreen,
  error = HudColors.AlertRed,
  onError = HudColors.TrueBlack,
  errorContainer = Color(0xFF2E0707),
  onErrorContainer = HudColors.AlertRed,
)

private val OledTacticalTypography = M3Typography(
  headlineMedium = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    letterSpacing = 1.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    letterSpacing = 1.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 15.sp,
    letterSpacing = 1.sp,
  ),
  titleSmall = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    letterSpacing = 0.8.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 14.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 13.sp,
  ),
  bodySmall = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    letterSpacing = 0.8.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    letterSpacing = 0.8.sp,
  ),
)

val VeriScopeShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(26.dp),
)

val SpaceForceShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(22.dp),
)

val OledTacticalShapes = Shapes(
  extraSmall = RoundedCornerShape(2.dp),
  small = RoundedCornerShape(2.dp),
  medium = RoundedCornerShape(4.dp),
  large = RoundedCornerShape(4.dp),
  extraLarge = RoundedCornerShape(6.dp),
)

@Composable
fun VeriScopeTheme(
  themePosture: ThemePosture = ThemePosture.SPACE_FORCE_GALACTIC,
  forceOledTactical: Boolean = false,
  darkTheme: Boolean? = null,
  textScalePreset: TextScalePreset = TextScalePreset.STANDARD,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val useOled = forceOledTactical || themePosture == ThemePosture.OLED_TACTICAL
  val resolvedDark = darkTheme ?: when (themePosture) {
    ThemePosture.WARM_LIGHT -> false
    ThemePosture.SPACE_FORCE_GALACTIC, ThemePosture.VOLCANIC_DARK, ThemePosture.OLED_TACTICAL -> true
    ThemePosture.SYSTEM -> systemDark
  }
  val isSpaceForce = !useOled && (
    themePosture == ThemePosture.SPACE_FORCE_GALACTIC ||
      (themePosture == ThemePosture.SYSTEM && resolvedDark) ||
      (darkTheme == true && themePosture == ThemePosture.SPACE_FORCE_GALACTIC)
    )
  val colorScheme = when {
    useOled -> OledTacticalColorScheme
    !resolvedDark -> MalamaWarmLightColorScheme
    themePosture == ThemePosture.VOLCANIC_DARK -> MalamaVolcanicDarkColorScheme
    else -> SpaceForceGalacticColorScheme
  }
  val activeTypography = if (useOled) OledTacticalTypography else Typography
  val activeShapes = when {
    useOled -> OledTacticalShapes
    isSpaceForce -> SpaceForceShapes
    else -> VeriScopeShapes
  }
  val baseDensity = LocalDensity.current
  val scaledDensity = remember(baseDensity, textScalePreset) {
    Density(
      density = baseDensity.density,
      fontScale = baseDensity.fontScale * textScalePreset.multiplier,
    )
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !resolvedDark
      controller.isAppearanceLightNavigationBars = !resolvedDark
    }
  }

  CompositionLocalProvider(
    LocalDensity provides scaledDensity,
    LocalIsSpaceForceTheme provides isSpaceForce,
    LocalIsDarkThemePosture provides resolvedDark,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = activeTypography,
      shapes = activeShapes,
      content = content,
    )
  }
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  VeriScopeTheme(
    themePosture = if (darkTheme) ThemePosture.SPACE_FORCE_GALACTIC else ThemePosture.WARM_LIGHT,
    darkTheme = darkTheme,
    content = content,
  )
}
