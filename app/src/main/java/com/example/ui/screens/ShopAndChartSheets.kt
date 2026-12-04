package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.FishCatalog
import com.example.domain.model.BaitType
import com.example.domain.model.PlayerProgress
import com.example.domain.model.SeaZone
import com.example.ui.theme.DeepOceanBg
import com.example.ui.theme.DeepOceanSurface
import com.example.ui.theme.DeepOceanSurfaceVariant
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MonoHudStyle
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SeafoamTeal
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.WarmCream
import com.example.ui.theme.WarmGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopModalSheet(
  progress: PlayerProgress,
  onDismiss: () -> Unit,
  onUpgradeRod: () -> Unit,
  onUpgradeLine: () -> Unit,
  onUpgradeBoat: () -> Unit,
  onExpandAquarium: () -> Unit,
  onBuyBait: (BaitType) -> Unit,
  onSelectBait: (BaitType) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableIntStateOf(0) }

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
          Text(
            text = "Harbor Outfitter",
            style = MaterialTheme.typography.headlineMedium,
            color = WarmCream,
          )
          Text(
            text = "Upgrade gear for deeper waters and rarer catches",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate,
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = DeepOceanSurfaceVariant,
          border = BorderStroke(1.dp, GlassBorder),
        ) {
          Text(
            text = "${progress.coins} Coins",
            style = MonoHudStyle,
            color = WarmGold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      TabRow(
        selectedTabIndex = selectedTab,
        containerColor = Color.Transparent,
        contentColor = SunsetAmber,
        indicator = { tabPositions ->
          TabRowDefaults.SecondaryIndicator(
            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
            color = SunsetAmber,
          )
        },
      ) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text("Gear & Vessel", style = MaterialTheme.typography.labelLarge) },
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text("Baits & Lures", style = MaterialTheme.typography.labelLarge) },
        )
      }

      Spacer(Modifier.height(14.dp))

      if (selectedTab == 0) {
        val currentRod = FishCatalog.rodTier(progress.rodLevel)
        val nextRod = FishCatalog.nextRodTier(progress.rodLevel)
        val currentLine = FishCatalog.lineTier(progress.lineLevel)
        val nextLine = FishCatalog.nextLineTier(progress.lineLevel)
        val currentBoat = FishCatalog.boatTier(progress.boatLevel)
        val nextBoat = FishCatalog.nextBoatTier(progress.boatLevel)
        val tankCost = FishCatalog.aquariumExpandCost(progress.aquariumCapacity)

        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(12.dp),
          contentPadding = PaddingValues(bottom = 32.dp),
        ) {
          item {
            UpgradeCard(
              icon = Icons.Rounded.Phishing,
              title = currentRod.name,
              levelLabel = "Rod Lv.${currentRod.level}/6",
              statLine = "Max Depth ${currentRod.maxDepthM.toInt()}m • Control ${(currentRod.tensionControl * 100).toInt()}%",
              nextLine = nextRod?.let { "Next: ${it.name} (${it.maxDepthM.toInt()}m)" },
              cost = nextRod?.upgradeCost,
              canAfford = nextRod != null && progress.coins >= nextRod.upgradeCost,
              buttonTag = "upgrade_rod_button",
              onClick = onUpgradeRod,
            )
          }
          item {
            UpgradeCard(
              icon = Icons.Rounded.Anchor,
              title = currentLine.name,
              levelLabel = "Line Lv.${currentLine.level}/6",
              statLine = "Durability ${currentLine.maxDurability.toInt()} • Reel Speed ${(currentLine.reelSpeed * 100).toInt()}%",
              nextLine = nextLine?.let { "Next: ${it.name} (${it.maxDurability.toInt()} dur)" },
              cost = nextLine?.upgradeCost,
              canAfford = nextLine != null && progress.coins >= nextLine.upgradeCost,
              buttonTag = "upgrade_line_button",
              onClick = onUpgradeLine,
            )
          }
          item {
            UpgradeCard(
              icon = Icons.Rounded.DirectionsBoat,
              title = currentBoat.name,
              levelLabel = "Boat Lv.${currentBoat.level}/4",
              statLine = currentBoat.description,
              nextLine = nextBoat?.let { "Next: ${it.name} — ${it.description}" },
              cost = nextBoat?.upgradeCost,
              canAfford = nextBoat != null && progress.coins >= nextBoat.upgradeCost,
              buttonTag = "upgrade_boat_button",
              onClick = onUpgradeBoat,
            )
          }
          item {
            val isMaxTank = progress.aquariumCapacity >= 22
            UpgradeCard(
              icon = Icons.Rounded.Water,
              title = "Aquarium Expansion",
              levelLabel = "Capacity ${progress.aquariumCapacity}/22",
              statLine = "Display more fish to earn higher passive income",
              nextLine = if (isMaxTank) null else "Next: +4 Aquarium Slots",
              cost = if (isMaxTank) null else tankCost,
              canAfford = !isMaxTank && progress.coins >= tankCost,
              buttonTag = "expand_aquarium_button",
              onClick = onExpandAquarium,
            )
          }
        }
      } else {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(12.dp),
          contentPadding = PaddingValues(bottom = 32.dp),
        ) {
          items(BaitType.entries) { bait ->
            val count = progress.baitCount(bait)
            val isSelected = progress.selectedBait == bait
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = DeepOceanSurfaceVariant,
              border =
                BorderStroke(
                  width = if (isSelected) 1.5.dp else 1.dp,
                  color = if (isSelected) SunsetAmber else GlassBorder,
                ),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(44.dp)
                      .clip(CircleShape)
                      .background(bait.tint.copy(alpha = 0.2f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(bait.tint))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(bait.displayName, style = MaterialTheme.typography.titleMedium, color = WarmCream)
                    Spacer(Modifier.width(8.dp))
                    Text(
                      text = "x$count",
                      style = MonoHudStyle,
                      color = if (count > 0) SeafoamTeal else SunsetCoral,
                    )
                  }
                  Text(bait.description, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                  Spacer(Modifier.height(8.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                      onClick = { onSelectBait(bait) },
                      enabled = count > 0 && !isSelected,
                      border = BorderStroke(1.dp, if (isSelected) SunsetAmber else GlassBorder),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                      Text(if (isSelected) "Equipped" else "Equip", color = if (isSelected) SunsetAmber else WarmCream)
                    }
                    Button(
                      onClick = { onBuyBait(bait) },
                      enabled = progress.coins >= bait.packPrice,
                      colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = DeepOceanBg),
                      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                      modifier = Modifier.testTag("buy_bait_${bait.id}"),
                    ) {
                      Text("+${bait.packQuantity} • ${bait.packPrice}c", fontWeight = FontWeight.SemiBold)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun UpgradeCard(
  icon: ImageVector,
  title: String,
  levelLabel: String,
  statLine: String,
  nextLine: String?,
  cost: Long?,
  canAfford: Boolean,
  buttonTag: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = DeepOceanSurfaceVariant,
    border = BorderStroke(1.dp, GlassBorder),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SunsetAmber.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = SunsetAmber)
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(title, style = MaterialTheme.typography.titleMedium, color = WarmCream)
          Spacer(Modifier.width(8.dp))
          Text(levelLabel, style = MaterialTheme.typography.labelSmall, color = SeafoamTeal)
        }
        Spacer(Modifier.height(2.dp))
        Text(statLine, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
        if (nextLine != null) {
          Spacer(Modifier.height(2.dp))
          Text(nextLine, style = MaterialTheme.typography.bodyMedium, color = WarmCream.copy(alpha = 0.85f))
        }
      }
      Spacer(Modifier.width(10.dp))
      if (cost != null) {
        Button(
          onClick = onClick,
          enabled = canAfford,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = SunsetAmber,
              contentColor = DeepOceanBg,
              disabledContainerColor = DeepOceanBg.copy(alpha = 0.5f),
              disabledContentColor = MutedSlate,
            ),
          modifier = Modifier.height(48.dp).testTag(buttonTag),
        ) {
          Text("${cost}c", style = MonoHudStyle)
        }
      } else {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SeafoamTeal.copy(alpha = 0.16f),
        ) {
          Text(
            text = "MAX",
            style = MonoHudStyle,
            color = SeafoamTeal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeaChartModalSheet(
  progress: PlayerProgress,
  onDismiss: () -> Unit,
  onSelectOrUnlockZone: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepOceanSurface,
    contentColor = WarmCream,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Public, contentDescription = null, tint = SunsetAmber)
        Spacer(Modifier.width(10.dp))
        Column {
          Text("Sea Chart", style = MaterialTheme.typography.headlineMedium, color = WarmCream)
          Text(
            "Sail across coastal coves and deep ocean trenches",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate,
          )
        }
      }

      Spacer(Modifier.height(16.dp))

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
      ) {
        items(FishCatalog.zones) { zone ->
          ZoneCard(
            zone = zone,
            isCurrent = progress.currentZoneId == zone.id,
            isUnlocked = zone.id in progress.unlockedZoneIds,
            boatLevel = progress.boatLevel,
            coins = progress.coins,
            onClick = { onSelectOrUnlockZone(zone.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun ZoneCard(
  zone: SeaZone,
  isCurrent: Boolean,
  isUnlocked: Boolean,
  boatLevel: Int,
  coins: Long,
  onClick: () -> Unit,
) {
  val boatReady = boatLevel >= zone.requiredBoatLevel
  val canUnlock = !isUnlocked && boatReady && coins >= zone.unlockCostCoins

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = DeepOceanSurfaceVariant,
    border = BorderStroke(if (isCurrent) 1.5.dp else 1.dp, if (isCurrent) SunsetAmber else GlassBorder),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.horizontalGradient(
              listOf(zone.waterSurfaceColor.copy(alpha = 0.28f), DeepOceanSurfaceVariant)
            )
          )
          .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(zone.name, style = MaterialTheme.typography.titleLarge, color = WarmCream)
          Spacer(Modifier.width(8.dp))
          Text("Max ${zone.maxDepthM.toInt()}m", style = MaterialTheme.typography.labelSmall, color = SeafoamTeal)
        }
        Spacer(Modifier.height(4.dp))
        Text(zone.subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
        if (!isUnlocked && !boatReady) {
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Requires Boat Lv.${zone.requiredBoatLevel}",
            style = MaterialTheme.typography.labelSmall,
            color = SunsetCoral,
          )
        }
      }
      Spacer(Modifier.width(12.dp))
      when {
        isCurrent -> {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Active sea zone", tint = SunsetAmber)
            Spacer(Modifier.width(4.dp))
            Text("Here", style = MaterialTheme.typography.labelLarge, color = SunsetAmber)
          }
        }
        isUnlocked -> {
          Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = SeafoamTeal, contentColor = DeepOceanBg),
            modifier = Modifier.height(48.dp),
          ) {
            Text("Sail", fontWeight = FontWeight.SemiBold)
          }
        }
        else -> {
          Button(
            onClick = onClick,
            enabled = canUnlock,
            colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = DeepOceanBg),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("${zone.unlockCostCoins}c", style = MonoHudStyle)
          }
        }
      }
    }
  }
}
