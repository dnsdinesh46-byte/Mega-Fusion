package com.example.game.manager

import kotlin.math.max
import kotlin.math.min

/**
 * ScoreManager: Tracks live score, chain combo timer & multiplier, coins, and XP earned in a run.
 */
class ScoreManager {

    companion object {
        const val COMBO_WINDOW_SECONDS = 2.3f
    }

    data class MergeScoreResult(
        val points: Int,
        val comboCount: Int,
        val coins: Int,
        val xp: Int
    )

    var score: Int = 0
        private set
    var comboCount: Int = 0
        private set
    var bestCombo: Int = 1
        private set
    var comboTimer: Float = 0f
        private set
    var totalMerges: Int = 0
        private set
    var highestStage: Int = 0
        private set
    var coinsEarned: Int = 0
        private set
    var xpEarned: Int = 0
        private set

    fun reset() {
        score = 0
        comboCount = 0
        bestCombo = 1
        comboTimer = 0f
        totalMerges = 0
        highestStage = 0
        coinsEarned = 0
        xpEarned = 0
    }

    fun updateTimer(dt: Float) {
        if (comboTimer > 0f) {
            comboTimer = max(0f, comboTimer - dt)
            if (comboTimer <= 0f) {
                comboCount = 0
            }
        }
    }

    fun comboTimerFraction(): Float =
        if (comboCount > 0) (comboTimer / COMBO_WINDOW_SECONDS).coerceIn(0f, 1f) else 0f

    fun registerMerge(resultingStage: Int, isSupernova: Boolean): MergeScoreResult {
        totalMerges++
        if (resultingStage > highestStage) {
            highestStage = resultingStage
        }

        if (comboTimer > 0f) {
            comboCount++
        } else {
            comboCount = 1
        }
        comboTimer = COMBO_WINDOW_SECONDS
        if (comboCount > bestCombo) {
            bestCombo = comboCount
        }

        val def = CharacterManager.get(resultingStage)
        val base = if (isSupernova) 6000 else def.baseScore
        val multiplier = 1f + (min(comboCount - 1, 9) * 0.35f)
        val points = (base * multiplier).toInt()
        score += points

        val coinBonus = when {
            isSupernova -> 80
            resultingStage >= 8 -> 20
            resultingStage >= 5 -> 8
            resultingStage >= 3 -> 3
            else -> 1
        } + if (comboCount >= 3) comboCount * 2 else 0

        val xpBonus = (resultingStage + 1) * 4 + if (comboCount >= 2) comboCount * 3 else 0

        coinsEarned += coinBonus
        xpEarned += xpBonus

        return MergeScoreResult(
            points = points,
            comboCount = comboCount,
            coins = coinBonus,
            xp = xpBonus
        )
    }

    fun addFeverBonus(extraPoints: Int, extraCoins: Int) {
        score += extraPoints
        coinsEarned += extraCoins
    }

    fun getComboCallout(combo: Int): String? = when {
        combo >= 7 -> "GODLIKE x$combo!"
        combo >= 5 -> "MEGA CHAIN x$combo!"
        combo >= 4 -> "UNSTOPPABLE x$combo!"
        combo >= 3 -> "SUPER COMBO x$combo!"
        combo == 2 -> "DOUBLE MERGE!"
        else -> null
    }
}
