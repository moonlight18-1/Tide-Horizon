package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.BaitType
import com.example.domain.model.PlayerProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tide_horizon_prefs")

class PlayerPreferencesStore(private val context: Context) {

  private object Keys {
    val COINS = longPreferencesKey("coins")
    val ROD_LEVEL = intPreferencesKey("rod_level")
    val LINE_LEVEL = intPreferencesKey("line_level")
    val BOAT_LEVEL = intPreferencesKey("boat_level")
    val AQUARIUM_CAPACITY = intPreferencesKey("aquarium_capacity")
    val WORM_BAIT = intPreferencesKey("worm_bait_count")
    val GLOW_BAIT = intPreferencesKey("glow_bait_count")
    val RARE_BAIT = intPreferencesKey("rare_bait_count")
    val SELECTED_BAIT = stringPreferencesKey("selected_bait")
    val CURRENT_ZONE = stringPreferencesKey("current_zone_id")
    val UNLOCKED_ZONES = stringSetPreferencesKey("unlocked_zones")
    val LAST_AQUARIUM_CLAIM_MS = longPreferencesKey("last_aquarium_claim_ms")
    val DAY_TIME_PROGRESS = floatPreferencesKey("day_time_progress")
    val TOTAL_FISH_CAUGHT = intPreferencesKey("total_fish_caught")
  }

  val progressFlow: Flow<PlayerProgress> =
    context.dataStore.data.map { prefs ->
      val selectedBaitId = prefs[Keys.SELECTED_BAIT] ?: BaitType.BASIC_WORM.id
      val selectedBait = BaitType.entries.firstOrNull { it.id == selectedBaitId } ?: BaitType.BASIC_WORM
      PlayerProgress(
        coins = prefs[Keys.COINS] ?: 150L,
        rodLevel = (prefs[Keys.ROD_LEVEL] ?: 1).coerceIn(1, 6),
        lineLevel = (prefs[Keys.LINE_LEVEL] ?: 1).coerceIn(1, 6),
        boatLevel = (prefs[Keys.BOAT_LEVEL] ?: 1).coerceIn(1, 4),
        aquariumCapacity = prefs[Keys.AQUARIUM_CAPACITY] ?: 6,
        wormBaitCount = prefs[Keys.WORM_BAIT] ?: 8,
        glowBaitCount = prefs[Keys.GLOW_BAIT] ?: 1,
        rareBaitCount = prefs[Keys.RARE_BAIT] ?: 0,
        selectedBait = selectedBait,
        currentZoneId = prefs[Keys.CURRENT_ZONE] ?: "golden_cove",
        unlockedZoneIds = prefs[Keys.UNLOCKED_ZONES] ?: setOf("golden_cove"),
        lastAquariumClaimMs = prefs[Keys.LAST_AQUARIUM_CLAIM_MS] ?: 0L,
        dayTimeProgress = prefs[Keys.DAY_TIME_PROGRESS] ?: 0.52f,
        totalFishCaught = prefs[Keys.TOTAL_FISH_CAUGHT] ?: 0,
      )
    }

  suspend fun updateProgress(transform: (PlayerProgress) -> PlayerProgress) {
    context.dataStore.edit { prefs ->
      val current =
        PlayerProgress(
          coins = prefs[Keys.COINS] ?: 150L,
          rodLevel = (prefs[Keys.ROD_LEVEL] ?: 1).coerceIn(1, 6),
          lineLevel = (prefs[Keys.LINE_LEVEL] ?: 1).coerceIn(1, 6),
          boatLevel = (prefs[Keys.BOAT_LEVEL] ?: 1).coerceIn(1, 4),
          aquariumCapacity = prefs[Keys.AQUARIUM_CAPACITY] ?: 6,
          wormBaitCount = prefs[Keys.WORM_BAIT] ?: 8,
          glowBaitCount = prefs[Keys.GLOW_BAIT] ?: 1,
          rareBaitCount = prefs[Keys.RARE_BAIT] ?: 0,
          selectedBait =
            BaitType.entries.firstOrNull { it.id == (prefs[Keys.SELECTED_BAIT] ?: BaitType.BASIC_WORM.id) }
              ?: BaitType.BASIC_WORM,
          currentZoneId = prefs[Keys.CURRENT_ZONE] ?: "golden_cove",
          unlockedZoneIds = prefs[Keys.UNLOCKED_ZONES] ?: setOf("golden_cove"),
          lastAquariumClaimMs = prefs[Keys.LAST_AQUARIUM_CLAIM_MS] ?: 0L,
          dayTimeProgress = prefs[Keys.DAY_TIME_PROGRESS] ?: 0.52f,
          totalFishCaught = prefs[Keys.TOTAL_FISH_CAUGHT] ?: 0,
        )
      val next = transform(current)
      prefs[Keys.COINS] = next.coins
      prefs[Keys.ROD_LEVEL] = next.rodLevel
      prefs[Keys.LINE_LEVEL] = next.lineLevel
      prefs[Keys.BOAT_LEVEL] = next.boatLevel
      prefs[Keys.AQUARIUM_CAPACITY] = next.aquariumCapacity
      prefs[Keys.WORM_BAIT] = next.wormBaitCount
      prefs[Keys.GLOW_BAIT] = next.glowBaitCount
      prefs[Keys.RARE_BAIT] = next.rareBaitCount
      prefs[Keys.SELECTED_BAIT] = next.selectedBait.id
      prefs[Keys.CURRENT_ZONE] = next.currentZoneId
      prefs[Keys.UNLOCKED_ZONES] = next.unlockedZoneIds
      prefs[Keys.LAST_AQUARIUM_CLAIM_MS] = next.lastAquariumClaimMs
      prefs[Keys.DAY_TIME_PROGRESS] = next.dayTimeProgress
      prefs[Keys.TOTAL_FISH_CAUGHT] = next.totalFishCaught
    }
  }
}
