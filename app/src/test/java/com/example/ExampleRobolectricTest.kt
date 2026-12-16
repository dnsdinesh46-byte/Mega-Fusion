package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.manager.ProgressionManager
import com.example.game.manager.SaveManager
import com.example.game.model.GameMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Mega Fusion", appName)
    }

    @Test
    fun `save manager persists scores coins themes and discoveries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val saveManager = SaveManager(context)
        saveManager.clearAll()

        var progress = ProgressionManager.ensureInitialized(saveManager.loadProgress())
        progress = ProgressionManager.recordMergeProgress(
            progress = progress,
            resultingStage = 5,
            comboCount = 3,
            coinsEarned = 250,
            xpEarned = 200
        )
        progress = ProgressionManager.unlockOrSelectTheme(progress, "neon_arcade")
        progress = ProgressionManager.recordGameFinished(
            progress = progress,
            mode = GameMode.CLASSIC,
            score = 4200,
            highestStage = 5,
            bestCombo = 3,
            challengeWonIndex = null
        )

        saveManager.saveProgress(progress)
        val reloaded = saveManager.loadProgress()

        assertEquals(4200, reloaded.bestScoreClassic)
        assertEquals("neon_arcade", reloaded.selectedThemeId)
        assertTrue(reloaded.unlockedThemes.contains("neon_arcade"))
        assertTrue(reloaded.discoveredStages.contains(5))
        assertTrue(reloaded.level >= 2)
        assertEquals(1, reloaded.leaderboard.size)
    }
}
