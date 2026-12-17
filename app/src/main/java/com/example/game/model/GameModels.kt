package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.R

enum class GameMode(
    val title: String,
    val subtitle: String,
    val accentHex: Long,
    val badgeTag: String
) {
    CLASSIC("Classic", "Merge to the top! Avoid overflow.", 0xFFFFCA28, "CLASSIC"),
    TIME_CHALLENGE("Time Rush", "120s blitz! 3x combos add +3s.", 0xFFFF2E93, "TIMED"),
    ZERO_G("Zero-G Float", "Low gravity & bouncy cosmic vibes!", 0xFF00E5FF, "FLOATY"),
    FEVER_BLITZ("Fever Blitz", "90s turbo rush • 1.5x Score & Coins!", 0xFFFF6D00, "1.5x BONUS"),
    ZEN("Zen Mode", "Zero pressure. Endless cozy merging.", 0xFF00E676, "RELAX"),
    CHALLENGE("Challenges", "Complete special evolution goals.", 0xFFB388FF, "MISSIONS")
}

enum class PowerUpType(
    val title: String,
    val description: String,
    val initialCharges: Int,
    val coinRefillCost: Int
) {
    HAMMER("Hammer", "Tap any creature to smash it!", 2, 60),
    SWAP("Swap", "Swap current & next creature.", 3, 35),
    SHUFFLE("Shuffle", "Swirl container to unlock merges.", 2, 50),
    SLOW_MO("Slow-Mo", "Slow physics for 8 seconds.", 2, 55),
    MEGA_MERGE("Mega Fuse", "Auto-merge a pair or evolve one!", 1, 90)
}

data class CreatureDefinition(
    val stage: Int, // 0..10 (11 levels)
    val name: String,
    val title: String,
    val personality: String,
    val radius: Float, // World units (container width = 600f)
    val baseScore: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val highlightColor: Color,
    val accentColor: Color,
    val eyeStyle: Int
)

data class CreatureBody(
    val id: Long,
    val stage: Int,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float = 0f,
    var angularVelocity: Float = 0f,
    val radius: Float,
    val mass: Float,
    var age: Float = 0f,
    var scalePop: Float = 1f,
    var squashX: Float = 1f,
    var squashY: Float = 1f,
    var dangerSeconds: Float = 0f,
    var blinkPhase: Float = 0f,
    var excitedGlow: Float = 0f,
    var isFreshMerge: Boolean = false
)

data class MergeEvent(
    val idA: Long,
    val idB: Long,
    val resultingStage: Int,
    val isSupernova: Boolean,
    val x: Float,
    val y: Float,
    val pointsAwarded: Int,
    val comboCount: Int,
    val coinsAwarded: Int,
    val isNewDiscovery: Boolean
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val isStar: Boolean = false,
    val rotation: Float = 0f,
    val vRot: Float = 0f
)

data class FloatingScore(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val subText: String = "",
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val scale: Float = 1f
)

data class ShockwaveRing(
    val x: Float,
    val y: Float,
    val startRadius: Float,
    val endRadius: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class FusionArc(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class GameThemeItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val cost: Int,
    val bgDrawableRes: Int,
    val containerTint: Color,
    val containerBorder: Color,
    val topGlow: Color,
    val floorColor: Color
)

data class CreatureSkinItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val cost: Int,
    val previewColor: Color
)

data class ChallengeStage(
    val index: Int,
    val title: String,
    val description: String,
    val targetStage: Int? = null,
    val targetScore: Int? = null,
    val targetMerges: Int? = null,
    val maxDrops: Int? = null,
    val timeLimitSeconds: Int? = null,
    val rewardCoins: Int,
    val rewardXp: Int
)

data class DailyMission(
    val id: String,
    val title: String,
    val target: Int,
    val progress: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean
)

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val progress: Int,
    val rewardCoins: Int,
    val claimed: Boolean
)

data class DailyRewardDay(
    val day: Int,
    val coins: Int,
    val xp: Int,
    val label: String
)

