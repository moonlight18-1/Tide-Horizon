package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.FishCatalog
import com.example.data.repository.GameRepository
import com.example.domain.model.ActiveCatch
import com.example.domain.model.AquariumFishItem
import com.example.domain.model.BaitType
import com.example.domain.model.CaughtRecord
import com.example.domain.model.FishSpecies
import com.example.domain.model.PlayerProgress
import com.example.ui.simulation.AmbientFish
import com.example.ui.simulation.BubbleParticle
import com.example.ui.simulation.FishSpawner
import com.example.ui.simulation.FishingPhase
import com.example.ui.simulation.WaterRipple
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ActiveModal {
  NONE,
  SHOP,
  AQUARIUM,
  JOURNAL,
  SEA_CHART,
}

sealed class GameHapticEvent {
  data object CastSplash : GameHapticEvent()
  data object BiteAlert : GameHapticEvent()
  data object CatchSuccess : GameHapticEvent()
  data object LineSnapped : GameHapticEvent()
}

data class FishingSimState(
  val phase: FishingPhase = FishingPhase.IDLE,
  val boatXNorm: Float = 0.34f,
  val worldOffset: Float = 0f,
  val waveTime: Float = 0f,
  val castPower: Float = 0.2f,
  val castChargeDirection: Float = 1f,
  val flightProgress: Float = 0f,
  val hookXNorm: Float = 0.62f,
  val hookDepthM: Float = 0f,
  val targetCastDepthM: Float = 12f,
  val lineTension: Float = 0f, // 0f..1f
  val lineDurability: Float = 100f,
  val maxLineDurability: Float = 100f,
  val isReelingHeld: Boolean = false,
  val isFishSurging: Boolean = false,
  val surgeTimerSec: Float = 0f,
  val biteTimerSec: Float = 0f,
  val waitTimerSec: Float = 0f,
  val hookedFish: FishSpecies? = null,
  val ambientFish: List<AmbientFish> = emptyList(),
  val ripples: List<WaterRipple> = emptyList(),
  val bubbles: List<BubbleParticle> = emptyList(),
  val activeCatch: ActiveCatch? = null,
  val statusBanner: String? = null,
)

data class GameUiState(
  val progress: PlayerProgress = PlayerProgress(),
  val caughtRecords: Map<String, CaughtRecord> = emptyMap(),
  val aquariumFish: List<AquariumFishItem> = emptyList(),
  val pendingAquariumCoins: Long = 0L,
  val aquariumCoinsPerMin: Int = 0,
  val activeModal: ActiveModal = ActiveModal.NONE,
  val sim: FishingSimState = FishingSimState(),
)

class FishingViewModel(private val repository: GameRepository) : ViewModel() {

  private val random = Random(System.currentTimeMillis())
  private var nextFishUid = 100

  private val _sim = MutableStateFlow(FishingSimState())
  val sim: StateFlow<FishingSimState> = _sim.asStateFlow()

  private val _activeModal = MutableStateFlow(ActiveModal.NONE)
  private val _nowTickMs = MutableStateFlow(System.currentTimeMillis())

  private val _hapticEvents = MutableSharedFlow<GameHapticEvent>(extraBufferCapacity = 8)
  val hapticEvents = _hapticEvents.asSharedFlow()

  private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastMessages = _toastMessages.asSharedFlow()

  private var latestProgress = PlayerProgress()
  private var daySaveAccumulatorSec = 0f

