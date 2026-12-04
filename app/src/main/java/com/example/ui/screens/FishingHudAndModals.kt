package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.catalog.FishCatalog
import com.example.domain.model.ActiveCatch
import com.example.domain.model.DayPhase
import com.example.ui.components.FishPreviewCanvas
import com.example.ui.simulation.DayNightInterpolator
import com.example.ui.simulation.FishingPhase
import com.example.ui.simulation.formatTimeClock
import com.example.ui.theme.DeepOceanBg
import com.example.ui.theme.DeepOceanSurface
import com.example.ui.theme.DeepOceanSurfaceVariant
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoHudStyle
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SeafoamTeal
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.TensionDanger
import com.example.ui.theme.WarmCream
import com.example.ui.theme.WarmGold
import com.example.ui.viewmodel.ActiveModal
import com.example.ui.viewmodel.GameUiState

@Composable
fun FishingHudOverlay(
  uiState: GameUiState,
  onAdvanceTime: () -> Unit,
  onOpenModal: (ActiveModal) -> Unit,
  onCastStart: () -> Unit,
  onCastRelease: () -> Unit,
  onHookTap: () -> Unit,
  onReelHeld: (Boolean) -> Unit,
  onCancelLine: () -> Unit,
  onDismissBanner: () -> Unit,
  onResetLineSnap: () -> Unit,
  onSellCatch: () -> Unit,
  onKeepCatch: () -> Unit,
  onReleaseCatch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val progress = uiState.progress
  val sim = uiState.sim
  val zone = FishCatalog.findZone(progress.currentZoneId)
  val dayPhase = DayNightInterpolator.phaseFor(progress.dayTimeProgress)

  Box(modifier = modifier.fillMaxSize()) {
    // TOP HUD
    Column(
      modifier =
        Modifier.align(Alignment.TopCenter)
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Coins & Zone Pill
        Surface(
          shape = RoundedCornerShape(50),
          color = GlassSurface,
          border = BorderStroke(1.dp, GlassBorder),
          modifier =
            Modifier.clickable { onOpenModal(ActiveModal.SEA_CHART) }
              .minimumInteractiveComponentSize()
              .testTag("zone_header_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(text = "${progress.coins}", style = MonoHudStyle, color = WarmGold)
            Text(text = " c", style = MaterialTheme.typography.labelSmall, color = WarmGold)
            Text(text = "  •  ", color = MutedSlate)
            Text(text = zone.name, style = MaterialTheme.typography.labelLarge, color = WarmCream)
          }
        }

        // Day / Sunset / Night Time Pill (tap to advance hour)
        Surface(
          shape = RoundedCornerShape(50),
          color = GlassSurface,
          border = BorderStroke(1.dp, GlassBorder),
          modifier =
            Modifier.clickable(onClick = onAdvanceTime)
              .minimumInteractiveComponentSize()
              .testTag("time_pill_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector =
                when (dayPhase) {
                  DayPhase.DAWN, DayPhase.DAY -> Icons.Rounded.WbSunny
                  DayPhase.SUNSET, DayPhase.DUSK -> Icons.Rounded.WbTwilight
                  DayPhase.NIGHT -> Icons.Rounded.NightsStay
                },
              contentDescription = "Cycle time of day",
              tint = SunsetAmber,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "${dayPhase.label} • ${formatTimeClock(progress.dayTimeProgress)}",
              style = MaterialTheme.typography.labelSmall,
              color = WarmCream,
            )
          }
        }
      }

      // Passive Aquarium indicator or Depth meter
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = GlassSurface,
          border = BorderStroke(1.dp, GlassBorder),
        ) {
          val baitCount = progress.baitCount(progress.selectedBait)
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier.size(8.dp).clip(CircleShape).background(progress.selectedBait.tint)
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "${progress.selectedBait.displayName} (x$baitCount)",
              style = MaterialTheme.typography.labelSmall,
              color = WarmCream,
            )
          }
        }

        if (sim.hookDepthM > 0.2f) {
          Surface(
            shape = RoundedCornerShape(50),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder),
          ) {
            Text(
              text = "Depth ${"%.1f".format(sim.hookDepthM)}m",
              style = MonoHudStyle,
              color = SeafoamTeal,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        } else if (uiState.pendingAquariumCoins > 0L) {
          Surface(
            shape = RoundedCornerShape(50),
            color = GlassSurface,
            border = BorderStroke(1.dp, SeafoamTeal.copy(alpha = 0.5f)),
            modifier = Modifier.clickable { onOpenModal(ActiveModal.AQUARIUM) },
          ) {
            Text(
              text = "Tank +${uiState.pendingAquariumCoins}c ready",
              style = MaterialTheme.typography.labelSmall,
              color = SeafoamTeal,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }

      // Optional gentle status banner
      AnimatedVisibility(visible = sim.statusBanner != null, enter = fadeIn(), exit = fadeOut()) {
        sim.statusBanner?.let { msg ->
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, SunsetAmber.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().clickable(onClick = onDismissBanner),
          ) {
            Text(
              text = msg,
              style = MaterialTheme.typography.bodyMedium,
              color = WarmCream,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }
    }

    // BOTTOM FISHING CONTROLS & FLOATING NAV BAR
    Column(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Cast Power Bar
      AnimatedVisibility(visible = sim.phase == FishingPhase.CHARGING_CAST) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = GlassSurface,
          border = BorderStroke(1.dp, GlassBorder),
          modifier = Modifier.fillMaxWidth(0.76f),
        ) {
          Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Cast Power", style = MaterialTheme.typography.labelSmall, color = WarmCream)
              Text(
                "${(sim.castPower * 100).toInt()}%",
                style = MonoHudStyle,
                color = SunsetAmber,
              )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { sim.castPower },
              modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
              color = SunsetAmber,
              trackColor = DeepOceanBg,
              strokeCap = StrokeCap.Round,
            )
          }
        }
      }

      // Tension & Line Durability Bar during REELING
      AnimatedVisibility(visible = sim.phase == FishingPhase.REELING) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = GlassSurface,
          border =
            BorderStroke(
              1.dp,
              if (sim.isFishSurging) TensionDanger.copy(alpha = 0.8f) else GlassBorder,
            ),
          modifier = Modifier.fillMaxWidth(0.88f),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = if (sim.isFishSurging) "FISH SURGING — EASE OFF!" else "Line Tension",
                style = MaterialTheme.typography.labelLarge,
                color = if (sim.isFishSurging) TensionDanger else WarmCream,
              )
              Text(
                text = "${(sim.lineTension * 100).toInt()}%",
                style = MonoHudStyle,
                color =
                  when {
                    sim.lineTension > 0.8f -> TensionDanger
                    sim.lineTension > 0.55f -> SunsetAmber
                    else -> SeafoamTeal
                  },
              )
            }
            LinearProgressIndicator(
              progress = { sim.lineTension },
              modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
              color =
                when {
                  sim.lineTension > 0.82f -> TensionDanger
                  sim.lineTension > 0.55f -> SunsetAmber
                  else -> SeafoamTeal
                },
              trackColor = DeepOceanBg,
            )
            val durRatio = (sim.lineDurability / sim.maxLineDurability.coerceAtLeast(1f)).coerceIn(0f, 1f)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Line Integrity", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
              Text("${(durRatio * 100).toInt()}%", style = MonoHudStyle, color = WarmCream)
            }
            LinearProgressIndicator(
              progress = { durRatio },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
              color = if (durRatio < 0.3f) TensionDanger else WarmGold,
              trackColor = DeepOceanBg,
            )
          }
        }
      }

      // Primary Action Control Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        when (sim.phase) {
          FishingPhase.IDLE,
          FishingPhase.CHARGING_CAST -> {
            Box(
              modifier =
                Modifier.size(width = 176.dp, height = 58.dp)
                  .clip(RoundedCornerShape(50))
                  .background(
                    Brush.horizontalGradient(listOf(SunsetAmber, SunsetCoral))
                  )
                  .pointerInput(Unit) {
                    detectTapGestures(
                      onPress = {
                        onCastStart()
                        tryAwaitRelease()
                        onCastRelease()
                      }
                    )
                  }
                  .testTag("cast_button"),
              contentAlignment = Alignment.Center,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Phishing, contentDescription = null, tint = DeepOceanBg)
                Spacer(Modifier.width(8.dp))
                Text(
                  text = if (sim.phase == FishingPhase.CHARGING_CAST) "RELEASE!" else "HOLD TO CAST",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = DeepOceanBg,
                )
              }
            }
          }

          FishingPhase.CASTING_FLIGHT,
          FishingPhase.SINKING,
          FishingPhase.WAITING_BITE -> {
            OutlinedButton(
              onClick = onCancelLine,
              border = BorderStroke(1.dp, GlassBorder),
              colors = ButtonDefaults.outlinedButtonColors(containerColor = GlassSurface, contentColor = WarmCream),
              modifier = Modifier.height(52.dp).testTag("pull_up_button"),
            ) {
              Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Pull Line Up", style = MaterialTheme.typography.labelLarge)
            }
          }

          FishingPhase.BITE_ALERT -> {
            Button(
              onClick = onHookTap,
              colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = DeepOceanBg),
              shape = RoundedCornerShape(50),
              modifier = Modifier.size(width = 190.dp, height = 62.dp).testTag("hook_button"),
            ) {
              Text(
                text = "BITE! TAP HOOK!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }

          FishingPhase.REELING -> {
            Box(
              modifier =
                Modifier.size(width = 192.dp, height = 60.dp)
                  .clip(RoundedCornerShape(50))
                  .background(
                    if (sim.isReelingHeld) SeafoamTeal else SunsetAmber
                  )
                  .pointerInput(Unit) {
                    detectTapGestures(
                      onPress = {
                        onReelHeld(true)
                        tryAwaitRelease()
                        onReelHeld(false)
                      }
                    )
                  }
                  .testTag("reel_button"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (sim.isReelingHeld) "REELING..." else "HOLD TO REEL",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DeepOceanBg,
              )
            }
          }

          FishingPhase.CATCH_RESULT,
          FishingPhase.LINE_SNAPPED -> Unit
        }
      }

      // Floating Bottom Navigation Dock
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          DockNavButton(
            icon = Icons.Rounded.Storefront,
            label = "Shop",
            tag = "nav_shop_button",
            onClick = { onOpenModal(ActiveModal.SHOP) },
          )
          DockNavButton(
            icon = Icons.Rounded.Water,
            label = "Aquarium",
            tag = "nav_aquarium_button",
            badge = if (uiState.pendingAquariumCoins > 0L) "+${uiState.pendingAquariumCoins}" else null,
            onClick = { onOpenModal(ActiveModal.AQUARIUM) },
          )
          DockNavButton(
            icon = Icons.Rounded.MenuBook,
            label = "Journal",
            tag = "nav_journal_button",
            onClick = { onOpenModal(ActiveModal.JOURNAL) },
          )
          DockNavButton(
            icon = Icons.Rounded.Public,
            label = "Waters",
            tag = "nav_chart_button",
            onClick = { onOpenModal(ActiveModal.SEA_CHART) },
          )
        }
      }
    }

    // CATCH RESULT CARD OVERLAY
    AnimatedVisibility(
      visible = sim.phase == FishingPhase.CATCH_RESULT && sim.activeCatch != null,
      enter = fadeIn() + scaleIn(initialScale = 0.92f),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
    ) {
      sim.activeCatch?.let { caught ->
        CatchResultCard(
          caught = caught,
          aquariumFull = uiState.aquariumFish.size >= progress.aquariumCapacity,
          onSell = onSellCatch,
          onKeep = onKeepCatch,
          onRelease = onReleaseCatch,
        )
      }
    }

    // LINE SNAPPED OVERLAY
    AnimatedVisibility(
      visible = sim.phase == FishingPhase.LINE_SNAPPED,
      enter = fadeIn() + scaleIn(initialScale = 0.92f),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
    ) {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = DeepOceanSurface,
        border = BorderStroke(1.5.dp, TensionDanger.copy(alpha = 0.65f)),
        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text("Line Snapped", style = MaterialTheme.typography.headlineMedium, color = TensionDanger)
          Spacer(Modifier.height(8.dp))
          Text(
            text = "Tension spiked too high during a surge. Release HOLD TO REEL when the bar turns red!",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(18.dp))
          Button(
            onClick = onResetLineSnap,
            colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = DeepOceanBg),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("line_snap_retry_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Tie Fresh Line", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}

@Composable
private fun DockNavButton(
  icon: ImageVector,
  label: String,
  tag: String,
  badge: String? = null,
  onClick: () -> Unit,
) {
  Column(
    modifier =
      Modifier.clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag(tag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box {
      Icon(icon, contentDescription = label, tint = WarmCream, modifier = Modifier.size(22.dp))
      if (badge != null) {
        Text(
          text = badge,
          style = MaterialTheme.typography.labelSmall,
          color = SeafoamTeal,
          modifier = Modifier.align(Alignment.TopEnd).padding(start = 16.dp),
        )
      }
    }
    Spacer(Modifier.height(2.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
  }
}

@Composable
private fun CatchResultCard(
  caught: ActiveCatch,
  aquariumFull: Boolean,
  onSell: () -> Unit,
  onKeep: () -> Unit,
  onRelease: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.extraLarge,
    color = DeepOceanSurface,
    border = BorderStroke(1.5.dp, caught.species.rarity.badgeColor.copy(alpha = 0.7f)),
    modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          shape = RoundedCornerShape(50),
          color = caught.species.rarity.badgeColor.copy(alpha = 0.18f),
        ) {
          Text(
            text = caught.species.rarity.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = caught.species.rarity.badgeColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        if (caught.isNewDiscovery) {
          Surface(shape = RoundedCornerShape(50), color = WarmGold.copy(alpha = 0.2f)) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = WarmGold, modifier = Modifier.size(12.dp))
              Spacer(Modifier.width(4.dp))
              Text("NEW SPECIES", style = MaterialTheme.typography.labelSmall, color = WarmGold)
            }
          }
        } else if (caught.isNewRecord) {
          Surface(shape = RoundedCornerShape(50), color = SeafoamTeal.copy(alpha = 0.2f)) {
            Text(
              text = "NEW RECORD",
              style = MaterialTheme.typography.labelSmall,
              color = SeafoamTeal,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
              Brush.verticalGradient(listOf(DeepOceanSurfaceVariant, DeepOceanBg))
            ),
        contentAlignment = Alignment.Center,
      ) {
        FishPreviewCanvas(species = caught.species, modifier = Modifier.size(110.dp))
      }

      Spacer(Modifier.height(14.dp))

      Text(
        text = caught.species.name,
        style = MaterialTheme.typography.headlineMedium,
        color = WarmCream,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "${caught.weightKg} kg  •  ${caught.lengthCm} cm",
        style = MonoHudStyle,
        color = SeafoamTeal,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = caught.species.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MutedSlate,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onSell,
          colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = DeepOceanBg),
          contentPadding = PaddingValues(vertical = 12.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("catch_sell_button"),
        ) {
          Text("Sell +${caught.coinValue}c", fontWeight = FontWeight.Bold)
        }
        Button(
          onClick = onKeep,
          enabled = !aquariumFull,
          colors = ButtonDefaults.buttonColors(containerColor = SeafoamTeal, contentColor = DeepOceanBg),
          contentPadding = PaddingValues(vertical = 12.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("catch_aquarium_button"),
        ) {
          Text(
            text = if (aquariumFull) "Tank Full" else "Keep +${caught.species.aquariumCoinsPerMin}/m",
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(Modifier.height(6.dp))
      TextButton(
        onClick = onRelease,
        modifier = Modifier.height(48.dp).testTag("catch_release_button"),
      ) {
        Text("Release (+5c & +1 Worm)", style = MaterialTheme.typography.labelLarge, color = MutedSlate)
      }
    }
  }
}
