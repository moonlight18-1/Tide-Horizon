package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.FishCatalog
import com.example.domain.model.AquariumFishItem
import com.example.domain.model.CaughtRecord
import com.example.domain.model.PlayerProgress
import com.example.ui.components.FishPreviewCanvas
import com.example.ui.components.drawStyledFish
import com.example.ui.theme.DeepOceanBg
import com.example.ui.theme.DeepOceanSurface
import com.example.ui.theme.DeepOceanSurfaceVariant
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MonoHudStyle
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SeafoamTeal
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.WarmCream
import com.example.ui.theme.WarmGold
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AquariumModalSheet(
  progress: PlayerProgress,
  aquariumFish: List<AquariumFishItem>,
  pendingCoins: Long,
  coinsPerMin: Int,
  onDismiss: () -> Unit,
  onCollectCoins: () -> Unit,
  onSellSpecimen: (AquariumFishItem) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var tankTime by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(Unit) {
    var lastNs = 0L
    while (true) {
      withFrameNanos { ns ->
        if (lastNs != 0L) {
          tankTime += ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
        }
        lastNs = ns
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepOceanSurface,
    contentColor = WarmCream,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Horizon Aquarium", style = MaterialTheme.typography.headlineMedium, color = WarmCream)
          Text(
            text = "Specimens: ${aquariumFish.size} / ${progress.aquariumCapacity} • +$coinsPerMin Coins/min",
            style = MaterialTheme.typography.bodyMedium,
            color = SeafoamTeal,
          )
        }
        Button(
          onClick = onCollectCoins,
          enabled = pendingCoins > 0L,
          colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = DeepOceanBg),
          modifier = Modifier.height(48.dp).testTag("collect_aquarium_coins_button"),
        ) {
          Text(if (pendingCoins > 0L) "Collect +$pendingCoins" else "0 Waiting", style = MonoHudStyle)
        }
      }

      Spacer(Modifier.height(14.dp))

      // Live Animated Glass Tank
      Surface(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.5.dp, SeafoamTeal.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().height(180.dp),
      ) {
        Box {
          Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(
              brush =
                Brush.verticalGradient(
                  listOf(Color(0xFF14425E), Color(0xFF0A243B), Color(0xFF041221))
                )
            )
            // Soft caustic light beams
            for (i in 0..3) {
              val bx = w * (0.2f + i * 0.22f) + sin(tankTime + i) * 14f
              drawLine(
                color = Color(0xFF8ECAE6).copy(alpha = 0.08f),
                start = Offset(bx, 0f),
                end = Offset(bx + 24f, h),
                strokeWidth = 28.dp.toPx(),
              )
            }
            // Sand bed
            drawRect(
              color = Color(0xFF1C2D42),
              topLeft = Offset(0f, h - 18.dp.toPx()),
              size = androidx.compose.ui.geometry.Size(w, 18.dp.toPx()),
            )
            // Rising bubbles
            for (b in 0..8) {
              val bx = ((b * 0.11f + 0.06f) * w)
              val by = h - (((tankTime * (22f + b * 4f) + b * 31f) % (h - 20f)))
              drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = (2f + (b % 3)).dp.toPx(),
                center = Offset(bx, by),
              )
            }
            // Swimming resident fish
            aquariumFish.forEachIndexed { idx, item ->
              val species = FishCatalog.findSpecies(item.speciesId) ?: return@forEachIndexed
              val speed = 0.07f + (idx % 4) * 0.025f
              val cycle = (tankTime * speed + idx * 0.23f) % 2f
              val movingRight = cycle < 1f
              val xNorm = if (movingRight) cycle else 2f - cycle
              val yNorm = 0.22f + ((idx * 0.17f) % 0.58f)
              val bob = sin(tankTime * 2f + idx) * 6.dp.toPx()
              drawStyledFish(
                species = species,
                center = Offset(w * (0.1f + xNorm * 0.8f), h * yNorm + bob),
                lengthPx = 36.dp.toPx(),
                facingRight = movingRight,
                swimPhase = tankTime * 6.5f + idx,
              )
            }
          }

          if (aquariumFish.isEmpty()) {
            Column(
              modifier = Modifier.align(Alignment.Center).padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(Icons.Rounded.Water, contentDescription = null, tint = SeafoamTeal.copy(alpha = 0.7f))
              Spacer(Modifier.height(6.dp))
              Text(
                text = "Your tank is tranquil and empty",
                style = MaterialTheme.typography.titleMedium,
                color = WarmCream,
              )
              Text(
                text = "Catch fish and tap Keep to earn passive coins",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
      ) {
        items(aquariumFish, key = { it.id }) { item ->
          val sp = FishCatalog.findSpecies(item.speciesId) ?: return@items
          val sellVal = (sp.baseCoins * 0.85f).roundToInt().coerceAtLeast(10)
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = DeepOceanSurfaceVariant,
            border = BorderStroke(1.dp, GlassBorder),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FishPreviewCanvas(species = sp, modifier = Modifier.size(56.dp))
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(sp.name, style = MaterialTheme.typography.titleMedium, color = WarmCream)
                Text(
                  text = "${item.weightKg} kg • +${item.coinsPerMinute} Coins/min",
                  style = MaterialTheme.typography.labelSmall,
                  color = SeafoamTeal,
                )
              }
              OutlinedButton(
                onClick = { onSellSpecimen(item) },
                border = BorderStroke(1.dp, SunsetAmber.copy(alpha = 0.5f)),
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.Rounded.Sell, contentDescription = null, tint = SunsetAmber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("${sellVal}c", style = MonoHudStyle, color = SunsetAmber)
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalModalSheet(
  caughtRecords: Map<String, CaughtRecord>,
  totalCaughtCount: Int,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val totalSpecies = FishCatalog.species.size
  val discovered = caughtRecords.size

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepOceanSurface,
    contentColor = WarmCream,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = SunsetAmber)
          Spacer(Modifier.width(10.dp))
          Column {
            Text("Angler's Journal", style = MaterialTheme.typography.headlineMedium, color = WarmCream)
            Text(
              text = "$discovered / $totalSpecies Species Discovered • $totalCaughtCount Total Catches",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedSlate,
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
      ) {
        items(FishCatalog.species, key = { it.id }) { sp ->
          val record = caughtRecords[sp.id]
          val unlocked = record != null
          val zone = FishCatalog.findZone(sp.zoneId)

          Surface(
            shape = MaterialTheme.shapes.medium,
            color = DeepOceanSurfaceVariant,
            border =
              BorderStroke(
                width = 1.dp,
                color = if (unlocked) sp.rarity.badgeColor.copy(alpha = 0.5f) else GlassBorder,
              ),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepOceanBg.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
              ) {
                FishPreviewCanvas(
                  species = sp,
                  modifier = Modifier.size(64.dp),
                  silhouetteOnly = !unlocked,
                )
              }
              Spacer(Modifier.height(8.dp))
              Text(
                text = if (unlocked) sp.name else "Undiscovered",
                style = MaterialTheme.typography.titleMedium,
                color = if (unlocked) WarmCream else MutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = sp.rarity.label,
                  style = MaterialTheme.typography.labelSmall,
                  color = sp.rarity.badgeColor,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = "• ${sp.timePreference.label}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MutedSlate,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(Modifier.height(4.dp))
              Text(
                text = if (record != null) "Best: ${record.bestWeightKg} kg (${record.catchCount}x)" else zone.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (unlocked) SeafoamTeal else MutedSlate.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
