package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.manager.AdManager
import com.example.game.manager.BillingManager
import com.example.game.manager.GameManager
import com.example.game.model.AppScreen
import com.example.ui.components.DailyRewardsDialog
import com.example.ui.components.LocalAdManager
import com.example.ui.components.LocalBillingManager
import com.example.ui.components.ModeSelectDialog
import com.example.ui.components.RewardClaimDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.ToastBanner
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.MegaFusionTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val gameManager: GameManager by viewModels()
    private lateinit var adManager: AdManager
    private lateinit var billingManager: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        adManager = AdManager(applicationContext).apply {
            setAdsDisabled(gameManager.progress.value.adsRemoved)
        }
        billingManager = BillingManager(
            appContext = applicationContext,
            isPurchaseProcessed = { token -> gameManager.isPurchaseTokenProcessed(token) },
            onGrantPurchase = { product, qty, token ->
                gameManager.grantInAppPurchase(product, qty, token)
            },
            onRestoreRemoveAds = { gameManager.restoreRemoveAdsEntitlement() },
            onStatusMessage = { msg -> gameManager.showBillingMessage(msg) }
        )
        setContent {
            val progress by gameManager.progress.collectAsStateWithLifecycle()
            LaunchedEffect(progress.adsRemoved) {
                adManager.setAdsDisabled(progress.adsRemoved)
            }
            LaunchedEffect(Unit) {
                // Allow first Compose frame and Window SurfaceSyncGroup transaction to complete first
                withFrameNanos { }
                delay(200L)
                adManager.initialize(
                    onPauseAudio = { gameManager.audioManager.onPause() },
                    onResumeAudio = { gameManager.audioManager.onResume() }
                )
                billingManager.startConnection()
            }
            MegaFusionTheme {
                CompositionLocalProvider(
                    LocalAdManager provides adManager,
                    LocalBillingManager provides billingManager
                ) {
                    MegaFusionAppRoot(gameManager = gameManager)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        gameManager.onAppResumed()
        billingManager.onResume()
    }

    override fun onPause() {
        super.onPause()
        gameManager.onAppPaused()
    }

    override fun onDestroy() {
        super.onDestroy()
        adManager.release()
        billingManager.release()
    }
}

@Composable
fun MegaFusionAppRoot(gameManager: GameManager) {
    val uiState by gameManager.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = uiState.currentScreen,
            label = "screen_crossfade"
        ) { screen ->
            when (screen) {
                AppScreen.MENU -> MainMenuScreen(gameManager)
                AppScreen.GAMEPLAY -> GameplayScreen(gameManager)
                AppScreen.COLLECTION -> CollectionScreen(gameManager)
                AppScreen.MISSIONS -> MissionsScreen(gameManager)
                AppScreen.LEADERBOARD -> LeaderboardScreen(gameManager)
                AppScreen.SHOP -> ShopScreen(gameManager)
            }
        }

        // Modal overlays
        if (uiState.showModeSelectSheet) {
            ModeSelectDialog(gameManager)
        }
        if (uiState.showDailyRewardsDialog) {
            DailyRewardsDialog(gameManager)
        }
        if (uiState.showSettingsDialog) {
            SettingsDialog(gameManager)
        }
        uiState.lastRewardClaim?.let { summary ->
            RewardClaimDialog(
                summary = summary,
                onDismiss = { gameManager.dismissRewardPopup() }
            )
        }

        // Transient notification pill
        AnimatedVisibility(
            visible = uiState.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            uiState.toastMessage?.let { msg ->
                ToastBanner(message = msg)
            }
        }
    }
}
