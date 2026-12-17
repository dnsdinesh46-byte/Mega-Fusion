package com.example.ui.screens

import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.manager.AdManager
import com.example.game.manager.CharacterManager
import com.example.game.manager.GameManager
import com.example.game.manager.PhysicsManager
import com.example.game.manager.ProgressionManager
import com.example.game.model.AppScreen
import com.example.game.model.GameMode
import com.example.game.model.GameOverReason
import com.example.game.model.GameSnapshot
import com.example.game.model.PowerUpType
import com.example.ui.components.CreatureAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.JuicyGameButton
import com.example.ui.components.LevelBadgePill
import com.example.ui.components.LocalAdManager
import com.example.ui.components.PowerUpTileButton
import com.example.ui.components.drawCreature
import com.example.ui.components.findActivity
import com.example.ui.components.rememberDropCreatureBitmaps
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.FusionCyan
import com.example.ui.theme.FusionDeepViolet
import com.example.ui.theme.FusionMagenta
import com.example.ui.theme.FusionMint
import com.example.ui.theme.FusionPurple
import com.example.ui.theme.FusionSunGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameplayScreen(gameManager: GameManager) {
    val snapshot by gameManager.snapshot.collectAsStateWithLifecycle()
    val progress by gameManager.progress.collectAsStateWithLifecycle()
    val theme = CharacterManager.themeById(progress.selectedThemeId)
    val context = LocalContext.current
    val activity = context.findActivity()
    val adManager = LocalAdManager.current
    var adBonusClaimedThisRun by remember { mutableStateOf(false) }

    LaunchedEffect(snapshot.isGameOver) {
        if (snapshot.isGameOver) {
            adManager?.recordMatchCompleted()
            adBonusClaimedThisRun = false
        }
    }

    // Dedicated frame clock isolated from HUD recompositions
    var animTimeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameTimeNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                    animTimeSec += dt
                    gameManager.tickFrame(dt)
                }
                lastNanos = frameTimeNanos
            }
        }
    }

    BackHandler {
        gameManager.handleBackPress()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FusionDeepViolet)
    ) {
        // Rich full-bleed themed artwork backdrop
        Image(
            painter = painterResource(id = theme.bgDrawableRes),
            contentDescription = stringResource(R.string.cd_game_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x5512052E), Color(0x1E12052E), Color(0x8812052E))
                    )
                )
        )

        if (snapshot.slowMoRemaining > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(5.dp, FusionSunGold.copy(alpha = 0.78f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- SIMPLE, COLORFUL TOP BAR ----
            GameplayTopBar(
                snapshot = snapshot,
                level = progress.level,
                xpFraction = ProgressionManager.levelProgressFraction(progress),
                onPause = { gameManager.pauseGame() },
                onSettings = { gameManager.openSettings() }
            )

            Spacer(Modifier.height(6.dp))

            // ---- MODE / COMBO + NEXT CREATURE ROW ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ModeAndComboStrip(
                    snapshot = snapshot,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                NextCreatureBubble(
                    nextStage = snapshot.nextStage,
                    skinId = progress.selectedSkinId
                )
            }

            Spacer(Modifier.height(6.dp))

            // ---- MAIN 3D GLASS BOX ARENA (WIDE & PROPORTIONAL) ----
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val aspect = PhysicsManager.WORLD_WIDTH / PhysicsManager.WORLD_HEIGHT
                val boxWidth = minOf(maxWidth, maxHeight * aspect)
                val boxHeight = boxWidth / aspect
                Box(
                    modifier = Modifier.size(width = boxWidth, height = boxHeight)
                ) {
                    FusionArenaCanvas(
                        gameManager = gameManager,
                        currentStage = snapshot.currentStage,
                        canDrop = snapshot.canDrop,
                        isGameOver = snapshot.isGameOver,
                        isHammerMode = snapshot.isHammerMode,
                        skinId = progress.selectedSkinId,
                        containerTint = theme.containerTint,
                        containerBorder = theme.containerBorder,
                        floorColor = theme.floorColor,
                        timeProvider = { animTimeSec }
                    )

                    if (snapshot.isHammerMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(DangerRed)
                                .border(2.dp, Color.White, RoundedCornerShape(50))
                                .padding(horizontal = 16.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "TAP A CREATURE TO SMASH!",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }

                    this@Column.AnimatedVisibility(
                        visible = snapshot.comboCallout != null,
                        enter = scaleIn(spring(dampingRatio = 0.55f)) + fadeIn(),
                        exit = scaleOut() + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 56.dp)
                    ) {
                        snapshot.comboCallout?.let { callout ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(FusionMagenta, FusionSunGold, FusionCyan)))
                                    .border(2.dp, Color.White, RoundedCornerShape(50))
                                    .padding(horizontal = 20.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = callout,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = FusionDeepViolet
                                )
                            }
                        }
                    }

                    this@Column.AnimatedVisibility(
                        visible = snapshot.completedQuestBanner != null,
                        enter = slideInVertically { -it } + fadeIn(),
                        exit = slideOutVertically { -it } + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        snapshot.completedQuestBanner?.let { questTitle ->
                            Row(
                                modifier = Modifier
                                    .testTag("gameplay_quest_complete_banner")
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Brush.horizontalGradient(listOf(FusionMint, FusionCyan)))
                                    .border(2.dp, Color.White, RoundedCornerShape(24.dp))
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Flag, contentDescription = null, tint = FusionDeepViolet, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "QUEST COMPLETE!",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = FusionDeepViolet
                                    )
                                    Text(
                                        text = questTitle,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = FusionDeepViolet
                                    )
                                }
                            }
                        }
                    }

                    this@Column.AnimatedVisibility(
                        visible = snapshot.newlyUnlockedStageBanner != null,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    ) {
                        snapshot.newlyUnlockedStageBanner?.let { stageIdx ->
                            val def = CharacterManager.get(stageIdx)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xF02B1161), Color(0xF0591775))))
                                    .border(2.dp, FusionSunGold, RoundedCornerShape(24.dp))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CreatureAvatar(
                                    stage = stageIdx,
                                    skinId = progress.selectedSkinId,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "NEW EVOLUTION!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FusionSunGold
                                    )
                                    Text(
                                        text = "${def.name} • Lv.${stageIdx + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // ---- COMPACT EVOLUTION LADDER ----
            EvolutionMiniStrip(
                highestStageInRun = snapshot.highestStage,
                discoveredStages = progress.discoveredStages,
                skinId = progress.selectedSkinId
            )

            Spacer(Modifier.height(6.dp))

            // ---- COLORFUL POWER-UP DECK ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PowerUpTileButton(
                    title = "Smash",
                    icon = Icons.Rounded.Gavel,
                    charges = snapshot.powerUpCharges[PowerUpType.HAMMER] ?: 0,
                    coinCost = PowerUpType.HAMMER.coinRefillCost,
                    isActive = snapshot.isHammerMode,
                    accentColor = Color(0xFFFF6E6E),
                    testTag = "powerup_hammer",
                    onClick = { gameManager.activatePowerUp(PowerUpType.HAMMER) },
                    modifier = Modifier.weight(1f)
                )
                PowerUpTileButton(
                    title = "Swap",
                    icon = Icons.Rounded.SwapHoriz,
                    charges = snapshot.powerUpCharges[PowerUpType.SWAP] ?: 0,
                    coinCost = PowerUpType.SWAP.coinRefillCost,
                    isActive = false,
                    accentColor = FusionCyan,
                    testTag = "powerup_swap",
                    onClick = { gameManager.activatePowerUp(PowerUpType.SWAP) },
                    modifier = Modifier.weight(1f)
                )
                PowerUpTileButton(
                    title = "Shuffle",
                    icon = Icons.Rounded.Shuffle,
                    charges = snapshot.powerUpCharges[PowerUpType.SHUFFLE] ?: 0,
                    coinCost = PowerUpType.SHUFFLE.coinRefillCost,
                    isActive = false,
                    accentColor = FusionMint,
                    testTag = "powerup_shuffle",
                    onClick = { gameManager.activatePowerUp(PowerUpType.SHUFFLE) },
                    modifier = Modifier.weight(1f)
                )
                PowerUpTileButton(
                    title = if (snapshot.slowMoRemaining > 0f) "${snapshot.slowMoRemaining.roundToInt()}s" else "Slow",
                    icon = Icons.Rounded.HourglassBottom,
                    charges = snapshot.powerUpCharges[PowerUpType.SLOW_MO] ?: 0,
                    coinCost = PowerUpType.SLOW_MO.coinRefillCost,
                    isActive = snapshot.slowMoRemaining > 0f,
                    accentColor = FusionSunGold,
                    testTag = "powerup_slowmo",
                    onClick = { gameManager.activatePowerUp(PowerUpType.SLOW_MO) },
                    modifier = Modifier.weight(1f)
                )
                PowerUpTileButton(
                    title = "Fuse",
                    icon = Icons.Rounded.Bolt,
                    charges = snapshot.powerUpCharges[PowerUpType.MEGA_MERGE] ?: 0,
                    coinCost = PowerUpType.MEGA_MERGE.coinRefillCost,
                    isActive = false,
                    accentColor = FusionMagenta,
                    testTag = "powerup_megamerge",
                    onClick = { gameManager.activatePowerUp(PowerUpType.MEGA_MERGE) },
                    modifier = Modifier.weight(1f)
                )
                GlassIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_restart),
                    onClick = { gameManager.restartGame() },
                    testTag = "gameplay_restart_button",
                    size = 48.dp
                )
            }
        }

        if (snapshot.isPaused && !snapshot.isGameOver) {
            PauseOverlay(
                score = snapshot.score,
                modeTitle = snapshot.mode.title,
                onResume = { gameManager.resumeGame() },
                onRestart = { gameManager.restartGame() },
                onHome = { gameManager.quitToMenu() }
            )
        }

        if (snapshot.isGameOver) {
            val hasRewards = ProgressionManager.hasClaimableRewards(progress)
            GameOverOverlay(
                snapshot = snapshot,
                skinId = progress.selectedSkinId,
                hasClaimableRewards = hasRewards,
                showAdBonusButton = adManager != null && !adBonusClaimedThisRun,
                onWatchBonusAd = {
                    adManager?.showRewardedOrInterstitial(
                        activity = activity,
                        preferRewardedInterstitial = true,
                        onRewardEarned = { coins ->
                            adBonusClaimedThisRun = true
                            gameManager.grantAdRewardCoins(coins, "Match Bonus Coins")
                        },
                        onUnavailable = { gameManager.showAdUnavailableMessage() }
                    )
                },
                onClaimRewards = {
                    if (ProgressionManager.canClaimDailyReward(progress)) {
                        gameManager.openDailyRewards()
                    } else {
                        gameManager.navigateTo(AppScreen.MISSIONS)
                    }
                },
                onRetry = {
                    if (adManager != null) {
                        adManager.showInterstitialIfReady(activity) { gameManager.restartGame() }
                    } else {
                        gameManager.restartGame()
                    }
                },
                onHome = {
                    if (adManager != null) {
                        adManager.showInterstitialIfReady(activity) { gameManager.quitToMenu() }
                    } else {
                        gameManager.quitToMenu()
                    }
                },
                onShare = {
                    val highestDef = CharacterManager.get(snapshot.highestStage)
                    val shareText = "I scored ${snapshot.score} in Mega Fusion: Drop Swipe Merge (${snapshot.mode.title}) and evolved ${highestDef.name} with a ${snapshot.bestCombo}x combo! Can you beat my score?"
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Mega Fusion Score"))
                }
            )
        }
    }
}

