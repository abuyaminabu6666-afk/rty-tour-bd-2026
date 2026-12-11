package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianSurface

private data class EmberSeed(
  val xFraction: Float,
  val yFraction: Float,
  val radiusPx: Float,
  val alpha: Float,
  val isGold: Boolean,
)

private val EMBER_SEEDS = listOf(
  EmberSeed(0.09f, 0.16f, 4.5f, 0.30f, true),
  EmberSeed(0.24f, 0.48f, 3.5f, 0.22f, false),
  EmberSeed(0.42f, 0.14f, 5.2f, 0.32f, true),
  EmberSeed(0.64f, 0.68f, 4.0f, 0.24f, true),
  EmberSeed(0.79f, 0.30f, 3.8f, 0.24f, false),
  EmberSeed(0.91f, 0.58f, 4.8f, 0.28f, true),
  EmberSeed(0.32f, 0.84f, 3.6f, 0.22f, true),
  EmberSeed(0.56f, 0.40f, 4.2f, 0.22f, false),
  EmberSeed(0.15f, 0.72f, 3.2f, 0.20f, false),
  EmberSeed(0.84f, 0.86f, 4.4f, 0.26f, true),
)

@Composable
fun gamingGlassCardColors(elevated: Boolean = false): CardColors =
  CardDefaults.cardColors(
    containerColor = (if (elevated) ObsidianCardElevated else ObsidianSurface).copy(alpha = 0.84f),
  )

fun gamingAccentBorder(
  primaryColor: Color = BlazeAmber,
  secondaryColor: Color = ElectricCyan,
): BorderStroke =
  BorderStroke(
    width = 1.2.dp,
    brush = Brush.linearGradient(
      colors = listOf(
        primaryColor.copy(alpha = 0.78f),
        secondaryColor.copy(alpha = 0.45f),
        BlazeGold.copy(alpha = 0.65f),
      )
    ),
  )

@Composable
fun ArenaBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
  ) {
    // Full-screen Free Fire Battle Royale Bermuda night drop artwork (nodpi optimized, 0% animation overhead)
    Image(
      painter = painterResource(id = R.drawable.img_ff_battle_backdrop),
      contentDescription = null,
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop,
      alpha = 0.44f,
    )

    // Cached static Free Fire Obsidian, Blaze Amber & Tactical HUD overlay (zero per-frame recomposition)
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .drawWithCache {
          val bgGradient = Brush.verticalGradient(
            colors = listOf(
              ObsidianBg.copy(alpha = 0.46f),
              ObsidianBg.copy(alpha = 0.74f),
              ObsidianBg.copy(alpha = 0.90f),
            )
          )
          val amberCenter = Offset(size.width * 0.86f, size.height * 0.14f)
          val amberRadius = (size.width * 0.82f).coerceAtLeast(1f)
          val amberGlow = Brush.radialGradient(
            colors = listOf(BlazeAmber.copy(alpha = 0.22f), Color.Transparent),
            center = amberCenter,
            radius = amberRadius,
          )
          val cyanCenter = Offset(size.width * 0.14f, size.height * 0.82f)
          val cyanRadius = (size.width * 0.72f).coerceAtLeast(1f)
          val cyanGlow = Brush.radialGradient(
            colors = listOf(ElectricCyan.copy(alpha = 0.16f), Color.Transparent),
            center = cyanCenter,
            radius = cyanRadius,
          )

          // Tactical diagonal scanlines & HUD corner framing cached into Path/offsets
          val bracketLen = 28.dp.toPx()
          val inset = 14.dp.toPx()
          val hudPath = Path().apply {
            // Top-left corner HUD bracket
            moveTo(inset, inset + bracketLen)
            lineTo(inset, inset)
            lineTo(inset + bracketLen, inset)
            // Top-right corner HUD bracket
            moveTo(size.width - inset - bracketLen, inset)
            lineTo(size.width - inset, inset)
            lineTo(size.width - inset, inset + bracketLen)
            // Bottom-left corner HUD bracket
            moveTo(inset, size.height - inset - bracketLen)
            lineTo(inset, size.height - inset)
            lineTo(inset + bracketLen, size.height - inset)
            // Bottom-right corner HUD bracket
            moveTo(size.width - inset - bracketLen, size.height - inset)
            lineTo(size.width - inset, size.height - inset)
            lineTo(size.width - inset, size.height - inset - bracketLen)
          }
          val gridStep = 64.dp.toPx()
          val hudStroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)

          onDrawBehind {
            drawRect(brush = bgGradient)
            drawCircle(brush = amberGlow, center = amberCenter, radius = amberRadius)
            drawCircle(brush = cyanGlow, center = cyanCenter, radius = cyanRadius)

            // Subtle tactical HUD grid lines
            var y = gridStep
            while (y < size.height) {
              drawLine(
                color = ElectricCyan.copy(alpha = 0.035f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
              )
              y += gridStep
            }
            var x = gridStep
            while (x < size.width) {
              drawLine(
                color = BlazeAmber.copy(alpha = 0.03f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f,
              )
              x += gridStep
            }

            drawPath(
              path = hudPath,
              color = BlazeGold.copy(alpha = 0.22f),
              style = hudStroke,
            )

            EMBER_SEEDS.forEach { seed ->
              drawCircle(
                color = (if (seed.isGold) BlazeGold else ElectricCyan).copy(alpha = seed.alpha),
                radius = seed.radiusPx,
                center = Offset(size.width * seed.xFraction, size.height * seed.yFraction),
              )
            }
          }
        }
    )

    content()
  }
}

