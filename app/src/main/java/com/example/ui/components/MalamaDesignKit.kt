package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.IslandRole
import com.example.ui.theme.MalamaHeroForestMid
import com.example.ui.theme.MalamaHeroMountainLight
import com.example.ui.theme.MalamaHeroMountainShadow
import com.example.ui.theme.MalamaHeroOceanDeep
import com.example.ui.theme.MalamaHeroSkySoft
import com.example.ui.theme.MalamaHeroWaveDeep
import com.example.ui.theme.MalamaHeroWaveFoam
import com.example.ui.theme.MalamaHeroWaveMid
import com.example.ui.theme.MalamaKoaContainer
import com.example.ui.theme.MalamaKoaDeep
import com.example.ui.theme.MalamaKoaLight
import com.example.ui.theme.MalamaKoaOnContainer
import com.example.ui.theme.MalamaKoaTertiary
import com.example.ui.theme.MalamaLehuaContainer
import com.example.ui.theme.MalamaLehuaCoral
import com.example.ui.theme.MalamaLehuaDeep
import com.example.ui.theme.MalamaLehuaLight
import com.example.ui.theme.MalamaLehuaOnContainer
import com.example.ui.theme.MalamaPacificContainer
import com.example.ui.theme.MalamaPacificDeep
import com.example.ui.theme.MalamaPacificLight
import com.example.ui.theme.MalamaPacificOnContainer
import com.example.ui.theme.MalamaPacificSecondary
import com.example.ui.theme.LocalIsDarkThemePosture
import com.example.ui.theme.LocalIsSpaceForceTheme
import com.example.ui.theme.MalamaSageContainer
import com.example.ui.theme.MalamaSageDeep
import com.example.ui.theme.MalamaSageLight
import com.example.ui.theme.MalamaSageOnContainer
import com.example.ui.theme.MalamaSagePrimary
import com.example.ui.theme.SpaceAlertContainer
import com.example.ui.theme.SpaceAlertCrimson
import com.example.ui.theme.SpaceAlertOnContainer
import com.example.ui.theme.SpaceCobaltContainer
import com.example.ui.theme.SpaceCobaltOnContainer
import com.example.ui.theme.SpaceCyanContainer
import com.example.ui.theme.SpaceCyanOnContainer
import com.example.ui.theme.SpaceHeroCobaltMid
import com.example.ui.theme.SpaceHeroHorizonCyan
import com.example.ui.theme.SpaceHeroNebulaGlow
import com.example.ui.theme.SpaceHeroRidgeAccent
import com.example.ui.theme.SpaceHeroRidgeDark
import com.example.ui.theme.SpaceHeroVoidStart
import com.example.ui.theme.SpaceIndigoContainer
import com.example.ui.theme.SpaceIndigoOnContainer
import com.example.ui.theme.SpaceIonIndigo
import com.example.ui.theme.SpaceOrbitalCobalt
import com.example.ui.theme.SpaceStarlightCyan
import com.example.ui.theme.SpaceToneCobaltEnd
import com.example.ui.theme.SpaceToneCobaltStart
import com.example.ui.theme.SpaceToneCrimsonEnd
import com.example.ui.theme.SpaceToneCrimsonStart
import com.example.ui.theme.SpaceToneCyanEnd
import com.example.ui.theme.SpaceToneCyanStart
import com.example.ui.theme.SpaceToneIndigoEnd
import com.example.ui.theme.SpaceToneIndigoStart

