package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

enum class ThemePosture(val label: String) {
  WARM_LIGHT("Warm Linen"),
  VOLCANIC_DARK("Volcanic Night"),
  SYSTEM("System"),
}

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
  onPrimary = Color(0xFF0A241B),
  primaryContainer = VolcanicSageContainer,
  onPrimaryContainer = VolcanicSageOnContainer,
  secondary = VolcanicPacificSecondary,
  onSecondary = Color(0xFF062030),
  secondaryContainer = VolcanicPacificContainer,
  onSecondaryContainer = VolcanicPacificOnContainer,
  tertiary = VolcanicKoaTertiary,
  onTertiary = Color(0xFF2B1B05),
  tertiaryContainer = VolcanicKoaContainer,
  onTertiaryContainer = VolcanicKoaOnContainer,
  background = VolcanicBg,
  onBackground = VolcanicInkPrimary,
  surface = VolcanicSurface,
  onSurface = VolcanicInkPrimary,
  surfaceVariant = VolcanicSurfaceContainer,
  onSurfaceVariant = VolcanicInkMuted,
  surfaceContainerLowest = Color(0xFF0E1413),
  surfaceContainerLow = VolcanicSurface,
  surfaceContainer = VolcanicSurfaceContainer,
  surfaceContainerHigh = VolcanicSurfaceHigh,
  surfaceContainerHighest = Color(0xFF32433E),
  outline = VolcanicOutline,
  outlineVariant = VolcanicBorder,
  error = VolcanicLehuaCoral,
  onError = Color(0xFF2D0D07),
  errorContainer = VolcanicLehuaContainer,
  onErrorContainer = VolcanicLehuaOnContainer,
)

val VeriScopeShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun VeriScopeTheme(
  themePosture: ThemePosture = ThemePosture.WARM_LIGHT,
  darkTheme: Boolean? = null,
  textScalePreset: TextScalePreset = TextScalePreset.STANDARD,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val resolvedDark = darkTheme ?: when (themePosture) {
    ThemePosture.WARM_LIGHT -> false
    ThemePosture.VOLCANIC_DARK -> true
    ThemePosture.SYSTEM -> systemDark
  }
  val colorScheme = if (resolvedDark) MalamaVolcanicDarkColorScheme else MalamaWarmLightColorScheme
  val baseDensity = LocalDensity.current
  val scaledDensity = remember(baseDensity, textScalePreset) {
    Density(
      density = baseDensity.density,
      fontScale = baseDensity.fontScale * textScalePreset.multiplier,
    )
  }

  CompositionLocalProvider(LocalDensity provides scaledDensity) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = VeriScopeShapes,
      content = content,
    )
  }
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  VeriScopeTheme(darkTheme = darkTheme, content = content)
}
