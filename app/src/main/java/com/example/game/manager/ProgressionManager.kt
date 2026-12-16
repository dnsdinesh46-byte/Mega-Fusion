package com.example.game.manager

import com.example.game.model.Achievement
import com.example.game.model.ChallengeStage
import com.example.game.model.DailyMission
import com.example.game.model.DailyRewardDay
import com.example.game.model.GameMode
import com.example.game.model.LeaderboardEntry
import com.example.game.model.PlayerProgress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

/**
 * ProgressionManager: Manages player levels, XP curve, 7-day daily login rewards,
 * daily missions, achievements, challenge stages, theme/skin shop, and local leaderboard.
 */
object ProgressionManager {

    val dailyRewards: List<DailyRewardDay> = listOf(
        DailyRewardDay(1, coins = 60, xp = 50, label = "Welcome Gift"),
        DailyRewardDay(2, coins = 90, xp = 80, label = "Fusion Boost"),
        DailyRewardDay(3, coins = 120, xp = 120, label = "Coin Cache"),
        DailyRewardDay(4, coins = 160, xp = 160, label = "Combo Bonus"),
        DailyRewardDay(5, coins = 220, xp = 200, label = "Prism Stash"),
        DailyRewardDay(6, coins = 300, xp = 260, label = "Royal Vault"),
        DailyRewardDay(7, coins = 500, xp = 450, label = "MEGA JACKPOT")
    )

    val challengeStages: List<ChallengeStage> = listOf(
        ChallengeStage(
            index = 0,
            title = "Stage 1: Citrus Spark",
            description = "Evolve Zestzilla (Lv.4) within 26 drops.",
            targetStage = 3,
            maxDrops = 26,
            rewardCoins = 120,
            rewardXp = 150
        ),
        ChallengeStage(
            index = 1,
            title = "Stage 2: Merge Blitz",
            description = "Trigger 16 merges in 75 seconds.",
            targetMerges = 16,
            timeLimitSeconds = 75,
            rewardCoins = 160,
            rewardXp = 210
        ),
        ChallengeStage(
            index = 2,
            title = "Stage 3: Crown the King",
            description = "Forge Coco-Rex (Lv.6) in the arena.",
            targetStage = 5,
            maxDrops = 55,
            rewardCoins = 240,
            rewardXp = 320
        ),
        ChallengeStage(
            index = 3,
            title = "Stage 4: Score Frenzy",
            description = "Reach 2,500 points in 90 seconds.",
            targetScore = 2500,
            timeLimitSeconds = 90,
            rewardCoins = 300,
            rewardXp = 400
        ),
        ChallengeStage(
            index = 4,
            title = "Stage 5: Melon Legend",
            description = "Awaken Melon-Chomp (Lv.7) with precision.",
            targetStage = 6,
            maxDrops = 75,
            rewardCoins = 450,
            rewardXp = 600
        )
    )

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun xpRequiredForLevel(level: Int): Int = 120 + (level - 1) * 90

    fun levelProgressFraction(progress: PlayerProgress): Float {
        val needed = xpRequiredForLevel(progress.level).coerceAtLeast(1)
        return (progress.xp.toFloat() / needed.toFloat()).coerceIn(0f, 1f)
    }

    fun ensureInitialized(progress: PlayerProgress): PlayerProgress {
        val today = todayKey()
        val updatedMissions = if (progress.missionDayKey != today || progress.missions.isEmpty()) {
            defaultDailyMissions()
        } else {
            progress.missions
        }
        val updatedAchievements = if (progress.achievements.isEmpty()) {
            defaultAchievements()
        } else {
            progress.achievements
        }
        return progress.copy(
            missionDayKey = today,
            missions = updatedMissions,
            achievements = syncAchievementProgress(progress, updatedAchievements)
        )
    }

    fun canClaimDailyReward(progress: PlayerProgress): Boolean =
        progress.lastDailyClaimDayKey != todayKey()

    fun claimDailyReward(progress: PlayerProgress): PlayerProgress {
        if (!canClaimDailyReward(progress)) return progress
        val nextStreak = (progress.dailyLoginStreak % 7) + 1
        val reward = dailyRewards[(nextStreak - 1).coerceIn(0, dailyRewards.lastIndex)]
        return addXpAndCoins(
            progress.copy(
                dailyLoginStreak = nextStreak,
                lastDailyClaimDayKey = todayKey()
            ),
            xpGain = reward.xp,
            coinGain = reward.coins
        )
    }