data class RewardClaimSummary(
    val title: String,
    val coins: Int,
    val xp: Int,
    val newLevel: Int? = null
)

data class LeaderboardEntry(
    val score: Int,
    val mode: GameMode,
    val highestStage: Int,
    val bestCombo: Int,
    val timestampMillis: Long
)

data class GameSettings(
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.45f,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reducedEffects: Boolean = false
)

data class PlayerProgress(
    val xp: Int = 0,
    val level: Int = 1,
    val coins: Int = 150,
    val bestScoreClassic: Int = 0,
    val bestScoreTime: Int = 0,
    val bestScoreZeroG: Int = 0,
    val bestScoreFever: Int = 0,
    val bestScoreZen: Int = 0,
    val bestScoreChallenge: Int = 0,
    val totalMerges: Int = 0,
    val totalDrops: Int = 0,
    val totalGamesPlayed: Int = 0,
    val highestStageEver: Int = 0,
    val bestComboEver: Int = 1,
    val discoveredStages: Set<Int> = setOf(0, 1, 2),
    val unlockedThemes: Set<String> = setOf("candy_sky", "sunset_galaxy"),
    val selectedThemeId: String = "candy_sky",
    val unlockedSkins: Set<String> = setOf("classic_gloss"),
    val selectedSkinId: String = "classic_gloss",
    val adsRemoved: Boolean = false,
    val processedPurchaseTokens: Set<String> = emptySet(),
    val completedChallenges: Set<Int> = emptySet(),
    val dailyLoginStreak: Int = 0,
    val lastDailyClaimDayKey: String = "",
    val missionDayKey: String = "",
    val dailyChest3Claimed: Boolean = false,
    val dailyChest5Claimed: Boolean = false,
    val missions: List<DailyMission> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val settings: GameSettings = GameSettings()
) {
    fun bestScoreFor(mode: GameMode): Int = when (mode) {
        GameMode.CLASSIC -> bestScoreClassic
        GameMode.TIME_CHALLENGE -> bestScoreTime
        GameMode.ZERO_G -> bestScoreZeroG
        GameMode.FEVER_BLITZ -> bestScoreFever
        GameMode.ZEN -> bestScoreZen
        GameMode.CHALLENGE -> bestScoreChallenge
    }
}

enum class AppScreen {
    MENU,
    GAMEPLAY,
    COLLECTION,
    MISSIONS,
    LEADERBOARD,
    SHOP
}

enum class GameOverReason {
    OVERFLOW,
    TIME_UP,
    OUT_OF_DROPS,
    CHALLENGE_WON
}

data class GameSnapshot(
    val mode: GameMode = GameMode.CLASSIC,
    val challengeStage: ChallengeStage? = null,
    val bodies: List<CreatureBody> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val floatingScores: List<FloatingScore> = emptyList(),
    val shockwaves: List<ShockwaveRing> = emptyList(),
    val fusionArcs: List<FusionArc> = emptyList(),
    val currentStage: Int = 0,
    val nextStage: Int = 1,
    val aimX: Float = 300f,
    val canDrop: Boolean = true,
    val score: Int = 0,
    val bestScore: Int = 0,
    val comboCount: Int = 0,
    val bestCombo: Int = 1,
    val comboTimerFraction: Float = 0f,
    val totalMerges: Int = 0,
    val totalDrops: Int = 0,
    val highestStage: Int = 0,
    val coinsEarnedThisRun: Int = 0,
    val xpEarnedThisRun: Int = 0,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val gameOverReason: GameOverReason? = null,
    val timeRemainingSeconds: Float = 0f,
    val dangerProgress: Float = 0f, // 0..1 warning bar
    val slowMoRemaining: Float = 0f,
    val isHammerMode: Boolean = false,
    val powerUpCharges: Map<PowerUpType, Int> = PowerUpType.entries.associateWith { it.initialCharges },
    val screenShake: Float = 0f,
    val newlyUnlockedStageBanner: Int? = null,
    val comboCallout: String? = null,
    val completedQuestBanner: String? = null,
    val frameTick: Long = 0L
)