enum class IslandTone(
  val gradientStart: Color,
  val gradientEnd: Color,
  val badgeTint: Color,
  val softContainer: Color,
  val onSoftContainer: Color,
) {
  SAGE(
    gradientStart = MalamaSageLight,
    gradientEnd = MalamaSageDeep,
    badgeTint = MalamaSagePrimary,
    softContainer = MalamaSageContainer,
    onSoftContainer = MalamaSageOnContainer,
  ),
  PACIFIC(
    gradientStart = MalamaPacificLight,
    gradientEnd = MalamaPacificDeep,
    badgeTint = MalamaPacificSecondary,
    softContainer = MalamaPacificContainer,
    onSoftContainer = MalamaPacificOnContainer,
  ),
  KOA(
    gradientStart = MalamaKoaLight,
    gradientEnd = MalamaKoaDeep,
    badgeTint = MalamaKoaTertiary,
    softContainer = MalamaKoaContainer,
    onSoftContainer = MalamaKoaOnContainer,
  ),
  LEHUA(
    gradientStart = MalamaLehuaLight,
    gradientEnd = MalamaLehuaDeep,
    badgeTint = MalamaLehuaCoral,
    softContainer = MalamaLehuaContainer,
    onSoftContainer = MalamaLehuaOnContainer,
  );

  @Composable
  fun resolvedGradient(): Pair<Color, Color> {
    if (!LocalIsDarkThemePosture.current) return gradientStart to gradientEnd
    return when (this) {
      SAGE -> SpaceToneCyanStart to SpaceToneCyanEnd
      PACIFIC -> SpaceToneCobaltStart to SpaceToneCobaltEnd
      KOA -> SpaceToneIndigoStart to SpaceToneIndigoEnd
      LEHUA -> SpaceToneCrimsonStart to SpaceToneCrimsonEnd
    }
  }

  @Composable
  fun resolvedBadgeTint(): Color {
    if (!LocalIsDarkThemePosture.current) return badgeTint
    return when (this) {
      SAGE -> SpaceStarlightCyan
      PACIFIC -> SpaceOrbitalCobalt
      KOA -> SpaceIonIndigo
      LEHUA -> SpaceAlertCrimson
    }
  }

  @Composable
  fun resolvedSoftContainer(): Color {
    if (!LocalIsDarkThemePosture.current) return softContainer
    return when (this) {
      SAGE -> SpaceCyanContainer
      PACIFIC -> SpaceCobaltContainer
      KOA -> SpaceIndigoContainer
      LEHUA -> SpaceAlertContainer
    }
  }

  @Composable
  fun resolvedOnSoftContainer(): Color {
    if (!LocalIsDarkThemePosture.current) return onSoftContainer
    return when (this) {
      SAGE -> SpaceCyanOnContainer
      PACIFIC -> SpaceCobaltOnContainer
      KOA -> SpaceIndigoOnContainer
      LEHUA -> SpaceAlertOnContainer
    }
  }
}

@Composable
fun MalamaEmblemBadge(
  modifier: Modifier = Modifier,
  size: Dp = 68.dp,
) {
  val isDark = LocalIsDarkThemePosture.current
  Surface(
    shape = CircleShape,
    color = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color(0xFFFAF6EE),
    border = BorderStroke(
      width = if (isDark) 1.5.dp else 1.5.dp,
      color = if (isDark) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
    ),
    shadowElevation = 2.dp,
    modifier = modifier.size(size),
  ) {
    AsyncImage(
      model = R.drawable.veriscope_malama_emblem,
      contentDescription = "AlohaIsaiah (AI) Mālama Hawaiʻi Community Planet Emblem",
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .clip(CircleShape),
    )
  }
}