    fun addXpAndCoins(progress: PlayerProgress, xpGain: Int, coinGain: Int): PlayerProgress {
        var xp = progress.xp + xpGain
        var level = progress.level
        var coins = progress.coins + coinGain
        while (xp >= xpRequiredForLevel(level)) {
            xp -= xpRequiredForLevel(level)
            level++
            coins += 40 // Level-up bonus coins!
        }
        return progress.copy(xp = xp, level = level, coins = coins)
    }

    fun recordMergeProgress(
        progress: PlayerProgress,
        resultingStage: Int,
        comboCount: Int,
        coinsEarned: Int,
        xpEarned: Int
    ): PlayerProgress {
        val withCurrency = addXpAndCoins(progress, xpGain = xpEarned, coinGain = coinsEarned)
        val newDiscovered = withCurrency.discoveredStages + resultingStage
        val updatedMissions = withCurrency.missions.map { m ->
            when (m.id) {
                "daily_merges_25" -> m.copy(progress = (m.progress + 1).coerceAtMost(m.target))
                "daily_combo_3" -> if (comboCount >= 3) m.copy(progress = (m.progress + 1).coerceAtMost(m.target)) else m
                "daily_reach_stage_5" -> if (resultingStage >= 4) m.copy(progress = 1) else m
                else -> m
            }
        }
        val next = withCurrency.copy(
            totalMerges = withCurrency.totalMerges + 1,
            highestStageEver = max(withCurrency.highestStageEver, resultingStage),
            bestComboEver = max(withCurrency.bestComboEver, comboCount),
            discoveredStages = newDiscovered,
            missions = updatedMissions
        )
        return next.copy(achievements = syncAchievementProgress(next, next.achievements))
    }

    fun recordDrop(progress: PlayerProgress): PlayerProgress {
        val updatedMissions = progress.missions.map { m ->
            if (m.id == "daily_drops_40") m.copy(progress = (m.progress + 1).coerceAtMost(m.target)) else m
        }
        return progress.copy(
            totalDrops = progress.totalDrops + 1,
            missions = updatedMissions
        )
    }

    fun recordGameFinished(
        progress: PlayerProgress,
        mode: GameMode,
        score: Int,
        highestStage: Int,
        bestCombo: Int,
        challengeWonIndex: Int?
    ): PlayerProgress {
        val newClassic = if (mode == GameMode.CLASSIC) max(progress.bestScoreClassic, score) else progress.bestScoreClassic
        val newTime = if (mode == GameMode.TIME_CHALLENGE) max(progress.bestScoreTime, score) else progress.bestScoreTime
        val newZen = if (mode == GameMode.ZEN) max(progress.bestScoreZen, score) else progress.bestScoreZen
        val newChallenge = if (mode == GameMode.CHALLENGE) max(progress.bestScoreChallenge, score) else progress.bestScoreChallenge

        val entry = LeaderboardEntry(
            score = score,
            mode = mode,
            highestStage = highestStage,
            bestCombo = bestCombo,
            timestampMillis = System.currentTimeMillis()
        )
        val updatedBoard = (progress.leaderboard + entry)
            .filter { it.score > 0 }
            .sortedByDescending { it.score }
            .take(25)

        val updatedMissions = progress.missions.map { m ->
            if (m.id == "daily_score_1500" && score >= 1500) m.copy(progress = 1) else m
        }

        val completedChallenges = if (challengeWonIndex != null) {
            progress.completedChallenges + challengeWonIndex
        } else {
            progress.completedChallenges
        }

        val bonusCoins = if (challengeWonIndex != null && !progress.completedChallenges.contains(challengeWonIndex)) {
            challengeStages.getOrNull(challengeWonIndex)?.rewardCoins ?: 0
        } else 0
        val bonusXp = if (challengeWonIndex != null && !progress.completedChallenges.contains(challengeWonIndex)) {
            challengeStages.getOrNull(challengeWonIndex)?.rewardXp ?: 0
        } else 0

        val base = addXpAndCoins(
            progress.copy(
                bestScoreClassic = newClassic,
                bestScoreTime = newTime,
                bestScoreZen = newZen,
                bestScoreChallenge = newChallenge,
                totalGamesPlayed = progress.totalGamesPlayed + 1,
                completedChallenges = completedChallenges,
                missions = updatedMissions,
                leaderboard = updatedBoard
            ),
            xpGain = bonusXp,
            coinGain = bonusCoins
        )
        return base.copy(achievements = syncAchievementProgress(base, base.achievements))
    }

    fun claimMission(progress: PlayerProgress, missionId: String): PlayerProgress {
        val mission = progress.missions.firstOrNull { it.id == missionId } ?: return progress
        if (mission.claimed || mission.progress < mission.target) return progress
        val updated = progress.missions.map {
            if (it.id == missionId) it.copy(claimed = true) else it
        }
        return addXpAndCoins(progress.copy(missions = updated), mission.rewardXp, mission.rewardCoins)
    }