@Composable
private fun GameplayTopBar(
    snapshot: GameSnapshot,
    level: Int,
    xpFraction: Float,
    onPause: () -> Unit,
    onSettings: () -> Unit
) {
    val scorePop by animateFloatAsState(
        targetValue = if (snapshot.comboCount >= 2) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "score_pop"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        LevelBadgePill(level = level, xpFraction = xpFraction)

        Row(
            modifier = Modifier
                .scale(scorePop)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xDD28105C), Color(0xDD1A0B3E))))
                .border(
                    width = 1.8.dp,
                    brush = Brush.horizontalGradient(listOf(FusionCyan, FusionSunGold, FusionMagenta)),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.label_score),
                    style = MaterialTheme.typography.labelSmall,
                    color = FusionSunGold
                )
                Text(
                    text = snapshot.score.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                    color = Color.White,
                    modifier = Modifier.testTag("gameplay_score_text")
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(Color.White.copy(alpha = 0.25f))
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.label_best),
                    style = MaterialTheme.typography.labelSmall,
                    color = FusionCyan
                )
                Text(
                    text = snapshot.bestScore.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassIconButton(
                icon = Icons.Rounded.Pause,
                contentDescription = stringResource(R.string.cd_pause),
                onClick = onPause,
                testTag = "gameplay_pause_button",
                size = 48.dp
            )
            GlassIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                onClick = onSettings,
                testTag = "gameplay_settings_button",
                size = 48.dp
            )
        }
    }
}

