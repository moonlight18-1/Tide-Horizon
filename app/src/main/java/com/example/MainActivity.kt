package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.catalog.FishCatalog
import com.example.data.local.GameDatabase
import com.example.data.local.PlayerPreferencesStore
import com.example.data.repository.GameRepository
import com.example.ui.components.FishingOceanCanvas
import com.example.ui.screens.AquariumModalSheet
import com.example.ui.screens.FishingHudOverlay
import com.example.ui.screens.JournalModalSheet
import com.example.ui.screens.SeaChartModalSheet
import com.example.ui.screens.ShopModalSheet
import com.example.ui.theme.TideHorizonTheme
import com.example.ui.viewmodel.ActiveModal
import com.example.ui.viewmodel.FishingViewModel
import com.example.ui.viewmodel.FishingViewModelFactory
import com.example.ui.viewmodel.GameHapticEvent

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = GameDatabase.getInstance(applicationContext)
    val prefsStore = PlayerPreferencesStore(applicationContext)
    val repository = GameRepository(database.fishingDao(), prefsStore)
    val factory = FishingViewModelFactory(repository)

    setContent {
      TideHorizonTheme {
        val fishingViewModel: FishingViewModel = viewModel(factory = factory)
        TideHorizonApp(viewModel = fishingViewModel)
      }
    }
  }
}

@Composable
fun TideHorizonApp(viewModel: FishingViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val haptics = LocalHapticFeedback.current

  LaunchedEffect(viewModel) {
    viewModel.hapticEvents.collect { event ->
      when (event) {
        GameHapticEvent.BiteAlert,
        GameHapticEvent.CatchSuccess,
        GameHapticEvent.LineSnapped -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        GameHapticEvent.CastSplash -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.toastMessages.collect { message ->
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message)
    }
  }

  BackHandler(enabled = uiState.activeModal != ActiveModal.NONE) {
    viewModel.closeModal()
  }

  val zone = FishCatalog.findZone(uiState.progress.currentZoneId)

  Scaffold(
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.navigationBarsPadding(),
      )
    },
    content = { _ ->
      Box(modifier = Modifier.fillMaxSize()) {
        FishingOceanCanvas(
          sim = uiState.sim,
          progress = uiState.progress,
          zone = zone,
          onBoatDrag = viewModel::moveBoat,
          modifier = Modifier.fillMaxSize(),
        )

        FishingHudOverlay(
          uiState = uiState,
          onAdvanceTime = viewModel::advanceDayTime,
          onOpenModal = viewModel::openModal,
          onCastStart = viewModel::onCastPressStart,
          onCastRelease = viewModel::onCastRelease,
          onHookTap = viewModel::onHookTap,
          onReelHeld = viewModel::setReelingHeld,
          onCancelLine = viewModel::cancelFishingLine,
          onDismissBanner = viewModel::dismissBanner,
          onResetLineSnap = viewModel::resetFromLineSnap,
          onSellCatch = viewModel::sellActiveCatch,
          onKeepCatch = viewModel::keepCatchInAquarium,
          onReleaseCatch = viewModel::releaseActiveCatch,
          modifier = Modifier.fillMaxSize(),
        )
      }

      when (uiState.activeModal) {
        ActiveModal.SHOP ->
          ShopModalSheet(
            progress = uiState.progress,
            onDismiss = viewModel::closeModal,
            onUpgradeRod = viewModel::upgradeRod,
            onUpgradeLine = viewModel::upgradeLine,
            onUpgradeBoat = viewModel::upgradeBoat,
            onExpandAquarium = viewModel::expandAquarium,
            onBuyBait = viewModel::buyBait,
            onSelectBait = viewModel::selectBait,
          )
        ActiveModal.AQUARIUM ->
          AquariumModalSheet(
            progress = uiState.progress,
            aquariumFish = uiState.aquariumFish,
            pendingCoins = uiState.pendingAquariumCoins,
            coinsPerMin = uiState.aquariumCoinsPerMin,
            onDismiss = viewModel::closeModal,
            onCollectCoins = viewModel::claimAquariumCoins,
            onSellSpecimen = viewModel::sellAquariumSpecimen,
          )
        ActiveModal.JOURNAL ->
          JournalModalSheet(
            caughtRecords = uiState.caughtRecords,
            totalCaughtCount = uiState.progress.totalFishCaught,
            onDismiss = viewModel::closeModal,
          )
        ActiveModal.SEA_CHART ->
          SeaChartModalSheet(
            progress = uiState.progress,
            onDismiss = viewModel::closeModal,
            onSelectOrUnlockZone = viewModel::selectOrUnlockZone,
          )
        ActiveModal.NONE -> Unit
      }
    },
  )
}