    fun claimAchievement(progress: PlayerProgress, achievementId: String): PlayerProgress {
        val ach = progress.achievements.firstOrNull { it.id == achievementId } ?: return progress
        if (ach.claimed || ach.progress < ach.target) return progress
        val updated = progress.achievements.map {
            if (it.id == achievementId) it.copy(claimed = true) else it
        }
        return addXpAndCoins(progress.copy(achievements = updated), xpGain = 80, coinGain = ach.rewardCoins)
    }

    fun unlockOrSelectTheme(progress: PlayerProgress, themeId: String): PlayerProgress {
        val theme = CharacterManager.themeById(themeId)
        if (progress.unlockedThemes.contains(theme.id)) {
            return progress.copy(selectedThemeId = theme.id)
        }
        if (progress.coins < theme.cost) return progress
        return progress.copy(
            coins = progress.coins - theme.cost,
            unlockedThemes = progress.unlockedThemes + theme.id,
            selectedThemeId = theme.id
        )
    }

    fun unlockOrSelectSkin(progress: PlayerProgress, skinId: String): PlayerProgress {
        val skin = CharacterManager.skinById(skinId)
        if (progress.unlockedSkins.contains(skin.id)) {
            return progress.copy(selectedSkinId = skin.id)
        }
        if (progress.coins < skin.cost) return progress
        return progress.copy(
            coins = progress.coins - skin.cost,
            unlockedSkins = progress.unlockedSkins + skin.id,
            selectedSkinId = skin.id
        )
    }

    fun hasClaimableRewards(progress: PlayerProgress): Boolean =
        canClaimDailyReward(progress) ||
            progress.missions.any { !it.claimed && it.progress >= it.target } ||
            progress.achievements.any { !it.claimed && it.progress >= it.target }

    private fun defaultDailyMissions(): List<DailyMission> = listOf(
        DailyMission("daily_merges_25", "Perform 25 Creature Merges", 25, 0, 75, 100, false),
        DailyMission("daily_drops_40", "Drop 40 Creatures", 40, 0, 50, 70, false),
        DailyMission("daily_combo_3", "Land 2 Super Combos (3x+)", 2, 0, 100, 140, false),
        DailyMission("daily_reach_stage_5", "Evolve Pina-Knight (Lv.5)", 1, 0, 90, 120, false),
        DailyMission("daily_score_1500", "Score 1,500+ in One Game", 1, 0, 120, 160, false)
    )

    private fun defaultAchievements(): List<Achievement> = listOf(
        Achievement("ach_first_merge", "First Spark", "Complete your first creature merge.", 1, 0, 30, false),
        Achievement("ach_merges_50", "Merge Rookie", "Complete 50 total merges.", 50, 0, 80, false),
        Achievement("ach_merges_250", "Fusion Master", "Complete 250 total merges.", 250, 0, 200, false),
        Achievement("ach_combo_4", "Chain Reaction", "Trigger a 4x combo chain.", 4, 0, 110, false),
        Achievement("ach_melon", "Summer Beast", "Discover Melon-Chomp (Stage 7).", 6, 0, 140, false),
        Achievement("ach_rainbow", "Prism Awakened", "Discover Prismo-Blob (Stage 9).", 8, 0, 240, false),
        Achievement("ach_omega", "OMEGA LEGEND", "Discover the Legendary Mega Fusion Boss!", 10, 0, 500, false),
        Achievement("ach_score_5000", "High Roller", "Score 5,000+ points in Classic Mode.", 5000, 0, 180, false),
        Achievement("ach_collector", "Creature Scholar", "Discover 8 unique evolution stages.", 8, 0, 220, false),
        Achievement("ach_challenges", "Challenger", "Clear 3 Challenge Mode stages.", 3, 0, 260, false)
    )

    private fun syncAchievementProgress(
        p: PlayerProgress,
        current: List<Achievement>
    ): List<Achievement> = current.map { a ->
        val value = when (a.id) {
            "ach_first_merge", "ach_merges_50", "ach_merges_250" -> p.totalMerges
            "ach_combo_4" -> p.bestComboEver
            "ach_melon", "ach_rainbow", "ach_omega" -> p.highestStageEver
            "ach_score_5000" -> p.bestScoreClassic
            "ach_collector" -> p.discoveredStages.size
            "ach_challenges" -> p.completedChallenges.size
            else -> a.progress
        }
        a.copy(progress = max(a.progress, value).coerceAtMost(a.target))
    }
}
