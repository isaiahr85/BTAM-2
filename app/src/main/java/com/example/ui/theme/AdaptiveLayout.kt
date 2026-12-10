package com.example.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AdaptiveWindowTier {
  COMPACT,
  MEDIUM,
  EXPANDED,
}

@Immutable
data class AdaptiveLayoutMetrics(
  val tier: AdaptiveWindowTier,
  val widthDp: Dp,
  val heightDp: Dp,
) {
  val isCompact: Boolean get() = tier == AdaptiveWindowTier.COMPACT
  val isMedium: Boolean get() = tier == AdaptiveWindowTier.MEDIUM
  val isExpanded: Boolean get() = tier == AdaptiveWindowTier.EXPANDED
  val isTabletOrWide: Boolean get() = tier != AdaptiveWindowTier.COMPACT
  val isLandscape: Boolean get() = widthDp > heightDp
  val useNavigationRail: Boolean get() = widthDp >= 600.dp
  val useExpandedCommandRail: Boolean get() = widthDp >= 840.dp
  val showDockedMapInspector: Boolean get() = widthDp >= 840.dp
  val gridColumnCount: Int
    get() = when (tier) {
      AdaptiveWindowTier.COMPACT -> 1
      AdaptiveWindowTier.MEDIUM -> 2
      AdaptiveWindowTier.EXPANDED -> 2
    }
  val denseGridColumnCount: Int
    get() = when (tier) {
      AdaptiveWindowTier.COMPACT -> 2
      AdaptiveWindowTier.MEDIUM -> 3
      AdaptiveWindowTier.EXPANDED -> 4
    }
  val contentHorizontalPadding: Dp
    get() = when (tier) {
      AdaptiveWindowTier.COMPACT -> 16.dp
      AdaptiveWindowTier.MEDIUM -> 20.dp
      AdaptiveWindowTier.EXPANDED -> 24.dp
    }
}

fun classifyAdaptiveLayout(widthDp: Dp, heightDp: Dp): AdaptiveLayoutMetrics {
  val tier = when {
    widthDp >= 840.dp -> AdaptiveWindowTier.EXPANDED
    widthDp >= 600.dp -> AdaptiveWindowTier.MEDIUM
    else -> AdaptiveWindowTier.COMPACT
  }
  return AdaptiveLayoutMetrics(
    tier = tier,
    widthDp = widthDp,
    heightDp = heightDp,
  )
}

val LocalAdaptiveLayout = compositionLocalOf {
  classifyAdaptiveLayout(widthDp = 412.dp, heightDp = 915.dp)
}

@Composable
fun AdaptiveLayoutProvider(
  modifier: Modifier = Modifier.fillMaxSize(),
  content: @Composable (AdaptiveLayoutMetrics) -> Unit,
) {
  BoxWithConstraints(modifier = modifier) {
    val metrics = remember(maxWidth, maxHeight) {
      classifyAdaptiveLayout(widthDp = maxWidth, heightDp = maxHeight)
    }
    CompositionLocalProvider(LocalAdaptiveLayout provides metrics) {
      content(metrics)
    }
  }
}

@Composable
fun AdaptiveTwoPaneLayout(
  left: @Composable () -> Unit,
  right: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  leftWeight: Float = 1f,
  rightWeight: Float = 1f,
  spacing: Dp = 16.dp,
  enableAtMedium: Boolean = false,
) {
  val layout = LocalAdaptiveLayout.current
  val sideBySide = layout.isExpanded || (enableAtMedium && layout.isMedium)
  if (sideBySide) {
    Row(
      modifier = modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      Box(modifier = Modifier.weight(leftWeight)) {
        left()
      }
      Box(modifier = Modifier.weight(rightWeight)) {
        right()
      }
    }
  } else {
    Column(
      modifier = modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
      left()
      right()
    }
  }
}

@Composable
fun <T> AdaptiveCardGrid(
  items: List<T>,
  columns: Int,
  modifier: Modifier = Modifier,
  horizontalSpacing: Dp = 12.dp,
  verticalSpacing: Dp = 12.dp,
  itemContent: @Composable (T) -> Unit,
) {
  val safeColumns = columns.coerceAtLeast(1)
  if (safeColumns == 1) {
    Column(
      modifier = modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
      items.forEach { item ->
        itemContent(item)
      }
    }
  } else {
    Column(
      modifier = modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
      items.chunked(safeColumns).forEach { rowItems ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        ) {
          rowItems.forEach { item ->
            Box(modifier = Modifier.weight(1f)) {
              itemContent(item)
            }
          }
          val emptySlots = safeColumns - rowItems.size
          repeat(emptySlots) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}
