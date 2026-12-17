package com.example.game.manager

import android.content.Context
import com.example.game.model.Achievement
import com.example.game.model.DailyMission
import com.example.game.model.GameMode
import com.example.game.model.GameSettings
import com.example.game.model.LeaderboardEntry
import com.example.game.model.PlayerProgress
import org.json.JSONArray
import org.json.JSONObject

/**
 * SaveManager: Local offline persistence for all player scores, progression, unlocks,
 * daily missions, achievements, local leaderboard, and audio/haptic settings.
 */
class SaveManager(context: Context) {

    companion object {
        private const val PREFS_NAME = "mega_fusion_save_v1"
        private const val KEY_PROGRESS_JSON = "player_progress_json"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProgress(): PlayerProgress {
        val raw = prefs.getString(KEY_PROGRESS_JSON, null) ?: return PlayerProgress()
        return try {
            decode(JSONObject(raw))
        } catch (_: Throwable) {
            PlayerProgress()
        }
    }

    fun saveProgress(progress: PlayerProgress) {
        try {
            val json = encode(progress).toString()
            prefs.edit().putString(KEY_PROGRESS_JSON, json).apply()
        } catch (_: Throwable) {
        }
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    internal fun encode(p: PlayerProgress): JSONObject {
        val root = JSONObject()
        root.put("xp", p.xp)
        root.put("level", p.level)
        root.put("coins", p.coins)
        root.put("bestScoreClassic", p.bestScoreClassic)
        root.put("bestScoreTime", p.bestScoreTime)
        root.put("bestScoreZeroG", p.bestScoreZeroG)
        root.put("bestScoreFever", p.bestScoreFever)
        root.put("bestScoreZen", p.bestScoreZen)
        root.put("bestScoreChallenge", p.bestScoreChallenge)
        root.put("totalMerges", p.totalMerges)
        root.put("totalDrops", p.totalDrops)
        root.put("totalGamesPlayed", p.totalGamesPlayed)
        root.put("highestStageEver", p.highestStageEver)
        root.put("bestComboEver", p.bestComboEver)
        root.put("selectedThemeId", p.selectedThemeId)
        root.put("selectedSkinId", p.selectedSkinId)
        root.put("adsRemoved", p.adsRemoved)
        root.put("dailyLoginStreak", p.dailyLoginStreak)
        root.put("lastDailyClaimDayKey", p.lastDailyClaimDayKey)
        root.put("missionDayKey", p.missionDayKey)
        root.put("dailyChest3Claimed", p.dailyChest3Claimed)
        root.put("dailyChest5Claimed", p.dailyChest5Claimed)

        root.put("discoveredStages", JSONArray(p.discoveredStages.toList()))
        root.put("unlockedThemes", JSONArray(p.unlockedThemes.toList()))
        root.put("unlockedSkins", JSONArray(p.unlockedSkins.toList()))
        root.put("processedPurchaseTokens", JSONArray(p.processedPurchaseTokens.toList()))
        root.put("completedChallenges", JSONArray(p.completedChallenges.toList()))

        val missionsArr = JSONArray()
        for (m in p.missions) {
            missionsArr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("target", m.target)
                    put("progress", m.progress)
                    put("rewardCoins", m.rewardCoins)
                    put("rewardXp", m.rewardXp)
                    put("claimed", m.claimed)
                }
            )
        }
        root.put("missions", missionsArr)

        val achArr = JSONArray()
        for (a in p.achievements) {
            achArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("description", a.description)
                    put("target", a.target)
                    put("progress", a.progress)
                    put("rewardCoins", a.rewardCoins)
                    put("claimed", a.claimed)
                }
            )
        }
        root.put("achievements", achArr)

        val lbArr = JSONArray()
        for (e in p.leaderboard) {
            lbArr.put(
                JSONObject().apply {
                    put("score", e.score)
                    put("mode", e.mode.name)
                    put("highestStage", e.highestStage)
                    put("bestCombo", e.bestCombo)
                    put("timestampMillis", e.timestampMillis)
                }
            )
        }
        root.put("leaderboard", lbArr)

        root.put(
            "settings",
            JSONObject().apply {
                put("sfxVolume", p.settings.sfxVolume.toDouble())
                put("musicVolume", p.settings.musicVolume.toDouble())
                put("sfxEnabled", p.settings.sfxEnabled)
                put("musicEnabled", p.settings.musicEnabled)
                put("hapticsEnabled", p.settings.hapticsEnabled)
                put("reducedEffects", p.settings.reducedEffects)
            }
        )
        return root
    }

    internal fun decode(root: JSONObject): PlayerProgress {
        fun intSet(key: String, default: Set<Int>): Set<Int> {
            val arr = root.optJSONArray(key) ?: return default
            val result = mutableSetOf<Int>()
            for (i in 0 until arr.length()) result.add(arr.optInt(i))
            return result
        }

        fun stringSet(key: String, default: Set<String>): Set<String> {
            val arr = root.optJSONArray(key) ?: return default
            val result = mutableSetOf<String>()
            for (i in 0 until arr.length()) result.add(arr.optString(i))
            return result
        }

        val missions = mutableListOf<DailyMission>()
        root.optJSONArray("missions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                missions.add(
                    DailyMission(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        target = o.optInt("target", 1),
                        progress = o.optInt("progress", 0),
                        rewardCoins = o.optInt("rewardCoins", 25),
                        rewardXp = o.optInt("rewardXp", 50),
                        claimed = o.optBoolean("claimed", false)
                    )
                )
            }
        }

        val achievements = mutableListOf<Achievement>()
        root.optJSONArray("achievements")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                achievements.add(
                    Achievement(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        description = o.optString("description"),
                        target = o.optInt("target", 1),
                        progress = o.optInt("progress", 0),
                        rewardCoins = o.optInt("rewardCoins", 50),
                        claimed = o.optBoolean("claimed", false)
                    )
                )
            }
        }

        val leaderboard = mutableListOf<LeaderboardEntry>()
        root.optJSONArray("leaderboard")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val modeName = o.optString("mode", GameMode.CLASSIC.name)
                val mode = GameMode.entries.firstOrNull { it.name == modeName } ?: GameMode.CLASSIC
                leaderboard.add(
                    LeaderboardEntry(
                        score = o.optInt("score", 0),
                        mode = mode,
                        highestStage = o.optInt("highestStage", 0),
                        bestCombo = o.optInt("bestCombo", 1),
                        timestampMillis = o.optLong("timestampMillis", 0L)
                    )
                )
            }
        }

        val sObj = root.optJSONObject("settings")
        val settings = if (sObj != null) {
            GameSettings(
                sfxVolume = sObj.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                musicVolume = sObj.optDouble("musicVolume", 0.45).toFloat().coerceIn(0f, 1f),
                sfxEnabled = sObj.optBoolean("sfxEnabled", true),
                musicEnabled = sObj.optBoolean("musicEnabled", true),
                hapticsEnabled = sObj.optBoolean("hapticsEnabled", true),
                reducedEffects = sObj.optBoolean("reducedEffects", false)
            )
        } else {
            GameSettings()
        }

        return PlayerProgress(
            xp = root.optInt("xp", 0),
            level = root.optInt("level", 1).coerceAtLeast(1),
            coins = root.optInt("coins", 150),
            bestScoreClassic = root.optInt("bestScoreClassic", 0),
            bestScoreTime = root.optInt("bestScoreTime", 0),
            bestScoreZeroG = root.optInt("bestScoreZeroG", 0),
            bestScoreFever = root.optInt("bestScoreFever", 0),
            bestScoreZen = root.optInt("bestScoreZen", 0),
            bestScoreChallenge = root.optInt("bestScoreChallenge", 0),
            totalMerges = root.optInt("totalMerges", 0),
            totalDrops = root.optInt("totalDrops", 0),
            totalGamesPlayed = root.optInt("totalGamesPlayed", 0),
            highestStageEver = root.optInt("highestStageEver", 0),
            bestComboEver = root.optInt("bestComboEver", 1).coerceAtLeast(1),
            discoveredStages = intSet("discoveredStages", setOf(0, 1, 2)),
            unlockedThemes = stringSet("unlockedThemes", setOf("candy_sky", "sunset_galaxy")) + "sunset_galaxy",
            selectedThemeId = root.optString("selectedThemeId", "candy_sky"),
            unlockedSkins = stringSet("unlockedSkins", setOf("classic_gloss")),
            selectedSkinId = root.optString("selectedSkinId", "classic_gloss"),
            adsRemoved = root.optBoolean("adsRemoved", false),
            processedPurchaseTokens = stringSet("processedPurchaseTokens", emptySet()),
            completedChallenges = intSet("completedChallenges", emptySet()),
            dailyLoginStreak = root.optInt("dailyLoginStreak", 0),
            lastDailyClaimDayKey = root.optString("lastDailyClaimDayKey", ""),
            missionDayKey = root.optString("missionDayKey", ""),
            dailyChest3Claimed = root.optBoolean("dailyChest3Claimed", false),
            dailyChest5Claimed = root.optBoolean("dailyChest5Claimed", false),
            missions = missions,
            achievements = achievements,
            leaderboard = leaderboard,
            settings = settings
        )
    }
}
