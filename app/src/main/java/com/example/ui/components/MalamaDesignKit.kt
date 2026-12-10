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
import com.example.ui.theme.MalamaSageContainer
import com.example.ui.theme.MalamaSageDeep
import com.example.ui.theme.MalamaSageLight
import com.example.ui.theme.MalamaSageOnContainer
import com.example.ui.theme.MalamaSagePrimary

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
  ),
}

@Composable
fun MalamaEmblemBadge(
  modifier: Modifier = Modifier,
  size: Dp = 68.dp,
) {
  Surface(
    shape = CircleShape,
    color = Color(0xFFFAF6EE),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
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
  val cardShape = RoundedCornerShape(20.dp)
  Surface(
    shape = cardShape,
    shadowElevation = 3.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 178.dp)
        .background(
          Brush.horizontalGradient(
            colors = listOf(MalamaHeroOceanDeep, MalamaHeroForestMid),
          ),
        ),
    ) {
      // Right-hand illustrated Hawaiian volcanic mountain & curling Pacific wave
      Canvas(
        modifier = Modifier
          .matchParentSize(),
      ) {
        val w = size.width
        val h = size.height
        val rightEdgeStart = w * 0.54f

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

        // Subtle sunlit sage framing ribbon along curve
        val rimPath = Path().apply {
          moveTo(w * 0.645f, 0f)
          cubicTo(w * 0.58f, h * 0.30f, w * 0.62f, h * 0.72f, w * 0.54f, h)
          lineTo(w * 0.58f, h)
          cubicTo(w * 0.65f, h * 0.72f, w * 0.63f, h * 0.28f, w * 0.68f, 0f)
          close()
        }
        drawPath(rimPath, color = Color(0xFF7CA47F).copy(alpha = 0.62f))

        // Mauna / Island mountain silhouette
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

        // Shaded volcanic ridge facets
        val mountainRidge = Path().apply {
          moveTo(w * 0.64f, h * 0.68f)
          lineTo(w * 0.81f, h * 0.27f)
          lineTo(w * 0.88f, h * 0.44f)
          lineTo(w * 0.96f, h * 0.64f)
          lineTo(w * 0.64f, h * 0.68f)
          close()
        }
        drawPath(mountainRidge, color = MalamaHeroMountainShadow.copy(alpha = 0.82f))

        // Deep ocean base layer
        val deepWave = Path().apply {
          moveTo(rightEdgeStart, h * 0.74f)
          cubicTo(w * 0.68f, h * 0.64f, w * 0.76f, h * 0.80f, w * 0.84f, h * 0.68f)
          cubicTo(w * 0.90f, h * 0.56f, w * 0.96f, h * 0.60f, w, h * 0.70f)
          lineTo(w, h)
          lineTo(w * 0.52f, h)
          close()
        }
        drawPath(deepWave, color = MalamaHeroWaveDeep)

        // Mid turquoise curling crest
        val curlWave = Path().apply {
          moveTo(w * 0.58f, h)
          cubicTo(w * 0.72f, h * 0.74f, w * 0.84f, h * 0.90f, w * 0.89f, h * 0.66f)
          cubicTo(w * 0.92f, h * 0.53f, w * 0.84f, h * 0.52f, w * 0.83f, h * 0.61f)
          cubicTo(w * 0.88f, h * 0.57f, w * 0.96f, h * 0.65f, w, h * 0.82f)
          lineTo(w, h)
          close()
        }
        drawPath(curlWave, color = MalamaHeroWaveMid)

        // Bright seafoam crest line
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

        // Left-side subtle readability scrim so white typography stays >= 10:1 crisp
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
          color = Color(0xFFEAF6F1),
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFFD7EBE5),
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color.White.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.58f)),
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
  Surface(
    shape = RoundedCornerShape(20.dp),
    shadowElevation = 2.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(tone.gradientStart, tone.gradientEnd),
          ),
        ),
    ) {
      Canvas(modifier = Modifier.matchParentSize()) {
        val w = size.width
        val h = size.height
        // Subtle organic island contour arcs on the right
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
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
          modifier = Modifier.size(46.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint = Color.White,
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
              color = Color.White.copy(alpha = 0.86f),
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
  val shape = RoundedCornerShape(16.dp)
  Surface(
    shape = shape,
    shadowElevation = 2.dp,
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
            colors = listOf(tone.gradientStart, tone.gradientEnd),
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
          color = Color.White.copy(alpha = 0.22f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint = Color.White,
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
    color = MaterialTheme.colorScheme.onBackground,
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
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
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
        color = tone.softContainer,
        border = BorderStroke(1.dp, tone.badgeTint.copy(alpha = 0.25f)),
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = tone.onSoftContainer,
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
