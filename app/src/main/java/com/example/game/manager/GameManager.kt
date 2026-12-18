package com.example.game.manager

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.model.AppScreen
import com.example.game.model.ChallengeStage
import com.example.game.model.CreatureBody
import com.example.game.model.FloatingScore
import com.example.game.model.FusionArc
import com.example.game.model.GameMode
import com.example.game.model.GameOverReason
import com.example.game.model.GameSettings
import com.example.game.model.GameSnapshot
import com.example.game.model.Particle
import com.example.game.model.PlayerProgress
import com.example.game.model.PowerUpType
import com.example.game.model.RewardClaimSummary
import com.example.game.model.ShockwaveRing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * GameManager: Zero-jank 60/120 FPS AndroidViewModel orchestrating all game managers.
 * High-frequency physics/VFX render state is observed ONLY by the Canvas via [renderTick],
 * while HUD [_snapshot] updates strictly when HUD values change — eliminating unnecessary
 * per-frame allocations and full-screen recompositions!
 */
class GameManager(application: Application) : AndroidViewModel(application) {

    val physicsManager = PhysicsManager()
    val scoreManager = ScoreManager()
    val mergeManager = MergeManager(physicsManager, scoreManager)
    val saveManager = SaveManager(application)
    val audioManager = AudioManager(application)
    val uiManager = UIManager()

    private val _progress = MutableStateFlow(ProgressionManager.ensureInitialized(saveManager.loadProgress()))
    val progress: StateFlow<PlayerProgress> = _progress.asStateFlow()

    private val _snapshot = MutableStateFlow(GameSnapshot())
    val snapshot: StateFlow<GameSnapshot> = _snapshot.asStateFlow()

    val uiState = uiManager.uiState

    // High-frequency render state read directly inside the Canvas draw pass (zero per-frame list copying!)
    var renderTick by mutableLongStateOf(0L)
        private set

    val liveBodies: List<CreatureBody> get() = activeBodies
    val liveParticles: List<Particle> get() = activeParticles
    val liveFloatingScores: List<FloatingScore> get() = activeFloatingScores
    val liveShockwaves: List<ShockwaveRing> get() = activeShockwaves
    val liveFusionArcs: List<FusionArc> get() = activeArcs

    var liveTargetAimX: Float = PhysicsManager.WORLD_WIDTH * 0.5f
        private set
    var liveSmoothAimX: Float = PhysicsManager.WORLD_WIDTH * 0.5f
        private set
    var liveScreenShake: Float = 0f
        private set
    var liveDangerProgress: Float = 0f
        private set

    private val activeBodies = mutableListOf<CreatureBody>()
    private val activeParticles = mutableListOf<Particle>()
    private val activeFloatingScores = mutableListOf<FloatingScore>()
    private val activeShockwaves = mutableListOf<ShockwaveRing>()
    private val activeArcs = mutableListOf<FusionArc>()

    private var dropCooldown = 0f
    private var nextFloatingId = 1L
    private var bannerClearTimer = 0f
    private var calloutClearTimer = 0f
    private var questBannerClearTimer = 0f
    private var liveTimeRemaining = 0f
    private var liveSlowMoRemaining = 0f

    init {
        val loaded = _progress.value
        audioManager.applySettings(loaded.settings)
        viewModelScope.launch(Dispatchers.IO) {
            saveManager.saveProgress(loaded)
        }
        if (ProgressionManager.canClaimDailyReward(loaded)) {
            uiManager.openDailyRewards()
        }
    }

    fun onAppResumed() {
        audioManager.onResume()
    }