  val uiState: StateFlow<GameUiState> =
    combine(
        repository.playerProgress,
        repository.caughtRecords,
        repository.aquariumFish,
        _activeModal,
        _sim,
        _nowTickMs,
      ) { values ->
        val progress = values[0] as PlayerProgress
        @Suppress("UNCHECKED_CAST")
        val records = values[1] as Map<String, CaughtRecord>
        @Suppress("UNCHECKED_CAST")
        val aquarium = values[2] as List<AquariumFishItem>
        val modal = values[3] as ActiveModal
        val simState = values[4] as FishingSimState
        val nowMs = values[5] as Long

        latestProgress = progress
        val coinsPerMin = aquarium.sumOf { it.coinsPerMinute }
        val elapsedMinutes =
          if (progress.lastAquariumClaimMs > 0L) {
            ((nowMs - progress.lastAquariumClaimMs).coerceAtLeast(0L) / 60_000.0).coerceAtMost(480.0)
          } else {
            0.0
          }
        val pendingCoins = (coinsPerMin * elapsedMinutes).toLong()

        GameUiState(
          progress = progress,
          caughtRecords = records,
          aquariumFish = aquarium,
          pendingAquariumCoins = pendingCoins,
          aquariumCoinsPerMin = coinsPerMin,
          activeModal = modal,
          sim = simState,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GameUiState(),
      )

  init {
    viewModelScope.launch {
      repository.ensureInitialTimestamp()
      initializeOceanEntities()
      startSimulationLoop()
    }
    viewModelScope.launch {
      while (true) {
        delay(1000L)
        _nowTickMs.value = System.currentTimeMillis()
      }
    }
  }

  private fun initializeOceanEntities() {
    val zone = FishCatalog.findZone(latestProgress.currentZoneId)
    val fish = FishSpawner.createAmbientSchool(zone.id, latestProgress.dayTimeProgress, 11, random)
    val bubbles =
      List(14) {
        BubbleParticle(
          xNorm = random.nextFloat(),
          depthFraction = random.nextFloat(),
          radiusDp = 1.5f + random.nextFloat() * 3.0f,
          speed = 0.06f + random.nextFloat() * 0.08f,
        )
      }
    _sim.update {
      it.copy(
        ambientFish = fish,
        bubbles = bubbles,
        maxLineDurability = FishCatalog.lineTier(latestProgress.lineLevel).maxDurability,
        lineDurability = FishCatalog.lineTier(latestProgress.lineLevel).maxDurability,
      )
    }
  }

  private suspend fun startSimulationLoop() {
    var lastFrameNs = System.nanoTime()
    while (true) {
      delay(16L)
      val nowNs = System.nanoTime()
      val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
      lastFrameNs = nowNs

      tickSimulation(dt)
    }
  }

  private fun tickSimulation(dt: Float) {
    val progress = latestProgress
    val zone = FishCatalog.findZone(progress.currentZoneId)
    val rod = FishCatalog.rodTier(progress.rodLevel)
    val line = FishCatalog.lineTier(progress.lineLevel)

    // Slowly advance day/night cycle (~3.5 minutes per full day)
    daySaveAccumulatorSec += dt
    val nextDayProgress = (progress.dayTimeProgress + dt / 210f) % 1f
    latestProgress = progress.copy(dayTimeProgress = nextDayProgress)
    if (daySaveAccumulatorSec >= 4.0f) {
      daySaveAccumulatorSec = 0f
      viewModelScope.launch { repository.saveDayTimeProgress(nextDayProgress) }
    }

    _sim.update { current ->
      val nextWaveTime = current.waveTime + dt

      // Advance ripples
      val updatedRipples =
        current.ripples
          .map { it.copy(progress = it.progress + dt * 0.85f) }
          .filter { it.progress < 1f }

      // Advance bubbles
      val updatedBubbles =
        current.bubbles.map { b ->
          val nextY = b.depthFraction - b.speed * dt
          if (nextY < 0.02f) {
            b.copy(depthFraction = 0.96f, xNorm = random.nextFloat())
          } else {
            b.copy(depthFraction = nextY)
          }
        }

      // Advance ambient fish
      val updatedFish =
        current.ambientFish.map { fish ->
          var nextX = fish.xNorm + fish.speedNormPerSec * dt
          var facing = fish.facingRight
          var speed = fish.speedNormPerSec
          var species = fish.species
          var depth = fish.depthMeters

          if (fish.interestedInHook &&
            (current.phase == FishingPhase.SINKING || current.phase == FishingPhase.WAITING_BITE)
          ) {
            val dx = current.hookXNorm - fish.xNorm
            val dy = current.hookDepthM - fish.depthMeters
            facing = dx >= 0f
            nextX = fish.xNorm + dx.coerceIn(-0.18f, 0.18f) * dt * 2.2f
            depth = fish.depthMeters + dy.coerceIn(-6f, 6f) * dt * 1.8f
          } else if (nextX > 1.18f || nextX < -0.18f) {
            val right = nextX < -0.18f
            facing = right
            nextX = if (right) -0.16f else 1.16f
            depth = (2f + random.nextFloat() * (zone.maxDepthM - 3f)).coerceIn(2f, zone.maxDepthM)
            species = FishSpawner.pickZoneFish(zone.id, depth, nextDayProgress, progress.selectedBait, random)
            speed = (0.045f + random.nextFloat() * 0.065f) * (if (right) 1f else -1f)
          }

          fish.copy(
            species = species,
            xNorm = nextX,
            depthMeters = depth,
            speedNormPerSec = speed,
            facingRight = facing,
            swimPhase = fish.swimPhase + dt * (5.2f + abs(speed) * 20f),
          )
        }

      var nextPhase = current.phase
      var castPower = current.castPower
      var castDir = current.castChargeDirection
      var flightProgress = current.flightProgress
      var hookX = current.hookXNorm
      var hookDepth = current.hookDepthM
      var targetDepth = current.targetCastDepthM
      var waitTimer = current.waitTimerSec
      var biteTimer = current.biteTimerSec
      var tension = current.lineTension
      var durability = current.lineDurability
      var surging = current.isFishSurging
      var surgeTimer = current.surgeTimerSec
      var hookedFish = current.hookedFish
      var ripplesOut = updatedRipples
      var fishListOut = updatedFish
      var banner = current.statusBanner

      when (current.phase) {
        FishingPhase.IDLE -> {
          hookX = current.boatXNorm + 0.14f
          hookDepth = 0f
          tension = 0f
          durability = line.maxDurability
        }

        FishingPhase.CHARGING_CAST -> {
          castPower += castDir * dt * 1.35f
          if (castPower >= 1f) {
            castPower = 1f
            castDir = -1f
          } else if (castPower <= 0.15f) {
            castPower = 0.15f
            castDir = 1f
          }
        }

        FishingPhase.CASTING_FLIGHT -> {
          flightProgress += dt * 2.1f
          if (flightProgress >= 1f) {
            flightProgress = 1f
            nextPhase = FishingPhase.SINKING
            ripplesOut = ripplesOut + WaterRipple(xNorm = hookX, progress = 0f, maxRadiusDp = 42f)
            _hapticEvents.tryEmit(GameHapticEvent.CastSplash)
          }
        }

        FishingPhase.SINKING -> {
          val sinkRate = 7.5f + rod.level * 1.4f
          hookDepth += sinkRate * dt
          if (hookDepth >= targetDepth) {
            hookDepth = targetDepth
            nextPhase = FishingPhase.WAITING_BITE
            waitTimer = 1.6f + random.nextFloat() * 2.4f
            // Mark one fish near hook depth as curious
            val baitBonusSpeed = if (progress.selectedBait != BaitType.BASIC_WORM) 0.78f else 1.0f
            waitTimer *= baitBonusSpeed
            val picked =
              FishSpawner.pickZoneFish(
                zone.id,
                hookDepth,
                nextDayProgress,
                progress.selectedBait,
                random,
              )
            hookedFish = picked
            // Replace farthest fish with this approaching fish for visual cohesion
            val farthestIdx =
              fishListOut.indices.maxByOrNull { abs(fishListOut[it].xNorm - hookX) } ?: 0
            if (fishListOut.isNotEmpty()) {
              fishListOut =
                fishListOut.mapIndexed { idx, f ->
                  if (idx == farthestIdx) {
                    f.copy(
                      uid = ++nextFishUid,
                      species = picked,
                      xNorm = if (hookX > 0.5f) hookX - 0.34f else hookX + 0.34f,
                      depthMeters = (hookDepth + 2.5f).coerceIn(2f, zone.maxDepthM),
                      interestedInHook = true,
                    )
                  } else {
                    f.copy(interestedInHook = false)
                  }
                }
            }
          }
        }

        FishingPhase.WAITING_BITE -> {
          waitTimer -= dt
          // Gentle bobber drift
          if (waitTimer <= 0f) {
            nextPhase = FishingPhase.BITE_ALERT
            biteTimer = 2.4f
            ripplesOut = ripplesOut + WaterRipple(xNorm = hookX, progress = 0f, maxRadiusDp = 48f)
            _hapticEvents.tryEmit(GameHapticEvent.BiteAlert)
          }
        }

        FishingPhase.BITE_ALERT -> {
          biteTimer -= dt
          if (biteTimer <= 0f) {
            // Missed the bite window
            nextPhase = FishingPhase.IDLE
            hookedFish = null
            hookDepth = 0f
            fishListOut = fishListOut.map { it.copy(interestedInHook = false) }
            banner = "Fish slipped away — tap HOOK when the bobber plunges!"
          }
        }

        FishingPhase.REELING -> {
          val targetFish = hookedFish ?: FishCatalog.species.first()
          surgeTimer -= dt
          if (surgeTimer <= 0f) {
            surging = !surging
            surgeTimer =
              if (surging) 1.0f + random.nextFloat() * 1.1f
              else 1.4f + random.nextFloat() * 1.8f
          }

          val surgeMult = if (surging) 1.75f else 1.0f
          if (current.isReelingHeld) {
            val tensionGain =
              (0.42f * targetFish.struggleStrength * surgeMult / rod.tensionControl) * dt
            tension = (tension + tensionGain).coerceIn(0f, 1f)

            val reelRate =
              (5.8f * line.reelSpeed) / (0.75f + targetFish.struggleStrength * 0.48f)
            val effectivePull = if (surging) reelRate * 0.45f else reelRate
            hookDepth = (hookDepth - effectivePull * dt).coerceAtLeast(0f)

            // Pull hook smoothly closer to the boat
            val boatHookTargetX = current.boatXNorm + 0.14f
            hookX += (boatHookTargetX - hookX) * dt * 0.55f
          } else {
            // Cool down tension when player eases off
            tension = (tension - 0.62f * dt).coerceIn(0f, 1f)
            val fishPullBack =
              targetFish.struggleStrength * (if (surging) 2.8f else 0.9f) * dt
            hookDepth = (hookDepth + fishPullBack).coerceAtMost(zone.maxDepthM)
          }

          if (tension >= 0.88f) {
            val damageRate =
              (16f + 26f * ((tension - 0.88f) / 0.12f)) * targetFish.struggleStrength
            durability = (durability - damageRate * dt).coerceAtLeast(0f)
          } else if (!current.isReelingHeld) {
            // Slight recovery when line is relaxed
            durability = (durability + 4f * dt).coerceAtMost(line.maxDurability)
          }

          if (durability <= 0f) {
            nextPhase = FishingPhase.LINE_SNAPPED
            hookedFish = null
            _hapticEvents.tryEmit(GameHapticEvent.LineSnapped)
          } else if (hookDepth <= 0.5f) {
            // Caught!
            nextPhase = FishingPhase.CATCH_RESULT
            finishCatch(targetFish)
            _hapticEvents.tryEmit(GameHapticEvent.CatchSuccess)
          }
        }

        FishingPhase.CATCH_RESULT,
        FishingPhase.LINE_SNAPPED -> Unit
      }

      current.copy(
        phase = nextPhase,
        waveTime = nextWaveTime,
        castPower = castPower,
        castChargeDirection = castDir,
        flightProgress = flightProgress,
        hookXNorm = hookX,
        hookDepthM = hookDepth,
        targetCastDepthM = targetDepth,
        waitTimerSec = waitTimer,
        biteTimerSec = biteTimer,
        lineTension = tension,
        lineDurability = durability,
        maxLineDurability = line.maxDurability,
        isFishSurging = surging,
        surgeTimerSec = surgeTimer,
        hookedFish = hookedFish,
        ripples = ripplesOut,
        bubbles = updatedBubbles,
        ambientFish = fishListOut,
        statusBanner = banner,
      )
    }
  }

  private fun finishCatch(species: FishSpecies) {
    val weightKg =
      ((species.minWeightKg + random.nextFloat() * (species.maxWeightKg - species.minWeightKg)) *
          10f)
        .roundToInt() / 10f
    val lengthCm =
      ((species.minLengthCm + random.nextFloat() * (species.maxLengthCm - species.minLengthCm)) *
          10f)
        .roundToInt() / 10f
    val sizeFactor =
      (weightKg - species.minWeightKg) /
        (species.maxWeightKg - species.minWeightKg).coerceAtLeast(0.1f)
    val coinValue = (species.baseCoins * (0.85f + sizeFactor * 0.55f)).roundToInt()

    viewModelScope.launch {
      val (isNew, isRecord) =
        repository.recordCaughtSpecies(species.id, weightKg, lengthCm)
      val active =
        ActiveCatch(
          species = species,
          weightKg = weightKg,
          lengthCm = lengthCm,
          coinValue = coinValue,
          isNewDiscovery = isNew,
          isNewRecord = isRecord,
        )
      _sim.update {
        it.copy(
          activeCatch = active,
          ambientFish = it.ambientFish.map { f -> f.copy(interestedInHook = false) },
        )
      }
    }
  }

  // --- Player Controls ---

  fun moveBoat(deltaXNorm: Float) {
    _sim.update { current ->
      if (current.phase == FishingPhase.IDLE ||
        current.phase == FishingPhase.WAITING_BITE ||
        current.phase == FishingPhase.SINKING
      ) {
        val nextBoatX = (current.boatXNorm + deltaXNorm * 0.65f).coerceIn(0.16f, 0.58f)
        val nextWorld = current.worldOffset + deltaXNorm
        current.copy(boatXNorm = nextBoatX, worldOffset = nextWorld)
      } else {
        current
      }
    }
  }

  fun onCastPressStart() {
    val progress = latestProgress
    if (progress.baitCount(progress.selectedBait) <= 0) {
      _sim.update { it.copy(statusBanner = "Out of ${progress.selectedBait.displayName}! Restock in Shop.") }
      _activeModal.value = ActiveModal.SHOP
      return
    }
    _sim.update { current ->
      if (current.phase != FishingPhase.IDLE) return@update current
      current.copy(
        phase = FishingPhase.CHARGING_CAST,
        castPower = 0.2f,
        castChargeDirection = 1f,
        statusBanner = null,
      )
    }
  }

  fun onCastRelease() {
    val current = _sim.value
    if (current.phase != FishingPhase.CHARGING_CAST) return

    val progress = latestProgress
    val zone = FishCatalog.findZone(progress.currentZoneId)
    val rod = FishCatalog.rodTier(progress.rodLevel)
    val line = FishCatalog.lineTier(progress.lineLevel)

    val maxReachableDepth = minOf(zone.maxDepthM, rod.maxDepthM)
    val targetDepth = (4f + current.castPower * (maxReachableDepth - 4f)).coerceIn(3f, maxReachableDepth)
    val landingX = (current.boatXNorm + 0.22f + current.castPower * (0.28f + rod.castDistanceBonus * 0.12f))
      .coerceIn(0.36f, 0.86f)

    viewModelScope.launch { repository.consumeSelectedBait() }

    _sim.update {
      it.copy(
        phase = FishingPhase.CASTING_FLIGHT,
        flightProgress = 0f,
        hookXNorm = landingX,
        hookDepthM = 0f,
        targetCastDepthM = targetDepth,
        lineTension = 0f,
        lineDurability = line.maxDurability,
        maxLineDurability = line.maxDurability,
      )
    }
  }

  fun onHookTap() {
    _sim.update { current ->
      if (current.phase != FishingPhase.BITE_ALERT) return@update current
      current.copy(
        phase = FishingPhase.REELING,
        lineTension = 0.26f,
        isReelingHeld = false,
        isFishSurging = false,
        surgeTimerSec = 1.6f,
      )
    }
  }

  fun setReelingHeld(held: Boolean) {
    _sim.update { current ->
      if (current.phase == FishingPhase.REELING) {
        current.copy(isReelingHeld = held)
      } else {
        current.copy(isReelingHeld = false)
      }
    }
  }

  fun cancelFishingLine() {
    _sim.update { current ->
      if (current.phase == FishingPhase.SINKING || current.phase == FishingPhase.WAITING_BITE) {
        current.copy(
          phase = FishingPhase.IDLE,
          hookDepthM = 0f,
          hookedFish = null,
          ambientFish = current.ambientFish.map { it.copy(interestedInHook = false) },
        )
      } else {
        current
      }
    }
  }

  fun resetFromLineSnap() {
    _sim.update {
      it.copy(
        phase = FishingPhase.IDLE,
        hookDepthM = 0f,
        lineTension = 0f,
        lineDurability = it.maxLineDurability,
        hookedFish = null,
        statusBanner = null,
      )
    }
  }

  fun sellActiveCatch() {
    val catch = _sim.value.activeCatch ?: return
    viewModelScope.launch {
      repository.sellCatch(catch)
      _toastMessages.tryEmit("Sold ${catch.species.name} for +${catch.coinValue} Coins")
      clearCatchOverlay()
    }
  }

  fun keepCatchInAquarium() {
    val catch = _sim.value.activeCatch ?: return
    viewModelScope.launch {
      val kept = repository.keepCatchInAquarium(catch)
      if (kept) {
        _toastMessages.tryEmit("${catch.species.name} placed in your Aquarium!")
        clearCatchOverlay()
      } else {
        _toastMessages.tryEmit("Aquarium is full! Expand capacity in Shop or sell.")
      }
    }
  }

  fun releaseActiveCatch() {
    val catch = _sim.value.activeCatch ?: return
    viewModelScope.launch {
      repository.releaseCatchBonus()
      _toastMessages.tryEmit("Released ${catch.species.name} (+5 Coins, +1 Tide Worm)")
      clearCatchOverlay()
    }
  }

  private fun clearCatchOverlay() {
    _sim.update {
      it.copy(
        phase = FishingPhase.IDLE,
        activeCatch = null,
        hookedFish = null,
        hookDepthM = 0f,
        lineTension = 0f,
      )
    }
  }

  fun dismissBanner() {
    _sim.update { it.copy(statusBanner = null) }
  }

  // --- Modals, Upgrades, Zones & Time ---

  fun openModal(modal: ActiveModal) {
    _activeModal.value = modal
  }

  fun closeModal() {
    _activeModal.value = ActiveModal.NONE
  }

  fun selectBait(type: BaitType) {
    viewModelScope.launch { repository.selectBait(type) }
  }

  fun buyBait(type: BaitType) {
    viewModelScope.launch {
      val ok = repository.buyBait(type)
      if (ok) {
        repository.selectBait(type)
        _toastMessages.tryEmit("Bought +${type.packQuantity} ${type.displayName}")
      } else {
        _toastMessages.tryEmit("Not enough coins")
      }
    }
  }

  fun upgradeRod() {
    viewModelScope.launch {
      if (repository.upgradeRod()) {
        _toastMessages.tryEmit("Fishing rod upgraded!")
      } else {
        _toastMessages.tryEmit("Not enough coins")
      }
    }
  }

  fun upgradeLine() {
    viewModelScope.launch {
      if (repository.upgradeLine()) {
        val nextDur = FishCatalog.lineTier(latestProgress.lineLevel + 1).maxDurability
        _sim.update { it.copy(maxLineDurability = nextDur, lineDurability = nextDur) }
        _toastMessages.tryEmit("Fishing line upgraded!")
      } else {
        _toastMessages.tryEmit("Not enough coins")
      }
    }
  }

  fun upgradeBoat() {
    viewModelScope.launch {
      if (repository.upgradeBoat()) {
        _toastMessages.tryEmit("Boat upgraded! Check Sea Chart for new waters.")
      } else {
        _toastMessages.tryEmit("Not enough coins")
      }
    }
  }

  fun expandAquarium() {
    viewModelScope.launch {
      if (repository.expandAquarium()) {
        _toastMessages.tryEmit("Aquarium capacity expanded (+4 slots)!")
      } else {
        _toastMessages.tryEmit("Not enough coins or max capacity reached")
      }
    }
  }

  fun claimAquariumCoins() {
    val earned = uiState.value.pendingAquariumCoins
    if (earned <= 0L) return
    viewModelScope.launch {
      repository.claimAquariumCoins(earned)
      _toastMessages.tryEmit("Collected +$earned Coins from Aquarium")
    }
  }

  fun sellAquariumSpecimen(item: AquariumFishItem) {
    val sp = FishCatalog.findSpecies(item.speciesId) ?: return
    val sellVal = (sp.baseCoins * 0.85f).roundToInt().toLong().coerceAtLeast(10L)
    viewModelScope.launch {
      repository.sellAquariumFish(item, sellVal)
      _toastMessages.tryEmit("Sold ${sp.name} for +$sellVal Coins")
    }
  }

  fun selectOrUnlockZone(zoneId: String) {
    viewModelScope.launch {
      val ok = repository.selectOrUnlockZone(zoneId)
      if (ok) {
        val zone = FishCatalog.findZone(zoneId)
        val freshSchool = FishSpawner.createAmbientSchool(zoneId, latestProgress.dayTimeProgress, 11, random)
        _sim.update {
          it.copy(
            phase = FishingPhase.IDLE,
            hookDepthM = 0f,
            hookedFish = null,
            ambientFish = freshSchool,
          )
        }
        _activeModal.value = ActiveModal.NONE
        _toastMessages.tryEmit("Sailed to ${zone.name}")
      } else {
        _toastMessages.tryEmit("Upgrade Boat or earn more coins to unlock")
      }
    }
  }

  fun advanceDayTime() {
    val next = (latestProgress.dayTimeProgress + 0.22f) % 1f
    latestProgress = latestProgress.copy(dayTimeProgress = next)
    viewModelScope.launch { repository.saveDayTimeProgress(next) }
  }
}

class FishingViewModelFactory(private val repository: GameRepository) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(FishingViewModel::class.java)) {
      return FishingViewModel(repository) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}