@Composable
private fun ModeAndComboStrip(
    snapshot: GameSnapshot,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val challenge = snapshot.challengeStage
        val badgeText = when {
            challenge != null -> {
                val dropsPart = challenge.maxDrops?.let { " • ${(it - snapshot.totalDrops).coerceAtLeast(0)} left" } ?: ""
                val timePart = challenge.timeLimitSeconds?.let { " • ${snapshot.timeRemainingSeconds.roundToInt()}s" } ?: ""
                "${challenge.title.substringAfter(": ")}$dropsPart$timePart"
            }
            snapshot.mode == GameMode.TIME_CHALLENGE || snapshot.mode == GameMode.FEVER_BLITZ -> {
                val secs = snapshot.timeRemainingSeconds.roundToInt()
                val prefix = if (snapshot.mode == GameMode.FEVER_BLITZ) "FEVER" else "TIME"
                "$prefix %d:%02d".format(secs / 60, secs % 60)
            }
            else -> snapshot.mode.title.uppercase()
        }

        val urgent = (snapshot.mode == GameMode.TIME_CHALLENGE || snapshot.mode == GameMode.FEVER_BLITZ || challenge?.timeLimitSeconds != null) &&
            snapshot.timeRemainingSeconds in 0.1f..15f

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (urgent) DangerRed.copy(alpha = 0.88f) else Color(0xCC210E4B))
                .border(1.4.dp, Color(snapshot.mode.accentHex).copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (snapshot.mode == GameMode.TIME_CHALLENGE || snapshot.mode == GameMode.FEVER_BLITZ || challenge?.timeLimitSeconds != null) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1
            )
        }

        if (snapshot.comboCount >= 2) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(FusionMagenta, FusionSunGold)))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COMBO x${snapshot.comboCount}",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = FusionDeepViolet
                )
            }
        }
    }
}