@Composable
fun MalamaBrandHeader(
  modifier: Modifier = Modifier,
  title: String = "ALOHAISAIAH (AI)",
  subtitle: String = "Mālama Hawaiʻi Island · Planetary Mission Control",
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    MalamaEmblemBadge(size = 66.dp)
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun MalamaMountainWaveHeroCard(
  title: String,
  leadLine: String,
  description: String,
  ctaLabel: String,
  onCtaClick: () -> Unit,
  modifier: Modifier = Modifier,
  ctaTestTag: String = "malama_hero_cta_button",
) {
  val isSpaceDark = LocalIsSpaceForceTheme.current || LocalIsDarkThemePosture.current
  val cardShape = RoundedCornerShape(if (isSpaceDark) 18.dp else 20.dp)
  Surface(
    shape = cardShape,
    shadowElevation = 3.dp,
    border = BorderStroke(
      1.dp,
      if (isSpaceDark) SpaceOrbitalCobalt.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    ),
    modifier = modifier.fillMaxWidth(),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 178.dp)
        .background(
          if (isSpaceDark) {
            Brush.horizontalGradient(
              colors = listOf(SpaceHeroVoidStart, SpaceHeroCobaltMid, SpaceHeroNebulaGlow),
            )
          } else {
            Brush.horizontalGradient(
              colors = listOf(MalamaHeroOceanDeep, MalamaHeroForestMid),
            )
          },
        ),
    ) {
      // Right-hand illustrated volcanic horizon / Space Force orbital sweep
      Canvas(
        modifier = Modifier
          .matchParentSize(),
      ) {
        val w = size.width
        val h = size.height
        val rightEdgeStart = w * 0.54f

        if (isSpaceDark) {
          // Orbital starlight nebula glow + planetary trajectory arcs + starfield
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                SpaceHeroHorizonCyan.copy(alpha = 0.22f),
                SpaceOrbitalCobalt.copy(alpha = 0.14f),
                Color.Transparent,
              ),
              center = Offset(w * 0.86f, h * 0.28f),
              radius = h * 0.92f,
            ),
            radius = h * 0.92f,
            center = Offset(w * 0.86f, h * 0.28f),
          )
          // Precision concentric orbital rings
          drawCircle(
            color = SpaceHeroHorizonCyan.copy(alpha = 0.28f),
            radius = h * 0.72f,
            center = Offset(w * 0.88f, h * 0.46f),
            style = Stroke(width = 1.6f),
          )
          drawCircle(
            color = SpaceOrbitalCobalt.copy(alpha = 0.34f),
            radius = h * 1.02f,
            center = Offset(w * 0.92f, h * 0.54f),
            style = Stroke(width = 1.2f),
          )
          // Subtle deep-space starlight nodes
          val stars = listOf(
            Offset(w * 0.66f, h * 0.16f) to 2.2f,
            Offset(w * 0.74f, h * 0.22f) to 1.6f,
            Offset(w * 0.82f, h * 0.12f) to 2.5f,
            Offset(w * 0.91f, h * 0.20f) to 1.8f,
            Offset(w * 0.70f, h * 0.38f) to 1.5f,
            Offset(w * 0.95f, h * 0.34f) to 2.1f,
          )
          stars.forEach { (pos, rad) ->
            drawCircle(color = SpaceHeroHorizonCyan.copy(alpha = 0.75f), radius = rad, center = pos)
          }
          // Midnight orbital volcanic silhouette
          val mountainBack = Path().apply {
            moveTo(w * 0.56f, h)
            lineTo(w * 0.75f, h * 0.40f)
            lineTo(w * 0.84f, h * 0.36f)
            lineTo(w, h * 0.62f)
            lineTo(w, h)
            close()
          }
          drawPath(mountainBack, color = SpaceHeroRidgeDark.copy(alpha = 0.92f))

          val mountainRidge = Path().apply {
            moveTo(w * 0.64f, h)
            lineTo(w * 0.81f, h * 0.41f)
            lineTo(w * 0.90f, h * 0.56f)
            lineTo(w, h * 0.74f)
            lineTo(w, h)
            close()
          }
          drawPath(mountainRidge, color = SpaceHeroRidgeAccent.copy(alpha = 0.48f))

          // Glowing Starlight Cyan horizon vector
          val horizonArc = Path().apply {
            moveTo(w * 0.54f, h * 0.84f)
            cubicTo(w * 0.68f, h * 0.72f, w * 0.82f, h * 0.78f, w, h * 0.60f)
          }
          drawPath(
            path = horizonArc,
            color = SpaceHeroHorizonCyan.copy(alpha = 0.82f),
            style = Stroke(width = 2.8f, cap = StrokeCap.Round),
          )
          // Left readability scrim
          drawRect(
            brush = Brush.horizontalGradient(
              colorStops = arrayOf(
                0.0f to SpaceHeroVoidStart.copy(alpha = 0.88f),
                0.58f to SpaceHeroCobaltMid.copy(alpha = 0.62f),
                0.80f to Color.Transparent,
              ),
            ),
          )
        } else {
          // Soft curved pale sea-sky sweep on right
          val skyPath = Path().apply {
            moveTo(w * 0.66f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            lineTo(w * 0.56f, h)
            cubicTo(w * 0.64f, h * 0.72f, w * 0.62f, h * 0.28f, w * 0.66f, 0f)
            close()
          }
          drawPath(skyPath, color = MalamaHeroSkySoft)

          val rimPath = Path().apply {
            moveTo(w * 0.645f, 0f)
            cubicTo(w * 0.58f, h * 0.30f, w * 0.62f, h * 0.72f, w * 0.54f, h)
            lineTo(w * 0.58f, h)
            cubicTo(w * 0.65f, h * 0.72f, w * 0.63f, h * 0.28f, w * 0.68f, 0f)
            close()
          }
          drawPath(rimPath, color = Color(0xFF7CA47F).copy(alpha = 0.62f))

          val mountainBack = Path().apply {
            moveTo(w * 0.58f, h * 0.68f)
            lineTo(w * 0.76f, h * 0.26f)
            lineTo(w * 0.85f, h * 0.24f)
            lineTo(w, h * 0.54f)
            lineTo(w, h * 0.74f)
            lineTo(w * 0.58f, h * 0.74f)
            close()
          }
          drawPath(mountainBack, color = MalamaHeroMountainLight)

          val mountainRidge = Path().apply {
            moveTo(w * 0.64f, h * 0.68f)
            lineTo(w * 0.81f, h * 0.27f)
            lineTo(w * 0.88f, h * 0.44f)
            lineTo(w * 0.96f, h * 0.64f)
            lineTo(w * 0.64f, h * 0.68f)
            close()
          }
          drawPath(mountainRidge, color = MalamaHeroMountainShadow.copy(alpha = 0.82f))

          val deepWave = Path().apply {
            moveTo(rightEdgeStart, h * 0.74f)
            cubicTo(w * 0.68f, h * 0.64f, w * 0.76f, h * 0.80f, w * 0.84f, h * 0.68f)
            cubicTo(w * 0.90f, h * 0.56f, w * 0.96f, h * 0.60f, w, h * 0.70f)
            lineTo(w, h)
            lineTo(w * 0.52f, h)
            close()
          }
          drawPath(deepWave, color = MalamaHeroWaveDeep)

          val curlWave = Path().apply {
            moveTo(w * 0.58f, h)
            cubicTo(w * 0.72f, h * 0.74f, w * 0.84f, h * 0.90f, w * 0.89f, h * 0.66f)
            cubicTo(w * 0.92f, h * 0.53f, w * 0.84f, h * 0.52f, w * 0.83f, h * 0.61f)
            cubicTo(w * 0.88f, h * 0.57f, w * 0.96f, h * 0.65f, w, h * 0.82f)
            lineTo(w, h)
            close()
          }
          drawPath(curlWave, color = MalamaHeroWaveMid)

          val foamLine = Path().apply {
            moveTo(w * 0.62f, h * 0.78f)
            cubicTo(w * 0.74f, h * 0.70f, w * 0.82f, h * 0.82f, w * 0.88f, h * 0.64f)
            cubicTo(w * 0.91f, h * 0.56f, w * 0.85f, h * 0.54f, w * 0.84f, h * 0.60f)
          }
          drawPath(
            path = foamLine,
            color = MalamaHeroWaveFoam,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round),
          )

          drawRect(
            brush = Brush.horizontalGradient(
              colorStops = arrayOf(
                0.0f to MalamaHeroOceanDeep.copy(alpha = 0.82f),
                0.55f to MalamaHeroForestMid.copy(alpha = 0.65f),
                0.74f to Color.Transparent,
              ),
            ),
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth(0.76f)
          .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Text(
          text = leadLine,
          style = MaterialTheme.typography.labelLarge,
          color = if (isSpaceDark) SpaceHeroHorizonCyan else Color(0xFFEAF6F1),
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = if (isSpaceDark) Color(0xFFC8DCFA) else Color(0xFFD7EBE5),
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (isSpaceDark) SpaceOrbitalCobalt.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
          border = BorderStroke(
            1.dp,
            if (isSpaceDark) SpaceHeroHorizonCyan.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.58f),
          ),
          modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onCtaClick)
            .testTag(ctaTestTag),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            Text(
              text = ctaLabel,
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun MalamaSubScreenHeroHeader(
  eyebrow: String,
  title: String,
  subtitle: String,
  icon: ImageVector,
  tone: IslandTone,
  modifier: Modifier = Modifier,
  activeRole: IslandRole? = null,
  trailingContent: (@Composable () -> Unit)? = null,
) {
  val (gradStart, gradEnd) = tone.resolvedGradient()
  val resolvedAccent = tone.resolvedBadgeTint()
  val isDark = LocalIsDarkThemePosture.current
  Surface(
    shape = RoundedCornerShape(if (isDark) 16.dp else 20.dp),
    shadowElevation = 2.dp,
    border = if (isDark) BorderStroke(1.dp, resolvedAccent.copy(alpha = 0.45f)) else null,
    modifier = modifier.fillMaxWidth(),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(gradStart, gradEnd),
          ),
        ),
    ) {
      Canvas(modifier = Modifier.matchParentSize()) {
        val w = size.width
        val h = size.height
        if (isDark) {
          drawCircle(
            color = resolvedAccent.copy(alpha = 0.16f),
            radius = h * 0.92f,
            center = Offset(w * 0.92f, h * 0.18f),
            style = Stroke(width = 1.6f),
          )
          drawCircle(
            color = resolvedAccent.copy(alpha = 0.08f),
            radius = h * 0.62f,
            center = Offset(w * 0.86f, h * 0.85f),
          )
        } else {
          drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = h * 0.95f,
            center = Offset(w * 0.92f, h * 0.15f),
          )
          drawCircle(
            color = Color.White.copy(alpha = 0.07f),
            radius = h * 0.62f,
            center = Offset(w * 0.84f, h * 0.88f),
          )
        }
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = if (isDark) resolvedAccent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, if (isDark) resolvedAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.32f)),
          modifier = Modifier.size(46.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint = if (isDark) resolvedAccent else Color.White,
              modifier = Modifier.size(24.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = eyebrow.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = if (isDark) SpaceStarlightCyan else Color.White.copy(alpha = 0.86f),
              letterSpacing = 0.9.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (activeRole != null) {
              ActiveRoleBadgePill(
                role = activeRole,
                onDarkBanner = true,
              )
            }
          }
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (trailingContent != null) {
          trailingContent()
        }
      }
    }
  }
}

