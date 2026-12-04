package com.example.data.repository

import com.example.data.catalog.FishCatalog
import com.example.data.local.AquariumFishEntity
import com.example.data.local.CaughtFishEntity
import com.example.data.local.FishingDao
import com.example.data.local.PlayerPreferencesStore
import com.example.domain.model.ActiveCatch
import com.example.domain.model.AquariumFishItem
import com.example.domain.model.BaitType
import com.example.domain.model.CaughtRecord
import com.example.domain.model.PlayerProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(
  private val dao: FishingDao,
  private val prefs: PlayerPreferencesStore,
) {
  val playerProgress: Flow<PlayerProgress> = prefs.progressFlow

  val caughtRecords: Flow<Map<String, CaughtRecord>> =
    dao.getAllCaughtFish().map { list ->
      list.associate { entity ->
        entity.speciesId to
          CaughtRecord(
            speciesId = entity.speciesId,
            catchCount = entity.catchCount,
            bestWeightKg = entity.bestWeightKg,
            bestLengthCm = entity.bestLengthCm,
            firstCaughtAtMs = entity.firstCaughtAtMs,
          )
      }
    }

  val aquariumFish: Flow<List<AquariumFishItem>> =
    dao.getAllAquariumFish().map { list ->
      list.map { entity ->
        AquariumFishItem(
          id = entity.id,
          speciesId = entity.speciesId,
          weightKg = entity.weightKg,
          coinsPerMinute = entity.coinsPerMinute,
          addedAtMs = entity.addedAtMs,
        )
      }
    }

  suspend fun ensureInitialTimestamp(nowMs: Long = System.currentTimeMillis()) {
    prefs.updateProgress { current ->
      if (current.lastAquariumClaimMs == 0L) current.copy(lastAquariumClaimMs = nowMs) else current
    }
  }

  suspend fun recordCaughtSpecies(
    speciesId: String,
    weightKg: Float,
    lengthCm: Float,
    nowMs: Long = System.currentTimeMillis(),
  ): Pair<Boolean, Boolean> {
    val existing = dao.getCaughtById(speciesId)
    val isNewDiscovery = existing == null
    val isNewRecord = existing != null && weightKg > existing.bestWeightKg

    val updated =
      if (existing == null) {
        CaughtFishEntity(
          speciesId = speciesId,
          catchCount = 1,
          bestWeightKg = weightKg,
          bestLengthCm = lengthCm,
          firstCaughtAtMs = nowMs,
        )
      } else {
        existing.copy(
          catchCount = existing.catchCount + 1,
          bestWeightKg = maxOf(existing.bestWeightKg, weightKg),
          bestLengthCm = maxOf(existing.bestLengthCm, lengthCm),
        )
      }
    dao.upsertCaughtFish(updated)

    prefs.updateProgress { current ->
      current.copy(totalFishCaught = current.totalFishCaught + 1)
    }
    return isNewDiscovery to isNewRecord
  }

  suspend fun consumeSelectedBait() {
    prefs.updateProgress { current ->
      when (current.selectedBait) {
        BaitType.BASIC_WORM -> {
          val remaining = (current.wormBaitCount - 1).coerceAtLeast(0)
          val fallback = if (remaining == 0 && current.glowBaitCount > 0) BaitType.GLOW_LURE else current.selectedBait
          current.copy(wormBaitCount = remaining, selectedBait = fallback)
        }
        BaitType.GLOW_LURE -> {
          val remaining = (current.glowBaitCount - 1).coerceAtLeast(0)
          val fallback = if (remaining == 0) BaitType.BASIC_WORM else current.selectedBait
          current.copy(glowBaitCount = remaining, selectedBait = fallback)
        }
        BaitType.ROYAL_SHRIMP -> {
          val remaining = (current.rareBaitCount - 1).coerceAtLeast(0)
          val fallback = if (remaining == 0) BaitType.BASIC_WORM else current.selectedBait
          current.copy(rareBaitCount = remaining, selectedBait = fallback)
        }
      }
    }
  }

  suspend fun sellCatch(catch: ActiveCatch) {
    prefs.updateProgress { current ->
      current.copy(coins = current.coins + catch.coinValue)
    }
  }

  suspend fun keepCatchInAquarium(catch: ActiveCatch, nowMs: Long = System.currentTimeMillis()): Boolean {
    val count = dao.getAquariumCount()
    var capacity = 6
    prefs.updateProgress {
      capacity = it.aquariumCapacity
      it
    }
    if (count >= capacity) return false

    dao.insertAquariumFish(
      AquariumFishEntity(
        speciesId = catch.species.id,
        weightKg = catch.weightKg,
        coinsPerMinute = catch.species.aquariumCoinsPerMin,
        addedAtMs = nowMs,
      )
    )
    return true
  }

  suspend fun releaseCatchBonus() {
    prefs.updateProgress { current ->
      // Gentle conservation bonus: +5 coins and +1 Tide Worm
      current.copy(
        coins = current.coins + 5L,
        wormBaitCount = current.wormBaitCount + 1,
      )
    }
  }

  suspend fun sellAquariumFish(item: AquariumFishItem, sellValue: Long) {
    dao.deleteAquariumFishById(item.id)
    prefs.updateProgress { current ->
      current.copy(coins = current.coins + sellValue)
    }
  }

  suspend fun claimAquariumCoins(earnedCoins: Long, nowMs: Long = System.currentTimeMillis()) {
    if (earnedCoins <= 0L) {
      prefs.updateProgress { it.copy(lastAquariumClaimMs = nowMs) }
      return
    }
    prefs.updateProgress { current ->
      current.copy(
        coins = current.coins + earnedCoins,
        lastAquariumClaimMs = nowMs,
      )
    }
  }

  suspend fun upgradeRod(): Boolean {
    var upgraded = false
    prefs.updateProgress { current ->
      val next = FishCatalog.nextRodTier(current.rodLevel)
      if (next != null && current.coins >= next.upgradeCost) {
        upgraded = true
        current.copy(
          coins = current.coins - next.upgradeCost,
          rodLevel = next.level,
        )
      } else {
        current
      }
    }
    return upgraded
  }

  suspend fun upgradeLine(): Boolean {
    var upgraded = false
    prefs.updateProgress { current ->
      val next = FishCatalog.nextLineTier(current.lineLevel)
      if (next != null && current.coins >= next.upgradeCost) {
        upgraded = true
        current.copy(
          coins = current.coins - next.upgradeCost,
          lineLevel = next.level,
        )
      } else {
        current
      }
    }
    return upgraded
  }

  suspend fun upgradeBoat(): Boolean {
    var upgraded = false
    prefs.updateProgress { current ->
      val next = FishCatalog.nextBoatTier(current.boatLevel)
      if (next != null && current.coins >= next.upgradeCost) {
        upgraded = true
        current.copy(
          coins = current.coins - next.upgradeCost,
          boatLevel = next.level,
        )
      } else {
        current
      }
    }
    return upgraded
  }

  suspend fun expandAquarium(): Boolean {
    var expanded = false
    prefs.updateProgress { current ->
      val cost = FishCatalog.aquariumExpandCost(current.aquariumCapacity)
      if (current.aquariumCapacity < 22 && current.coins >= cost) {
        expanded = true
        current.copy(
          coins = current.coins - cost,
          aquariumCapacity = current.aquariumCapacity + 4,
        )
      } else {
        current
      }
    }
    return expanded
  }

  suspend fun buyBait(type: BaitType): Boolean {
    var bought = false
    prefs.updateProgress { current ->
      if (current.coins >= type.packPrice) {
        bought = true
        when (type) {
          BaitType.BASIC_WORM ->
            current.copy(
              coins = current.coins - type.packPrice,
              wormBaitCount = current.wormBaitCount + type.packQuantity,
            )
          BaitType.GLOW_LURE ->
            current.copy(
              coins = current.coins - type.packPrice,
              glowBaitCount = current.glowBaitCount + type.packQuantity,
            )
          BaitType.ROYAL_SHRIMP ->
            current.copy(
              coins = current.coins - type.packPrice,
              rareBaitCount = current.rareBaitCount + type.packQuantity,
            )
        }
      } else {
        current
      }
    }
    return bought
  }

  suspend fun selectBait(type: BaitType) {
    prefs.updateProgress { current ->
      current.copy(selectedBait = type)
    }
  }

  suspend fun selectOrUnlockZone(zoneId: String): Boolean {
    val zone = FishCatalog.findZone(zoneId)
    var success = false
    prefs.updateProgress { current ->
      if (zoneId in current.unlockedZoneIds) {
        success = true
        current.copy(currentZoneId = zoneId)
      } else if (current.boatLevel >= zone.requiredBoatLevel && current.coins >= zone.unlockCostCoins) {
        success = true
        current.copy(
          coins = current.coins - zone.unlockCostCoins,
          unlockedZoneIds = current.unlockedZoneIds + zoneId,
          currentZoneId = zoneId,
        )
      } else {
        current
      }
    }
    return success
  }

  suspend fun saveDayTimeProgress(progress: Float) {
    prefs.updateProgress { current ->
      current.copy(dayTimeProgress = progress.coerceIn(0f, 1f))
    }
  }
}