@Composable
private fun NextCreatureBubble(
    nextStage: Int,
    skinId: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xDD2A135C), Color(0xDD1A0B3D))))
            .border(1.6.dp, FusionCyan.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.label_next),
            style = MaterialTheme.typography.labelSmall,
            color = FusionCyan
        )
        Spacer(Modifier.width(6.dp))
        CreatureAvatar(
            stage = nextStage,
            skinId = skinId,
            modifier = Modifier.size(42.dp)
        )
    }
}

/**
 * Isolated 60/120 FPS Canvas with unified zero-lag touch-and-release controls,
 * predictive drop landing ring, prism glass walls, and native-Canvas floating score popups.
 */
@Composable
private fun FusionArenaCanvas(
    gameManager: GameManager,
    currentStage: Int,
    canDrop: Boolean,
    isGameOver: Boolean,
    isHammerMode: Boolean,
    skinId: String,
    containerTint: Color,
    containerBorder: Color,
    floorColor: Color,
    timeProvider: () -> Float
) {
    val worldW = PhysicsManager.WORLD_WIDTH
    val worldH = PhysicsManager.WORLD_HEIGHT
    val dropBitmaps = rememberDropCreatureBitmaps()

    // Reusable Paint objects for zero-GC floating score text rendering directly inside Canvas
    val scoreFillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val scoreStrokePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            color = 0xEE180838.toInt()
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fusion_arena_canvas")
            .pointerInput(isHammerMode) {
                // Single unified zero-lag gesture loop (0ms tap OR smooth horizontal drag & release!)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downWx = (down.position.x / size.width) * worldW
                    val downWy = (down.position.y / size.height) * worldH

                    if (isHammerMode) {
                        gameManager.handleContainerTapForHammer(downWx, downWy)
                        return@awaitEachGesture
                    }

                    var lastWx = downWx
                    gameManager.updateAimX(lastWx)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastWx = (change.position.x / size.width) * worldW
                        gameManager.updateAimX(lastWx)
                        if (!change.pressed) {
                            gameManager.dropCurrentCreature(lastWx)
                            break
                        }
                        change.consume()
                    }
                }
            }
    ) {
        // Read renderTick ONLY inside Canvas DrawScope so ONLY draw invalidates at 60/120 FPS!
        @Suppress("UNUSED_VARIABLE")
        val tick = gameManager.renderTick
        val timeSec = timeProvider()
        val bodies = gameManager.liveBodies
        val particles = gameManager.liveParticles
        val shockwaves = gameManager.liveShockwaves
        val fusionArcs = gameManager.liveFusionArcs
        val floatingScores = gameManager.liveFloatingScores
        val smoothAimX = gameManager.liveSmoothAimX
        val shake = gameManager.liveScreenShake
        val dangerProgress = gameManager.liveDangerProgress

        val sx = size.width / worldW
        val sy = size.height / worldH
        val s = minOf(sx, sy)
        val corner = CornerRadius(32f * s, 32f * s)

        val shakeX = if (shake > 0.4f) (Random.nextFloat() * 2f - 1f) * shake * s else 0f
        val shakeY = if (shake > 0.4f) (Random.nextFloat() * 2f - 1f) * shake * s else 0f

        translate(left = shakeX, top = shakeY) {
            // 1. Glossy frosted glass container fill
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        containerTint.copy(alpha = 0.24f),
                        containerTint.copy(alpha = 0.44f),
                        floorColor.copy(alpha = 0.50f)
                    )
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = corner
            )

            // Side specular glass reflections
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.White.copy(alpha = 0.16f)
                    )
                ),
                topLeft = Offset(6f * s, 6f * s),
                size = Size(size.width - 12f * s, size.height - 12f * s),
                cornerRadius = corner
            )

            // 2. Danger / Overflow line
            val dangerY = PhysicsManager.DANGER_LINE_Y * sy
            val dangerActive = dangerProgress > 0.05f
            val lineAlpha = if (dangerActive) 0.55f + 0.45f * sin(timeSec * 14f) else 0.36f
            val dangerColor = if (dangerActive) DangerRed.copy(alpha = lineAlpha.coerceIn(0.3f, 1f)) else Color.White.copy(alpha = 0.4f)

            drawLine(
                color = dangerColor,
                start = Offset(18f * s, dangerY),
                end = Offset(size.width - 18f * s, dangerY),
                strokeWidth = (if (dangerActive) 5f else 3f) * s,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f * s, 12f * s), phase = timeSec * 32f)
            )

            if (dangerActive) {
                drawRoundRect(
                    color = DangerRed.copy(alpha = 0.85f),
                    topLeft = Offset(20f * s, dangerY - 12f * s),
                    size = Size((size.width - 40f * s) * dangerProgress, 7f * s),
                    cornerRadius = CornerRadius(4f * s, 4f * s)
                )
            }

            // 3. Smooth drop guide + predictive landing ring + held creature
            if (canDrop && !isGameOver && !isHammerMode) {
                val def = CharacterManager.get(currentStage)
                val aimPx = smoothAimX * sx
                val spawnPy = PhysicsManager.SPAWN_Y * sy
                val landWorldY = gameManager.physicsManager.predictLandingY(bodies, smoothAimX, def.radius)
                val landPy = landWorldY * sy

                // Soft glowing drop beam
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(def.primaryColor.copy(alpha = 0.72f), Color.White.copy(alpha = 0.14f)),
                        startY = spawnPy,
                        endY = landPy
                    ),
                    start = Offset(aimPx, spawnPy + def.radius * s * 0.75f),
                    end = Offset(aimPx, landPy),
                    strokeWidth = 3.5f * s,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f * s, 10f * s))
                )

                // Predictive ghost landing target ring!
                drawCircle(
                    color = def.primaryColor.copy(alpha = 0.24f),
                    radius = def.radius * s * 0.96f,
                    center = Offset(aimPx, landPy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.58f),
                    radius = def.radius * s * 0.96f,
                    center = Offset(aimPx, landPy),
                    style = Stroke(width = 2.4f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * s, 8f * s)))
                )

                // Held floating creature
                val bobOffset = sin(timeSec * 4.5f) * 3.5f * s
                drawCreature(
                    stage = currentStage,
                    center = Offset(aimPx, spawnPy + bobOffset),
                    radius = def.radius * s,
                    angleRad = sin(timeSec * 2.5f) * 0.05f,
                    scaleX = 1f,
                    scaleY = 1f,
                    skinId = skinId,
                    blinkPhase = timeSec,
                    excitedGlow = 0f,
                    timeSec = timeSec,
                    creatureBitmaps = dropBitmaps
                )
            }

            // 4. All physics creatures
            for (i in bodies.indices) {
                val b = bodies[i]
                val cx = b.x * sx
                val cy = b.y * sy
                val rPx = b.radius * s * b.scalePop

                drawCreature(
                    stage = b.stage,
                    center = Offset(cx, cy),
                    radius = rPx,
                    angleRad = b.angle,
                    scaleX = b.squashX,
                    scaleY = b.squashY,
                    skinId = skinId,
                    blinkPhase = b.blinkPhase,
                    excitedGlow = b.excitedGlow,
                    timeSec = timeSec,
                    creatureBitmaps = dropBitmaps
                )

                if (isHammerMode) {
                    val pulse = 1f + sin(timeSec * 9f) * 0.08f
                    drawCircle(
                        color = DangerRed.copy(alpha = 0.92f),
                        radius = rPx * 1.08f * pulse,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.5f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * s, 8f * s)))
                    )
                }
            }

            // 5. Mega Merge lightning arcs
            for (i in fusionArcs.indices) {
                val arc = fusionArcs[i]
                val alpha = (arc.life / arc.maxLife).coerceIn(0f, 1f)
                val p1 = Offset(arc.x1 * sx, arc.y1 * sy)
                val p2 = Offset(arc.x2 * sx, arc.y2 * sy)
                val mid = Offset((p1.x + p2.x) * 0.5f + sin(timeSec * 40f) * 18f * s, (p1.y + p2.y) * 0.5f)
                val bolt = Path().apply {
                    moveTo(p1.x, p1.y)
                    lineTo(mid.x, mid.y)
                    lineTo(p2.x, p2.y)
                }
                drawPath(bolt, arc.color.copy(alpha = alpha), style = Stroke(width = 8f * s, cap = StrokeCap.Round))
                drawPath(bolt, Color.White.copy(alpha = alpha), style = Stroke(width = 3.5f * s, cap = StrokeCap.Round))
            }

            // 6. Shockwave rings
            for (i in shockwaves.indices) {
                val ring = shockwaves[i]
                val t = 1f - (ring.life / ring.maxLife).coerceIn(0f, 1f)
                val radius = (ring.startRadius + (ring.endRadius - ring.startRadius) * t) * s
                drawCircle(
                    color = ring.color.copy(alpha = (1f - t) * 0.85f),
                    radius = radius,
                    center = Offset(ring.x * sx, ring.y * sy),
                    style = Stroke(width = (7f * (1f - t) + 1.5f) * s)
                )
            }

            // 7. Confetti & star burst particles
            for (i in particles.indices) {
                val p = particles[i]
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                val pos = Offset(p.x * sx, p.y * sy)
                val pSize = p.size * s * (0.5f + 0.5f * alpha)
                if (p.isStar) {
                    rotate(p.rotation, pos) {
                        drawStarShape(pos, pSize * 1.25f, p.color.copy(alpha = alpha))
                    }
                } else {
                    drawCircle(p.color.copy(alpha = alpha), pSize, pos)
                }
            }

            // 8. Floating score popups drawn directly onto native Canvas (zero Compose overhead!)
            val nativeCanvas = drawContext.canvas.nativeCanvas
            for (i in floatingScores.indices) {
                val f = floatingScores[i]
                val alpha = ((f.life / f.maxLife).coerceIn(0f, 1f) * 255f).toInt()
                val fx = (f.x * sx).coerceIn(48f * s, size.width - 48f * s)
                val fy = (f.y * sy).coerceIn(36f * s, size.height - 36f * s)
                val textSizePx = 28f * s * f.scale

                scoreStrokePaint.textSize = textSizePx
                scoreStrokePaint.strokeWidth = 6f * s
                scoreStrokePaint.alpha = alpha

                scoreFillPaint.textSize = textSizePx
                scoreFillPaint.color = f.color.toArgb()
                scoreFillPaint.alpha = alpha

                nativeCanvas.drawText(f.text, fx, fy, scoreStrokePaint)
                nativeCanvas.drawText(f.text, fx, fy, scoreFillPaint)

                if (f.subText.isNotEmpty()) {
                    val subSize = 18f * s
                    scoreStrokePaint.textSize = subSize
                    scoreStrokePaint.strokeWidth = 4f * s
                    scoreFillPaint.textSize = subSize
                    scoreFillPaint.color = FusionSunGold.toArgb()
                    scoreFillPaint.alpha = alpha
                    nativeCanvas.drawText(f.subText, fx, fy + 22f * s, scoreStrokePaint)
                    nativeCanvas.drawText(f.subText, fx, fy + 22f * s, scoreFillPaint)
                }
            }

            // 9. Unique Rainbow Prism Glass Container Border
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(FusionCyan, containerBorder, FusionSunGold, FusionMagenta, containerBorder)
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = corner,
                style = Stroke(width = 5.5f * s)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.6f),
                topLeft = Offset(3.5f * s, 3.5f * s),
                size = Size(size.width - 7f * s, size.height - 7f * s),
                cornerRadius = corner,
                style = Stroke(width = 1.8f * s)
            )
        }
    }
}