@Composable
fun IslandSignatureTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  tone: IslandTone,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTagName: String = "",
) {
  val isDark = LocalIsDarkThemePosture.current
  val (gradStart, gradEnd) = tone.resolvedGradient()
  val resolvedAccent = tone.resolvedBadgeTint()
  val shape = RoundedCornerShape(if (isDark) 14.dp else 16.dp)
  Surface(
    shape = shape,
    shadowElevation = 2.dp,
    border = if (isDark) BorderStroke(1.dp, resolvedAccent.copy(alpha = 0.45f)) else null,
    modifier = modifier
      .heightIn(min = 82.dp)
      .clip(shape)
      .clickable(onClick = onClick)
      .let { if (testTagName.isNotEmpty()) it.testTag(testTagName) else it },
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(gradStart, gradEnd),
          ),
        )
        .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Surface(
          shape = CircleShape,
          color = if (isDark) resolvedAccent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.22f),
          border = BorderStroke(1.dp, if (isDark) resolvedAccent.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.30f)),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint = if (isDark) resolvedAccent else Color.White,
              modifier = Modifier.size(21.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.88f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun EditorialSectionEyebrow(
  title: String,
  modifier: Modifier = Modifier,
) {
  Text(
    text = title.uppercase(),
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.8.sp,
    color = if (LocalIsDarkThemePosture.current) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
    modifier = modifier.padding(top = 6.dp, bottom = 2.dp),
  )
}

@Composable
fun EditorialActionRowCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  tone: IslandTone,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  actionButtonLabel: String? = null,
  testTagName: String = "",
) {
  val softContainer = tone.resolvedSoftContainer()
  val onSoftContainer = tone.resolvedOnSoftContainer()
  val badgeTint = tone.resolvedBadgeTint()
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .let { if (testTagName.isNotEmpty()) it.testTag(testTagName) else it },
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = softContainer,
        border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.35f)),
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = onSoftContainer,
            modifier = Modifier.size(23.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (actionButtonLabel != null) {
        OutlinedButton(
          onClick = onClick,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.heightIn(min = 44.dp),
        ) {
          Text(
            text = actionButtonLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      } else {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = "Open $title",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

@Composable
fun MalamaSurfaceCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      content = content,
    )
  }
}