    fun onAppPaused() {
        audioManager.onPause()
        if (uiState.value.currentScreen == AppScreen.GAMEPLAY && !_snapshot.value.isGameOver) {
            pauseGame()
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }

    // ---- Navigation & Menus ----

    fun navigateTo(screen: AppScreen) {
        audioManager.playButtonClick()
        uiManager.navigateTo(screen)
    }

    fun openModeSelector() {
        audioManager.playButtonClick()
        uiManager.openModeSelect()
    }

    fun closeModeSelector() {
        audioManager.playButtonClick()
        uiManager.closeModeSelect()
    }

    fun openSettings() {
        audioManager.playButtonClick()
        if (uiState.value.currentScreen == AppScreen.GAMEPLAY && !_snapshot.value.isGameOver) {
            _snapshot.update { it.copy(isPaused = true) }
        }
        uiManager.openSettings()
    }

    fun closeSettings() {
        audioManager.playButtonClick()
        uiManager.closeSettings()
    }

    fun openDailyRewards() {
        audioManager.playButtonClick()
        uiManager.openDailyRewards()
    }

    fun closeDailyRewards() {
        audioManager.playButtonClick()
        uiManager.closeDailyRewards()
    }

    fun handleBackPress(): Boolean {
        val state = uiState.value
        if (state.showSettingsDialog || state.showDailyRewardsDialog || state.showModeSelectSheet) {
            return uiManager.handleBackPress()
        }
        if (state.currentScreen == AppScreen.GAMEPLAY) {
            val snap = _snapshot.value
            if (snap.isGameOver) {
                uiManager.navigateTo(AppScreen.MENU)
            } else if (snap.isPaused) {
                resumeGame()
            } else {
                pauseGame()
            }
            return true
        }
        return uiManager.handleBackPress()
    }

    // ---- Starting & Controlling Matches ----

    fun startGame(mode: GameMode, challengeStage: ChallengeStage? = null) {
        audioManager.playButtonClick()
        physicsManager.reset()
        scoreManager.reset()
        activeBodies.clear()
        activeParticles.clear()
        activeFloatingScores.clear()
        activeShockwaves.clear()
        activeArcs.clear()
        dropCooldown = 0f
        bannerClearTimer = 0f
        calloutClearTimer = 0f
        questBannerClearTimer = 0f
        liveScreenShake = 0f
        liveDangerProgress = 0f
        liveSlowMoRemaining = 0f
        liveTargetAimX = PhysicsManager.WORLD_WIDTH * 0.5f
        liveSmoothAimX = PhysicsManager.WORLD_WIDTH * 0.5f

        val stage = if (mode == GameMode.CHALLENGE) {
            challengeStage ?: ProgressionManager.challengeStages.firstOrNull {
                !_progress.value.completedChallenges.contains(it.index)
            } ?: ProgressionManager.challengeStages.first()
        } else null

        val initialTimer = when {
            mode == GameMode.TIME_CHALLENGE -> 120f
            mode == GameMode.FEVER_BLITZ -> 90f
            stage?.timeLimitSeconds != null -> stage.timeLimitSeconds.toFloat()
            else -> 0f
        }
        liveTimeRemaining = initialTimer

        val firstStage = CharacterManager.rollNextDropStage(0)
        val secondStage = CharacterManager.rollNextDropStage(0)

        _snapshot.value = GameSnapshot(
            mode = mode,
            challengeStage = stage,
            currentStage = firstStage,
            nextStage = secondStage,
            aimX = liveTargetAimX,
            canDrop = true,
            score = 0,
            bestScore = _progress.value.bestScoreFor(mode),
            timeRemainingSeconds = initialTimer,
            powerUpCharges = PowerUpType.entries.associateWith { it.initialCharges }
        )
        renderTick++
        uiManager.navigateTo(AppScreen.GAMEPLAY)
    }

    fun restartGame() {
        val current = _snapshot.value
        startGame(current.mode, current.challengeStage)
    }

    fun pauseGame() {
        audioManager.playButtonClick()
        _snapshot.update { it.copy(isPaused = true, isHammerMode = false) }
    }

    fun resumeGame() {
        audioManager.playButtonClick()
        _snapshot.update { it.copy(isPaused = false) }
    }

    fun quitToMenu() {
        audioManager.playButtonClick()
        uiManager.navigateTo(AppScreen.MENU)
    }

    // ---- Zero-Lag Player Touch & Drop Controls ----

    fun updateAimX(worldX: Float) {
        val snap = _snapshot.value
        if (snap.isPaused || snap.isGameOver || snap.isHammerMode) return
        val radius = CharacterManager.get(snap.currentStage).radius
        liveTargetAimX = worldX.coerceIn(radius + 6f, PhysicsManager.WORLD_WIDTH - radius - 6f)
    }

    fun dropCurrentCreature(worldX: Float? = null) {
        val snap = _snapshot.value
        if (snap.isPaused || snap.isGameOver || dropCooldown > 0f || snap.isHammerMode) return

        val stage = snap.currentStage
        val radius = CharacterManager.get(stage).radius
        val dropX = (worldX ?: liveTargetAimX).coerceIn(radius + 6f, PhysicsManager.WORLD_WIDTH - radius - 6f)
        liveTargetAimX = dropX
        liveSmoothAimX = dropX

        val body = physicsManager.createBody(
            stage = stage,
            x = dropX,
            y = PhysicsManager.SPAWN_Y,
            vx = 0f,
            vy = 65f,
            isFreshMerge = false
        )
        activeBodies.add(body)
        dropCooldown = if (snap.mode == GameMode.FEVER_BLITZ) 0.18f else 0.30f
        audioManager.playDrop(stage)

        val beforeProgress = _progress.value
        val updatedProgress = ProgressionManager.recordDrop(beforeProgress)
        commitProgressWithQuestCheck(beforeProgress, updatedProgress)

        val newNext = CharacterManager.rollNextDropStage(max(scoreManager.highestStage, stage))
        val newDrops = snap.totalDrops + 1

        _snapshot.update {
            it.copy(
                aimX = dropX,
                currentStage = snap.nextStage,
                nextStage = newNext,
                canDrop = false,
                totalDrops = newDrops
            )
        }
        renderTick++
    }

    // ---- Power-Ups ----

    fun activatePowerUp(type: PowerUpType) {
        val snap = _snapshot.value
        if (snap.isPaused || snap.isGameOver) return

        if (type == PowerUpType.HAMMER && snap.isHammerMode) {
            audioManager.playButtonClick()
            _snapshot.update { it.copy(isHammerMode = false) }
            return
        }

        val currentCharges = snap.powerUpCharges[type] ?: 0
        if (currentCharges <= 0) {
            if (_progress.value.coins >= type.coinRefillCost) {
                commitProgress(_progress.value.copy(coins = _progress.value.coins - type.coinRefillCost))
                val updatedMap = snap.powerUpCharges.toMutableMap()
                updatedMap[type] = 1
                _snapshot.update { it.copy(powerUpCharges = updatedMap) }
                showTransientMessage("Refilled ${type.title} (-${type.coinRefillCost} coins)")
            } else {
                audioManager.playButtonClick()
                showTransientMessage("Need ${type.coinRefillCost} coins to refill ${type.title}!")
                return
            }
        }

        when (type) {
            PowerUpType.HAMMER -> {
                if (activeBodies.isEmpty()) {
                    showTransientMessage("Drop a creature first!")
                    return
                }
                audioManager.playPowerUp(PowerUpType.HAMMER)
                _snapshot.update { it.copy(isHammerMode = true) }
            }

            PowerUpType.SWAP -> {
                consumePowerUpCharge(PowerUpType.SWAP)
                recordPowerUpQuestProgress()
                audioManager.playPowerUp(PowerUpType.SWAP)
                _snapshot.update {
                    it.copy(
                        currentStage = it.nextStage,
                        nextStage = it.currentStage
                    )
                }
                renderTick++
            }

            PowerUpType.SHUFFLE -> {
                if (activeBodies.isEmpty()) {
                    showTransientMessage("Arena is empty!")
                    return
                }
                consumePowerUpCharge(PowerUpType.SHUFFLE)
                recordPowerUpQuestProgress()
                audioManager.playPowerUp(PowerUpType.SHUFFLE)
                physicsManager.applyShuffleSwirl(activeBodies)
                spawnBurstParticles(
                    PhysicsManager.WORLD_WIDTH * 0.5f,
                    PhysicsManager.WORLD_HEIGHT * 0.65f,
                    Color(0xFF00E5FF),
                    count = 22
                )
                liveScreenShake = 10f
                renderTick++
            }

            PowerUpType.SLOW_MO -> {
                consumePowerUpCharge(PowerUpType.SLOW_MO)
                recordPowerUpQuestProgress()
                audioManager.playPowerUp(PowerUpType.SLOW_MO)
                liveSlowMoRemaining = 8.0f
                _snapshot.update { it.copy(slowMoRemaining = 8.0f) }
            }

            PowerUpType.MEGA_MERGE -> {
                if (activeBodies.isEmpty()) {
                    showTransientMessage("Drop creatures first!")
                    return
                }
                val result = mergeManager.triggerMegaMergePowerUp(
                    bodies = activeBodies,
                    discoveredStages = _progress.value.discoveredStages
                )
                val ev = result.event ?: return
                consumePowerUpCharge(PowerUpType.MEGA_MERGE)
                recordPowerUpQuestProgress()
                audioManager.playPowerUp(PowerUpType.MEGA_MERGE)
                if (result.arcStart != null && result.arcEnd != null) {
                    activeArcs.add(
                        FusionArc(
                            x1 = result.arcStart.first,
                            y1 = result.arcStart.second,
                            x2 = result.arcEnd.first,
                            y2 = result.arcEnd.second,
                            color = Color(0xFFFFEA00),
                            life = 0.55f,
                            maxLife = 0.55f
                        )
                    )
                }
                handleMergeEvents(listOf(ev))
                syncHudIfNeeded()
                renderTick++
            }
        }
    }

    fun handleContainerTapForHammer(worldX: Float, worldY: Float): Boolean {
        val snap = _snapshot.value
        if (!snap.isHammerMode || snap.isPaused || snap.isGameOver) return false

        val hit = activeBodies
            .filter { hypot(it.x - worldX, it.y - worldY) <= it.radius * 1.25f }
            .minByOrNull { hypot(it.x - worldX, it.y - worldY) }
            ?: return true

        activeBodies.removeAll { it.id == hit.id }
        consumePowerUpCharge(PowerUpType.HAMMER)
        recordPowerUpQuestProgress()
        audioManager.playHammerSmash()

        val def = CharacterManager.get(hit.stage)
        spawnBurstParticles(hit.x, hit.y, def.primaryColor, count = 24)
        activeShockwaves.add(
            ShockwaveRing(
                x = hit.x,
                y = hit.y,
                startRadius = hit.radius * 0.4f,
                endRadius = hit.radius * 2.4f,
                color = Color(0xFFFF5252),
                life = 0.4f,
                maxLife = 0.4f
            )
        )
        activeFloatingScores.add(
            FloatingScore(
                id = nextFloatingId++,
                x = hit.x,
                y = hit.y,
                text = "SMASH!",
                color = Color(0xFFFF5252),
                life = 0.85f,
                maxLife = 0.85f,
                scale = 1.15f
            )
        )
        liveScreenShake = 11f
        _snapshot.update { it.copy(isHammerMode = false) }
        renderTick++
        return true
    }

    private fun consumePowerUpCharge(type: PowerUpType) {
        _snapshot.update { snap ->
            val map = snap.powerUpCharges.toMutableMap()
            map[type] = ((map[type] ?: 0) - 1).coerceAtLeast(0)
            snap.copy(powerUpCharges = map)
        }
    }

    // ---- Ultra-Smooth 60/120 FPS Simulation Tick ----

    fun tickFrame(rawDt: Float) {
        val snap = _snapshot.value
        if (uiState.value.currentScreen != AppScreen.GAMEPLAY || snap.isPaused || snap.isGameOver) {
            return
        }

        val dt = rawDt.coerceIn(0.001f, 0.035f)

        // Butter-smooth aim interpolation
        liveSmoothAimX += (liveTargetAimX - liveSmoothAimX) * min(1f, dt * 26f)

        if (dropCooldown > 0f) {
            dropCooldown = max(0f, dropCooldown - dt)
        }

        if (liveSlowMoRemaining > 0f) {
            liveSlowMoRemaining = max(0f, liveSlowMoRemaining - dt)
        }

        if (snap.mode == GameMode.TIME_CHALLENGE || snap.mode == GameMode.FEVER_BLITZ || snap.challengeStage?.timeLimitSeconds != null) {
            liveTimeRemaining = max(0f, liveTimeRemaining - dt)
        }

        scoreManager.updateTimer(dt)

        if (bannerClearTimer > 0f) {
            bannerClearTimer = max(0f, bannerClearTimer - dt)
        }
        if (calloutClearTimer > 0f) {
            calloutClearTimer = max(0f, calloutClearTimer - dt)
        }
        if (questBannerClearTimer > 0f) {
            questBannerClearTimer = max(0f, questBannerClearTimer - dt)
        }

        // Physics step (Zero-G Float uses low gravity + extra bounce!)
        val checkOverflow = snap.mode != GameMode.ZEN
        val gravityScale = if (snap.mode == GameMode.ZERO_G) 0.52f else 1.0f
        val bounceRestitution = if (snap.mode == GameMode.ZERO_G) 0.44f else 0.16f
        val stepResult = physicsManager.step(
            bodies = activeBodies,
            rawDt = dt,
            slowMoActive = liveSlowMoRemaining > 0f,
            checkOverflow = checkOverflow,
            gravityScale = gravityScale,
            bounceRestitution = bounceRestitution
        )
        liveDangerProgress = stepResult.maxDangerFraction

        if (stepResult.maxBounceIntensity > 0.14f) {
            val avgStage = activeBodies.lastOrNull()?.stage ?: 1
            audioManager.playBounce(stepResult.maxBounceIntensity, avgStage)
        }

        // Zen Mode relief
        if (snap.mode == GameMode.ZEN && activeBodies.size >= 14) {
            val highBody = activeBodies.firstOrNull { it.age > 2f && (it.y - it.radius) < PhysicsManager.DANGER_LINE_Y }
            if (highBody != null) {
                val smallest = activeBodies.minByOrNull { it.stage }
                if (smallest != null) {
                    activeBodies.remove(smallest)
                    spawnBurstParticles(smallest.x, smallest.y, Color(0xFF00E676), count = 14)
                    activeFloatingScores.add(
                        FloatingScore(
                            id = nextFloatingId++,
                            x = smallest.x,
                            y = smallest.y,
                            text = "ZEN CLEAR",
                            color = Color(0xFF00E676),
                            life = 0.9f,
                            maxLife = 0.9f
                        )
                    )
                }
            }
        }

        // Process deduplicated merges
        if (stepResult.mergeCandidates.isNotEmpty()) {
            val mergeEvents = mergeManager.processMergeQueue(
                bodies = activeBodies,
                candidates = stepResult.mergeCandidates,
                discoveredStages = _progress.value.discoveredStages
            )
            if (mergeEvents.isNotEmpty()) {
                val addedTime = handleMergeEvents(mergeEvents)
                if (snap.mode == GameMode.TIME_CHALLENGE && addedTime > 0f) {
                    liveTimeRemaining += addedTime
                }
            }
        }

        // Update VFX
        updateVisualEffects(dt)

        if (liveScreenShake > 0f) {
            liveScreenShake = max(0f, liveScreenShake - dt * 36f)
        }

        // Check Win / Game Over
        val challenge = snap.challengeStage
        var endReason: GameOverReason? = null
        val liveBest = max(snap.bestScore, scoreManager.score)

        if (challenge != null) {
            val targetStageMet = challenge.targetStage == null || scoreManager.highestStage >= challenge.targetStage
            val targetScoreMet = challenge.targetScore == null || scoreManager.score >= challenge.targetScore
            val targetMergesMet = challenge.targetMerges == null || scoreManager.totalMerges >= challenge.targetMerges
            if (targetStageMet && targetScoreMet && targetMergesMet) {
                endReason = GameOverReason.CHALLENGE_WON
            } else if (challenge.timeLimitSeconds != null && liveTimeRemaining <= 0f) {
                endReason = GameOverReason.TIME_UP
            } else if (challenge.maxDrops != null && snap.totalDrops >= challenge.maxDrops && dropCooldown <= 0f && isBoardMostlySettled()) {
                endReason = GameOverReason.OUT_OF_DROPS
            } else if (stepResult.overflowTriggered) {
                endReason = GameOverReason.OVERFLOW
            }
        } else if ((snap.mode == GameMode.TIME_CHALLENGE || snap.mode == GameMode.FEVER_BLITZ) && liveTimeRemaining <= 0f) {
            endReason = GameOverReason.TIME_UP
        } else if (stepResult.overflowTriggered) {
            endReason = GameOverReason.OVERFLOW
        }

        if (endReason != null) {
            finishGame(endReason, liveTimeRemaining, liveBest)
            return
        }

        // Only push HUD StateFlow when an observable HUD metric actually changes!
        syncHudIfNeeded()

        // Advance Canvas render tick so ONLY the Canvas redraws smoothly at 60/120 FPS
        renderTick++
    }

    private fun syncHudIfNeeded() {
        val snap = _snapshot.value
        val canDropNow = dropCooldown <= 0f
        val liveBest = max(snap.bestScore, scoreManager.score)
        val bannerVal = if (bannerClearTimer > 0f) snap.newlyUnlockedStageBanner else null
        val calloutVal = if (calloutClearTimer > 0f) snap.comboCallout else null
        val questVal = if (questBannerClearTimer > 0f) snap.completedQuestBanner else null
        val slowMoChanged = snap.slowMoRemaining.roundToInt() != liveSlowMoRemaining.roundToInt() ||
            (snap.slowMoRemaining > 0f) != (liveSlowMoRemaining > 0f)
        val timerChanged = snap.timeRemainingSeconds.roundToInt() != liveTimeRemaining.roundToInt()
        val dangerChanged = abs(snap.dangerProgress - liveDangerProgress) > 0.06f

        if (snap.canDrop != canDropNow ||
            snap.score != scoreManager.score ||
            snap.bestScore != liveBest ||
            snap.comboCount != scoreManager.comboCount ||
            snap.totalMerges != scoreManager.totalMerges ||
            snap.highestStage != scoreManager.highestStage ||
            snap.newlyUnlockedStageBanner != bannerVal ||
            snap.comboCallout != calloutVal ||
            snap.completedQuestBanner != questVal ||
            slowMoChanged ||
            timerChanged ||
            dangerChanged
        ) {
            _snapshot.update {
                it.copy(
                    canDrop = canDropNow,
                    score = scoreManager.score,
                    bestScore = liveBest,
                    comboCount = scoreManager.comboCount,
                    bestCombo = scoreManager.bestCombo,
                    comboTimerFraction = scoreManager.comboTimerFraction(),
                    totalMerges = scoreManager.totalMerges,
                    highestStage = scoreManager.highestStage,
                    coinsEarnedThisRun = scoreManager.coinsEarned,
                    xpEarnedThisRun = scoreManager.xpEarned,
                    timeRemainingSeconds = liveTimeRemaining,
                    dangerProgress = liveDangerProgress,
                    slowMoRemaining = liveSlowMoRemaining,
                    newlyUnlockedStageBanner = bannerVal,
                    comboCallout = calloutVal,
                    completedQuestBanner = questVal
                )
            }
        }
    }

    private fun isBoardMostlySettled(): Boolean =
        activeBodies.all { it.age > 0.9f && hypot(it.vx, it.vy) < 45f }

    private fun handleMergeEvents(events: List<com.example.game.model.MergeEvent>): Float {
        var extraSeconds = 0f
        var p = _progress.value
        val reduced = p.settings.reducedEffects

        val isFever = _snapshot.value.mode == GameMode.FEVER_BLITZ
        val beforeProgress = p

        for (ev in events) {
            val def = CharacterManager.get(ev.resultingStage)
            audioManager.playMerge(ev.resultingStage, ev.comboCount, ev.isSupernova)

            val feverExtraPts = if (isFever) (ev.pointsAwarded * 0.5f).roundToInt() else 0
            val feverExtraCoins = if (isFever) 1 else 0
            if (isFever && (feverExtraPts > 0 || feverExtraCoins > 0)) {
                scoreManager.addFeverBonus(feverExtraPts, feverExtraCoins)
            }

            if (ev.isNewDiscovery) {
                audioManager.playNewEvolution()
                bannerClearTimer = 2.6f
                _snapshot.update { it.copy(newlyUnlockedStageBanner = ev.resultingStage) }
            }

            val callout = scoreManager.getComboCallout(ev.comboCount)
            if (callout != null) {
                calloutClearTimer = 1.45f
                _snapshot.update { it.copy(comboCallout = callout) }
            }

            if (ev.comboCount >= 3) {
                extraSeconds += 3f
            }

            val particleCount = if (reduced) 8 else (12 + ev.resultingStage * 3).coerceAtMost(36)
            spawnBurstParticles(ev.x, ev.y, def.primaryColor, particleCount, includeGold = ev.resultingStage >= 5 || ev.isSupernova)
            activeShockwaves.add(
                ShockwaveRing(
                    x = ev.x,
                    y = ev.y,
                    startRadius = def.radius * 0.45f,
                    endRadius = def.radius * (if (ev.isSupernova) 3.4f else 2.2f),
                    color = if (ev.isSupernova) Color(0xFFFFEA00) else def.highlightColor,
                    life = if (ev.isSupernova) 0.65f else 0.42f,
                    maxLife = if (ev.isSupernova) 0.65f else 0.42f
                )
            )

            val displayPts = ev.pointsAwarded + feverExtraPts
            val sub = when {
                ev.isSupernova -> "SUPERNOVA!"
                ev.comboCount >= 2 -> "x${ev.comboCount} COMBO!"
                isFever -> "1.5x FEVER!"
                else -> ""
            }
            activeFloatingScores.add(
                FloatingScore(
                    id = nextFloatingId++,
                    x = ev.x,
                    y = ev.y - def.radius * 0.4f,
                    text = "+$displayPts",
                    subText = sub,
                    color = if (ev.comboCount >= 3 || ev.isSupernova) Color(0xFFFFD54F) else Color.White,
                    life = 1.05f,
                    maxLife = 1.05f,
                    scale = (1f + ev.resultingStage * 0.05f + if (ev.comboCount >= 3) 0.2f else 0f).coerceAtMost(1.6f)
                )
            )

            val shake = when {
                ev.isSupernova -> 20f
                ev.resultingStage >= 7 -> 13f
                ev.resultingStage >= 5 -> 7f
                ev.comboCount >= 3 -> 6f
                else -> 2.5f
            }
            if (!reduced) {
                liveScreenShake = max(liveScreenShake, shake)
            }

            p = ProgressionManager.recordMergeProgress(
                progress = p,
                resultingStage = ev.resultingStage,
                comboCount = ev.comboCount,
                coinsEarned = ev.coinsAwarded + feverExtraCoins,
                xpEarned = (ev.resultingStage + 1) * 4 + if (ev.comboCount >= 2) ev.comboCount * 3 else 0
            )
        }

        commitProgressWithQuestCheck(beforeProgress, p)
        return extraSeconds
    }

    private fun finishGame(reason: GameOverReason, timeRemaining: Float, bestScore: Int) {
        val snap = _snapshot.value
        val isVictory = reason == GameOverReason.CHALLENGE_WON
        audioManager.playGameOver(isVictory)

        val updatedProgress = ProgressionManager.recordGameFinished(
            progress = _progress.value,
            mode = snap.mode,
            score = scoreManager.score,
            highestStage = scoreManager.highestStage,
            bestCombo = scoreManager.bestCombo,
            challengeWonIndex = if (isVictory) snap.challengeStage?.index else null
        )
        commitProgress(updatedProgress)

        liveScreenShake = 0f
        _snapshot.update {
            it.copy(
                score = scoreManager.score,
                bestScore = max(bestScore, updatedProgress.bestScoreFor(snap.mode)),
                totalMerges = scoreManager.totalMerges,
                highestStage = scoreManager.highestStage,
                bestCombo = scoreManager.bestCombo,
                coinsEarnedThisRun = scoreManager.coinsEarned,
                xpEarnedThisRun = scoreManager.xpEarned,
                timeRemainingSeconds = timeRemaining,
                isGameOver = true,
                isHammerMode = false,
                gameOverReason = reason
            )
        }
        renderTick++
    }

    private fun spawnBurstParticles(
        x: Float,
        y: Float,
        baseColor: Color,
        count: Int,
        includeGold: Boolean = false
    ) {
        val palette = if (includeGold) {
            listOf(baseColor, Color(0xFFFFD54F), Color(0xFF00E5FF), Color.White)
        } else {
            listOf(baseColor, Color.White, Color(0xFFFFEB3B))
        }
        repeat(count) { i ->
            val angle = (2.0 * PI * i / count) + Random.nextDouble(-0.25, 0.25)
            val speed = Random.nextFloat() * 290f + 95f
            val life = Random.nextFloat() * 0.45f + 0.35f
            activeParticles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed - 60.0).toFloat(),
                    size = Random.nextFloat() * 9f + 4.5f,
                    color = palette[i % palette.size],
                    life = life,
                    maxLife = life,
                    isStar = i % 3 == 0,
                    rotation = Random.nextFloat() * 360f,
                    vRot = Random.nextFloat() * 360f - 180f
                )
            )
        }
        if (activeParticles.size > 120) {
            activeParticles.subList(0, activeParticles.size - 120).clear()
        }
    }

    private fun updateVisualEffects(dt: Float) {
        val pIter = activeParticles.listIterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            val newLife = p.life - dt
            if (newLife <= 0f) {
                pIter.remove()
            } else {
                pIter.set(
                    p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        vy = p.vy + 460f * dt,
                        life = newLife,
                        rotation = p.rotation + p.vRot * dt
                    )
                )
            }
        }

        val fIter = activeFloatingScores.listIterator()
        while (fIter.hasNext()) {
            val f = fIter.next()
            val newLife = f.life - dt
            if (newLife <= 0f) {
                fIter.remove()
            } else {
                fIter.set(f.copy(y = f.y - 76f * dt, life = newLife))
            }
        }

        val sIter = activeShockwaves.listIterator()
        while (sIter.hasNext()) {
            val s = sIter.next()
            val newLife = s.life - dt
            if (newLife <= 0f) {
                sIter.remove()
            } else {
                sIter.set(s.copy(life = newLife))
            }
        }

        val aIter = activeArcs.listIterator()
        while (aIter.hasNext()) {
            val a = aIter.next()
            val newLife = a.life - dt
            if (newLife <= 0f) {
                aIter.remove()
            } else {
                aIter.set(a.copy(life = newLife))
            }
        }
    }

    // ---- Progression, Economy & Settings Actions ----

    fun claimDailyReward() {
        val outcome = ProgressionManager.claimDailyRewardWithSummary(_progress.value)
        val summary = outcome.summary ?: return
        audioManager.playNewEvolution()
        commitProgress(outcome.progress)
        uiManager.closeDailyRewards()
        uiManager.showRewardClaim(summary)
    }

    fun claimMission(missionId: String) {
        val outcome = ProgressionManager.claimMissionWithSummary(_progress.value, missionId)
        val summary = outcome.summary ?: return
        audioManager.playNewEvolution()
        commitProgress(outcome.progress)
        uiManager.showRewardClaim(summary)
    }

    fun claimAllDailyRewards() {
        val outcome = ProgressionManager.claimAllDailyRewardsWithSummary(_progress.value)
        val summary = outcome.summary ?: return
        audioManager.playNewEvolution()
        commitProgress(outcome.progress)
        uiManager.showRewardClaim(summary)
    }

    fun claimDailyMilestoneChest(tier: Int) {
        val outcome = ProgressionManager.claimDailyMilestoneChestWithSummary(_progress.value, tier)
        val summary = outcome.summary ?: return
        audioManager.playNewEvolution()
        commitProgress(outcome.progress)
        uiManager.showRewardClaim(summary)
    }

    fun claimAchievement(achievementId: String) {
        val outcome = ProgressionManager.claimAchievementWithSummary(_progress.value, achievementId)
        val summary = outcome.summary ?: return
        audioManager.playNewEvolution()
        commitProgress(outcome.progress)
        uiManager.showRewardClaim(summary)
    }

    fun claimAllAchievements() {
        val outcome = ProgressionManager.claimAllAchievementsWithSummary(_progress.value)
        val summary = outcome.summary ?: return
        audioManager.playNewEvolution()
        commitProgress(outcome.progress)
        uiManager.showRewardClaim(summary)
    }

    fun dismissRewardPopup() {
        audioManager.playButtonClick()
        uiManager.dismissRewardClaim()
    }

    private fun recordPowerUpQuestProgress() {
        val before = _progress.value
        val after = ProgressionManager.recordPowerUpUsed(before)
        commitProgressWithQuestCheck(before, after)
    }

    private fun commitProgressWithQuestCheck(before: PlayerProgress, after: PlayerProgress) {
        commitProgress(after)
        val newlyDone = ProgressionManager.newlyCompletedMissions(before, after)
        if (newlyDone.isNotEmpty() && uiState.value.currentScreen == AppScreen.GAMEPLAY) {
            questBannerClearTimer = 2.8f
            _snapshot.update { it.copy(completedQuestBanner = newlyDone.first().title) }
            audioManager.playPowerUp()
        }
    }

    fun selectOrBuyTheme(themeId: String) {
        val before = _progress.value
        val after = ProgressionManager.unlockOrSelectTheme(before, themeId)
        if (after != before) {
            audioManager.playPowerUp()
            commitProgress(after)
        } else if (!before.unlockedThemes.contains(themeId)) {
            audioManager.playButtonClick()
            showTransientMessage("Not enough coins yet! Merge more creatures!")
        }
    }

    fun selectOrBuySkin(skinId: String) {
        val before = _progress.value
        val after = ProgressionManager.unlockOrSelectSkin(before, skinId)
        if (after != before) {
            audioManager.playPowerUp()
            commitProgress(after)
        } else if (!before.unlockedSkins.contains(skinId)) {
            audioManager.playButtonClick()
            showTransientMessage("Not enough coins yet! Keep merging!")
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val current = _progress.value
        val newSettings = transform(current.settings)
        audioManager.applySettings(newSettings)
        commitProgress(current.copy(settings = newSettings))
    }

    fun toggleQuickSound() {
        updateSettings { it.copy(sfxEnabled = !it.sfxEnabled) }
        audioManager.playButtonClick()
    }

    fun toggleQuickMusic() {
        updateSettings { it.copy(musicEnabled = !it.musicEnabled) }
        audioManager.playButtonClick()
    }

    fun grantAdRewardCoins(amount: Int = AdManager.AD_REWARD_COINS, title: String = "Ad Bonus Reward") {
        val before = _progress.value
        val safeAmount = amount.coerceAtLeast(1)
        val after = ProgressionManager.addXpAndCoins(before, xpGain = 20, coinGain = safeAmount)
        audioManager.playNewEvolution()
        commitProgress(after)
        uiManager.showRewardClaim(
            RewardClaimSummary(
                title = title,
                coins = safeAmount,
                xp = 20,
                newLevel = if (after.level > before.level) after.level else null
            )
        )
    }

    fun showAdUnavailableMessage() {
        showTransientMessage("Ad is loading — please try again in a moment!")
    }

    fun isPurchaseTokenProcessed(token: String): Boolean =
        _progress.value.processedPurchaseTokens.contains(token)

    fun grantInAppPurchase(
        product: InAppProduct,
        quantity: Int,
        purchaseToken: String
    ) {
        viewModelScope.launch {
            val before = _progress.value
            if (before.processedPurchaseTokens.contains(purchaseToken)) {
                if (product.removesAds && !before.adsRemoved) {
                    commitProgress(before.copy(adsRemoved = true))
                }
                return@launch
            }

            val totalCoins = product.coinAmount * quantity.coerceAtLeast(1)
            val xpGain = 50 * quantity.coerceAtLeast(1)
            val withCoins = ProgressionManager.addXpAndCoins(before, xpGain = xpGain, coinGain = totalCoins)
            val updatedTokens = (withCoins.processedPurchaseTokens.toList().takeLast(39) + purchaseToken).toSet()
            val updated = withCoins.copy(
                adsRemoved = withCoins.adsRemoved || product.removesAds,
                processedPurchaseTokens = updatedTokens
            )

            audioManager.playNewEvolution()
            commitProgress(updated)
            uiManager.showRewardClaim(
                RewardClaimSummary(
                    title = product.title,
                    coins = totalCoins,
                    xp = xpGain,
                    newLevel = if (updated.level > before.level) updated.level else null
                )
            )
        }
    }

    fun restoreRemoveAdsEntitlement() {
        viewModelScope.launch {
            val before = _progress.value
            if (!before.adsRemoved) {
                commitProgress(before.copy(adsRemoved = true))
            }
        }
    }

    fun showBillingMessage(msg: String) {
        showTransientMessage(msg)
    }

    private fun commitProgress(updated: PlayerProgress) {
        _progress.value = updated
        saveManager.saveProgress(updated)
    }

    private fun showTransientMessage(msg: String) {
        uiManager.showToast(msg)
        viewModelScope.launch {
            delay(2000)
            if (uiState.value.toastMessage == msg) {
                uiManager.clearToast()
            }
        }
    }
}