private fun DrawScope.drawStarShape(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val inner = outerRadius * 0.45f
    val path = Path()
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) outerRadius else inner
        val angle = (i * PI / 4.0).toFloat()
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

@Composable
private fun EvolutionMiniStrip(
    highestStageInRun: Int,
    discoveredStages: Set<Int>,
    skinId: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xB81B0C3C))
            .border(1.2.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (stage in 0..CharacterManager.MAX_STAGE) {
            val reached = stage <= highestStageInRun
            val discovered = discoveredStages.contains(stage)
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (reached) FusionSunGold.copy(alpha = 0.3f) else Color.Transparent)
                    .then(
                        if (stage == highestStageInRun) Modifier.border(1.5.dp, FusionSunGold, CircleShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                CreatureAvatar(
                    stage = stage,
                    skinId = skinId,
                    locked = !discovered,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun PauseOverlay(
    score: Int,
    modeTitle: String,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB0D0420))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            borderColor = FusionCyan
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "PAUSED",
                    style = MaterialTheme.typography.displayMedium,
                    color = FusionSunGold
                )
                Text(
                    text = "$modeTitle • Score: $score",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(4.dp))
                JuicyGameButton(
                    text = stringResource(R.string.btn_resume),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onResume,
                    testTag = "pause_resume_button",
                    topColor = FusionMint,
                    bottomColor = Color(0xFF00B248),
                    borderColor = Color(0xFFB9F6CA),
                    modifier = Modifier.fillMaxWidth()
                )
                JuicyGameButton(
                    text = stringResource(R.string.btn_restart),
                    icon = Icons.Rounded.Refresh,
                    onClick = onRestart,
                    testTag = "pause_restart_button",
                    topColor = FusionSunGold,
                    bottomColor = Color(0xFFFF8F00),
                    modifier = Modifier.fillMaxWidth()
                )
                JuicyGameButton(
                    text = stringResource(R.string.btn_home),
                    icon = Icons.Rounded.Home,
                    onClick = onHome,
                    testTag = "pause_home_button",
                    topColor = FusionPurple,
                    bottomColor = Color(0xFF4A148C),
                    borderColor = Color(0xFFE0AAFF),
                    textColor = Color.White,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun GameOverOverlay(
    snapshot: GameSnapshot,
    skinId: String,
    hasClaimableRewards: Boolean,
    showAdBonusButton: Boolean,
    onWatchBonusAd: () -> Unit,
    onClaimRewards: () -> Unit,
    onRetry: () -> Unit,
    onHome: () -> Unit,
    onShare: () -> Unit
) {
    val isVictory = snapshot.gameOverReason == GameOverReason.CHALLENGE_WON
    val title = when (snapshot.gameOverReason) {
        GameOverReason.CHALLENGE_WON -> stringResource(R.string.label_challenge_complete)
        GameOverReason.TIME_UP -> stringResource(R.string.label_time_up)
        else -> stringResource(R.string.label_game_over)
    }
    val highestDef = CharacterManager.get(snapshot.highestStage)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0D0420))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 390.dp),
            borderColor = if (isVictory) FusionMint else FusionSunGold
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (isVictory) Icons.Rounded.EmojiEvents else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (isVictory) FusionMint else FusionSunGold,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayMedium,
                    color = if (isVictory) FusionMint else FusionSunGold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x6612062B))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CreatureAvatar(
                        stage = snapshot.highestStage,
                        skinId = skinId,
                        modifier = Modifier.size(58.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "HIGHEST EVOLUTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = FusionCyan
                        )
                        Text(
                            text = highestDef.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Stage ${snapshot.highestStage + 1} • ${highestDef.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResultStatBox("FINAL SCORE", snapshot.score.toString(), FusionSunGold, Modifier.weight(1f))
                    ResultStatBox("BEST SCORE", snapshot.bestScore.toString(), FusionCyan, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResultStatBox("MERGES", snapshot.totalMerges.toString(), FusionMint, Modifier.weight(1f))
                    ResultStatBox("BEST COMBO", "x${snapshot.bestCombo}", FusionMagenta, Modifier.weight(1f))
                    ResultStatBox("COINS", "+${snapshot.coinsEarnedThisRun}", CoinGold, Modifier.weight(1f))
                }

                Spacer(Modifier.height(14.dp))

                if (showAdBonusButton) {
                    JuicyGameButton(
                        text = "WATCH AD: +${AdManager.AD_REWARD_COINS} COINS",
                        icon = Icons.Rounded.PlayCircle,
                        onClick = onWatchBonusAd,
                        testTag = "gameover_watch_ad_button",
                        topColor = Color(0xFFFFD54F),
                        bottomColor = Color(0xFFFF8F00),
                        borderColor = Color(0xFFFFF59D),
                        textColor = FusionDeepViolet,
                        height = 48.dp,
                        fontSizeSp = 15,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                }

                if (hasClaimableRewards) {
                    JuicyGameButton(
                        text = "CLAIM REWARDS!",
                        icon = Icons.Rounded.CardGiftcard,
                        onClick = onClaimRewards,
                        testTag = "gameover_claim_rewards_button",
                        topColor = FusionSunGold,
                        bottomColor = Color(0xFFFF8F00),
                        borderColor = Color(0xFFFFF59D),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                }

                JuicyGameButton(
                    text = stringResource(R.string.btn_retry),
                    icon = Icons.Rounded.Refresh,
                    onClick = onRetry,
                    testTag = "gameover_retry_button",
                    topColor = FusionMint,
                    bottomColor = Color(0xFF00B248),
                    borderColor = Color(0xFFB9F6CA),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    JuicyGameButton(
                        text = stringResource(R.string.btn_home),
                        icon = Icons.Rounded.Home,
                        onClick = onHome,
                        testTag = "gameover_home_button",
                        topColor = FusionPurple,
                        bottomColor = Color(0xFF4A148C),
                        borderColor = Color(0xFFE0AAFF),
                        textColor = Color.White,
                        height = 50.dp,
                        fontSizeSp = 15,
                        modifier = Modifier.weight(1f)
                    )
                    JuicyGameButton(
                        text = stringResource(R.string.btn_share),
                        icon = Icons.Rounded.Share,
                        onClick = onShare,
                        testTag = "gameover_share_button",
                        topColor = FusionCyan,
                        bottomColor = Color(0xFF0091EA),
                        borderColor = Color(0xFFB3E5FC),
                        textColor = FusionDeepViolet,
                        height = 50.dp,
                        fontSizeSp = 14,
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x77160833))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = accent,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
            color = Color.White,
            maxLines = 1
        )
    }
}