@Composable
fun GamingHeroBanner(
  @DrawableRes drawableResId: Int,
  badgeText: String,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  accentColor: Color = BlazeAmber,
  secondaryColor: Color = ElectricCyan,
  trailingBadge: (@Composable () -> Unit)? = null,
  bottomContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = ObsidianSurface.copy(alpha = 0.90f),
    border = gamingAccentBorder(primaryColor = accentColor, secondaryColor = secondaryColor),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
    ) {
      Image(
        painter = painterResource(id = drawableResId),
        contentDescription = title,
        modifier = Modifier.matchParentSize(),
        contentScale = ContentScale.Crop,
        alpha = 0.72f,
      )
      Spacer(
        modifier = Modifier
          .matchParentSize()
          .drawWithCache {
            val scrim = Brush.horizontalGradient(
              colors = listOf(
                ObsidianBg.copy(alpha = 0.92f),
                ObsidianBg.copy(alpha = 0.70f),
                ObsidianBg.copy(alpha = 0.42f),
              )
            )
            val cornerLen = 16.dp.toPx()
            val inset = 10.dp.toPx()
            val brackets = Path().apply {
              moveTo(inset, inset + cornerLen)
              lineTo(inset, inset)
              lineTo(inset + cornerLen, inset)
              moveTo(size.width - inset - cornerLen, size.height - inset)
              lineTo(size.width - inset, size.height - inset)
              lineTo(size.width - inset, size.height - inset - cornerLen)
            }
            val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            onDrawBehind {
              drawRect(brush = scrim)
              drawPath(path = brackets, color = accentColor.copy(alpha = 0.65f), style = stroke)
            }
          }
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = accentColor.copy(alpha = 0.22f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
          ) {
            Text(
              text = badgeText,
              style = MaterialTheme.typography.labelMedium,
              color = BlazeGold,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          if (trailingBadge != null) {
            trailingBadge()
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFDCE6F5),
          )
        }

        if (bottomContent != null) {
          bottomContent()
        }
      }
    }
  }
}

@Composable
fun GamingHudSectionHeader(
  title: String,
  subtitle: String? = null,
  accentColor: Color = BlazeAmber,
  modifier: Modifier = Modifier,
  trailing: (@Composable RowScope.() -> Unit)? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .width(4.dp)
          .height(if (subtitle != null) 34.dp else 22.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(accentColor, BlazeGold)
            )
          )
      )
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    if (trailing != null) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = trailing,
      )
    }
  }
}
