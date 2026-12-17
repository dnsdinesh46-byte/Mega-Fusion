package com.example.game.manager

import com.example.game.model.Achievement
import com.example.game.model.ChallengeStage
import com.example.game.model.DailyMission
import com.example.game.model.DailyRewardDay
import com.example.game.model.GameMode
import com.example.game.model.LeaderboardEntry
import com.example.game.model.PlayerProgress
import com.example.game.model.RewardClaimSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.random.Random

data class ClaimOutcome(
    val progress: PlayerProgress,
    val summary: RewardClaimSummary?
)

/**
 * ProgressionManager: Manages player levels, XP curve, 7-day daily login streak rewards,
 * rotating daily missions, milestone chests, achievements, challenge stages, shop, and leaderboard.
 */
object ProgressionManager {

    const val CHEST_3_REQUIRED = 3
    const val CHEST_3_COINS = 100
    const val CHEST_3_XP = 120

    const val CHEST_5_REQUIRED = 5
    const val CHEST_5_COINS = 250
    const val CHEST_5_XP = 300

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

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun previousDayKey(dayKey: String): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = runCatching { fmt.parse(dayKey) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return fmt.format(cal.time)
    }

    fun secondsUntilMidnight(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return ((cal.timeInMillis - nowMillis) / 1000L).coerceAtLeast(0L)
    }

    fun formatCountdown(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val h = clamped / 3600L
        val m = (clamped % 3600L) / 60L
        val s = clamped % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun xpRequiredForLevel(level: Int): Int = 120 + (level - 1) * 90

    fun levelProgressFraction(progress: PlayerProgress): Float {
        val needed = xpRequiredForLevel(progress.level).coerceAtLeast(1)
        return (progress.xp.toFloat() / needed.toFloat()).coerceIn(0f, 1f)
    }

    fun ensureInitialized(
        progress: PlayerProgress,
        today: String = todayKey()
    ): PlayerProgress {
        val dayChanged = progress.missionDayKey != today
        val updatedMissions = if (dayChanged || progress.missions.isEmpty()) {
            dailyMissionsForDay(today)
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
            unlockedThemes = progress.unlockedThemes + "sunset_galaxy",
            dailyChest3Claimed = if (dayChanged) false else progress.dailyChest3Claimed,
            dailyChest5Claimed = if (dayChanged) false else progress.dailyChest5Claimed,
            missions = updatedMissions,
            achievements = syncAchievementProgress(progress, updatedAchievements)
        )
    }

    fun canClaimDailyReward(
        progress: PlayerProgress,
        today: String = todayKey()
    ): Boolean = progress.lastDailyClaimDayKey != today

    fun nextDailyStreakDay(
        progress: PlayerProgress,
        today: String = todayKey()
    ): Int {
        if (!canClaimDailyReward(progress, today)) {
            return progress.dailyLoginStreak.coerceIn(1, 7)
        }
        val yesterday = previousDayKey(today)
        return if (progress.lastDailyClaimDayKey == yesterday) {
            (progress.dailyLoginStreak % 7) + 1
        } else {
            1
        }
    }

    fun claimDailyReward(
        progress: PlayerProgress,
        today: String = todayKey()
    ): PlayerProgress = claimDailyRewardWithSummary(progress, today).progress

    fun claimDailyRewardWithSummary(
        progress: PlayerProgress,
        today: String = todayKey()
    ): ClaimOutcome {
        if (!canClaimDailyReward(progress, today)) return ClaimOutcome(progress, null)
        val nextStreak = nextDailyStreakDay(progress, today)
        val reward = dailyRewards[(nextStreak - 1).coerceIn(0, dailyRewards.lastIndex)]
        val beforeLevel = progress.level
        val updated = addXpAndCoins(
            progress.copy(
                dailyLoginStreak = nextStreak,
                lastDailyClaimDayKey = today
            ),
            xpGain = reward.xp,
            coinGain = reward.coins
        )
        val leveledUpTo = if (updated.level > beforeLevel) updated.level else null
        return ClaimOutcome(
            progress = updated,
            summary = RewardClaimSummary(
                title = "Day $nextStreak: ${reward.label}",
                coins = updated.coins - progress.coins,
                xp = reward.xp,
                newLevel = leveledUpTo
            )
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
                "daily_merges_25", "daily_merges_50" ->
                    m.copy(progress = (m.progress + 1).coerceAtMost(m.target))
                "daily_combo_2", "daily_combo_3" ->
                    if (comboCount >= 3) m.copy(progress = (m.progress + 1).coerceAtMost(m.target)) else m
                "daily_combo_4" ->
                    if (comboCount >= 4) m.copy(progress = 1) else m
                "daily_reach_stage_5" ->
                    if (resultingStage >= 4) m.copy(progress = 1) else m
                "daily_reach_stage_6" ->
                    if (resultingStage >= 5) m.copy(progress = 1) else m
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
            when (m.id) {
                "daily_drops_40", "daily_drops_75" ->
                    m.copy(progress = (m.progress + 1).coerceAtMost(m.target))
                else -> m
            }
        }
        return progress.copy(
            totalDrops = progress.totalDrops + 1,
            missions = updatedMissions
        )
    }

    fun recordPowerUpUsed(progress: PlayerProgress): PlayerProgress {
        val updatedMissions = progress.missions.map { m ->
            if (m.id == "daily_powerup_2") {
                m.copy(progress = (m.progress + 1).coerceAtMost(m.target))
            } else m
        }
        return progress.copy(missions = updatedMissions)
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
        val newZeroG = if (mode == GameMode.ZERO_G) max(progress.bestScoreZeroG, score) else progress.bestScoreZeroG
        val newFever = if (mode == GameMode.FEVER_BLITZ) max(progress.bestScoreFever, score) else progress.bestScoreFever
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
            when (m.id) {
                "daily_score_1500" -> if (score >= 1500) m.copy(progress = 1) else m
                "daily_score_3000" -> if (score >= 3000) m.copy(progress = 1) else m
                "daily_finish_2_games" -> m.copy(progress = (m.progress + 1).coerceAtMost(m.target))
                else -> m
            }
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
                bestScoreZeroG = newZeroG,
                bestScoreFever = newFever,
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

    fun newlyCompletedMissions(before: PlayerProgress, after: PlayerProgress): List<DailyMission> {
        val beforeById = before.missions.associateBy { it.id }
        return after.missions.filter { m ->
            val prev = beforeById[m.id]
            !m.claimed && m.progress >= m.target && (prev == null || prev.progress < prev.target)
        }
    }

    fun claimedMissionCount(progress: PlayerProgress): Int =
        progress.missions.count { it.claimed }

    fun isMilestoneChestReady(progress: PlayerProgress, tier: Int): Boolean {
        val claimed = claimedMissionCount(progress)
        return when (tier) {
            CHEST_3_REQUIRED -> !progress.dailyChest3Claimed && claimed >= CHEST_3_REQUIRED
            CHEST_5_REQUIRED -> !progress.dailyChest5Claimed && claimed >= CHEST_5_REQUIRED
            else -> false
        }
    }

    fun claimMission(progress: PlayerProgress, missionId: String): PlayerProgress =
        claimMissionWithSummary(progress, missionId).progress

    fun claimMissionWithSummary(progress: PlayerProgress, missionId: String): ClaimOutcome {
        val mission = progress.missions.firstOrNull { it.id == missionId } ?: return ClaimOutcome(progress, null)
        if (mission.claimed || mission.progress < mission.target) return ClaimOutcome(progress, null)
        val updated = progress.missions.map {
            if (it.id == missionId) it.copy(claimed = true) else it
        }
        val beforeLevel = progress.level
        val after = addXpAndCoins(progress.copy(missions = updated), mission.rewardXp, mission.rewardCoins)
        return ClaimOutcome(
            progress = after,
            summary = RewardClaimSummary(
                title = "Quest Complete!",
                coins = after.coins - progress.coins,
                xp = mission.rewardXp,
                newLevel = if (after.level > beforeLevel) after.level else null
            )
        )
    }

    fun claimDailyMilestoneChestWithSummary(progress: PlayerProgress, tier: Int): ClaimOutcome {
        if (!isMilestoneChestReady(progress, tier)) return ClaimOutcome(progress, null)
        val (rewardCoins, rewardXp, label, updatedFlag) = when (tier) {
            CHEST_3_REQUIRED -> Quad(
                CHEST_3_COINS,
                CHEST_3_XP,
                "Silver Quest Chest!",
                progress.copy(dailyChest3Claimed = true)
            )
            CHEST_5_REQUIRED -> Quad(
                CHEST_5_COINS,
                CHEST_5_XP,
                "Grand Jackpot Chest!",
                progress.copy(dailyChest5Claimed = true)
            )
            else -> return ClaimOutcome(progress, null)
        }
        val beforeLevel = progress.level
        val after = addXpAndCoins(updatedFlag, xpGain = rewardXp, coinGain = rewardCoins)
        return ClaimOutcome(
            progress = after,
            summary = RewardClaimSummary(
                title = label,
                coins = after.coins - progress.coins,
                xp = rewardXp,
                newLevel = if (after.level > beforeLevel) after.level else null
            )
        )
    }

    fun claimAllDailyRewardsWithSummary(progress: PlayerProgress): ClaimOutcome {
        var current = progress
        var totalXp = 0
        var claimedSomething = false

        val readyMissions = current.missions.filter { !it.claimed && it.progress >= it.target }
        if (readyMissions.isNotEmpty()) {
            val readyIds = readyMissions.map { it.id }.toSet()
            val updatedMissions = current.missions.map {
                if (it.id in readyIds) it.copy(claimed = true) else it
            }
            val missionCoins = readyMissions.sumOf { it.rewardCoins }
            val missionXp = readyMissions.sumOf { it.rewardXp }
            current = addXpAndCoins(current.copy(missions = updatedMissions), xpGain = missionXp, coinGain = missionCoins)
            totalXp += missionXp
            claimedSomething = true
        }

        if (isMilestoneChestReady(current, CHEST_3_REQUIRED)) {
            current = addXpAndCoins(current.copy(dailyChest3Claimed = true), xpGain = CHEST_3_XP, coinGain = CHEST_3_COINS)
            totalXp += CHEST_3_XP
            claimedSomething = true
        }

        if (isMilestoneChestReady(current, CHEST_5_REQUIRED)) {
            current = addXpAndCoins(current.copy(dailyChest5Claimed = true), xpGain = CHEST_5_XP, coinGain = CHEST_5_COINS)
            totalXp += CHEST_5_XP
            claimedSomething = true
        }

        if (!claimedSomething) return ClaimOutcome(progress, null)

        val leveledUpTo = if (current.level > progress.level) current.level else null
        return ClaimOutcome(
            progress = current,
            summary = RewardClaimSummary(
                title = "All Daily Rewards Claimed!",
                coins = current.coins - progress.coins,
                xp = totalXp,
                newLevel = leveledUpTo
            )
        )
    }

    fun claimAchievement(progress: PlayerProgress, achievementId: String): PlayerProgress =
        claimAchievementWithSummary(progress, achievementId).progress

    fun claimAchievementWithSummary(progress: PlayerProgress, achievementId: String): ClaimOutcome {
        val ach = progress.achievements.firstOrNull { it.id == achievementId } ?: return ClaimOutcome(progress, null)
        if (ach.claimed || ach.progress < ach.target) return ClaimOutcome(progress, null)
        val updated = progress.achievements.map {
            if (it.id == achievementId) it.copy(claimed = true) else it
        }
        val beforeLevel = progress.level
        val after = addXpAndCoins(progress.copy(achievements = updated), xpGain = 80, coinGain = ach.rewardCoins)
        return ClaimOutcome(
            progress = after,
            summary = RewardClaimSummary(
                title = "Trophy: ${ach.title}",
                coins = after.coins - progress.coins,
                xp = 80,
                newLevel = if (after.level > beforeLevel) after.level else null
            )
        )
    }

    fun claimAllAchievementsWithSummary(progress: PlayerProgress): ClaimOutcome {
        val ready = progress.achievements.filter { !it.claimed && it.progress >= it.target }
        if (ready.isEmpty()) return ClaimOutcome(progress, null)
        val readyIds = ready.map { it.id }.toSet()
        val updated = progress.achievements.map {
            if (it.id in readyIds) it.copy(claimed = true) else it
        }
        val totalCoins = ready.sumOf { it.rewardCoins }
        val totalXp = ready.size * 80
        val beforeLevel = progress.level
        val after = addXpAndCoins(progress.copy(achievements = updated), xpGain = totalXp, coinGain = totalCoins)
        return ClaimOutcome(
            progress = after,
            summary = RewardClaimSummary(
                title = "${ready.size} Trophies Claimed!",
                coins = after.coins - progress.coins,
                xp = totalXp,
                newLevel = if (after.level > beforeLevel) after.level else null
            )
        )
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

    fun claimableDailyCount(progress: PlayerProgress): Int {
        val missions = progress.missions.count { !it.claimed && it.progress >= it.target }
        val chest3 = if (isMilestoneChestReady(progress, CHEST_3_REQUIRED)) 1 else 0
        val chest5 = if (isMilestoneChestReady(progress, CHEST_5_REQUIRED)) 1 else 0
        return missions + chest3 + chest5
    }

    fun claimableAchievementCount(progress: PlayerProgress): Int =
        progress.achievements.count { !it.claimed && it.progress >= it.target }

    fun hasClaimableRewards(progress: PlayerProgress, today: String = todayKey()): Boolean =
        canClaimDailyReward(progress, today) ||
            claimableDailyCount(progress) > 0 ||
            claimableAchievementCount(progress) > 0

    fun hasClaimableQuestsOrTrophies(progress: PlayerProgress): Boolean =
        claimableDailyCount(progress) > 0 || claimableAchievementCount(progress) > 0

    fun dailyMissionsForDay(dayKey: String): List<DailyMission> {
        val rng = Random(dayKey.hashCode().toLong())
        val mergeBucket = listOf(
            DailyMission("daily_merges_25", "Perform 25 Creature Merges", 25, 0, 75, 100, false),
            DailyMission("daily_merges_50", "Perform 50 Creature Merges", 50, 0, 140, 180, false)
        )
        val dropBucket = listOf(
            DailyMission("daily_drops_40", "Drop 40 Creatures", 40, 0, 50, 70, false),
            DailyMission("daily_drops_75", "Drop 75 Creatures", 75, 0, 95, 125, false)
        )
        val comboBucket = listOf(
            DailyMission("daily_combo_2", "Land 2 Super Combos (3x+)", 2, 0, 100, 140, false),
            DailyMission("daily_combo_4", "Trigger a 4x Mega Combo", 1, 0, 130, 170, false)
        )
        val evoBucket = listOf(
            DailyMission("daily_reach_stage_5", "Evolve Pina-Knight (Lv.5)", 1, 0, 90, 120, false),
            DailyMission("daily_reach_stage_6", "Evolve Coco-Rex (Lv.6)", 1, 0, 150, 200, false)
        )
        val matchBucket = listOf(
            DailyMission("daily_score_1500", "Score 1,500+ in One Game", 1, 0, 120, 160, false),
            DailyMission("daily_score_3000", "Score 3,000+ in One Game", 1, 0, 180, 230, false),
            DailyMission("daily_powerup_2", "Use 2 Power-Ups in Matches", 2, 0, 85, 110, false),
            DailyMission("daily_finish_2_games", "Complete 2 Full Matches", 2, 0, 95, 130, false)
        )
        return listOf(
            mergeBucket[rng.nextInt(mergeBucket.size)],
            dropBucket[rng.nextInt(dropBucket.size)],
            comboBucket[rng.nextInt(comboBucket.size)],
            evoBucket[rng.nextInt(evoBucket.size)],
            matchBucket[rng.nextInt(matchBucket.size)]
        )
    }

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

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
