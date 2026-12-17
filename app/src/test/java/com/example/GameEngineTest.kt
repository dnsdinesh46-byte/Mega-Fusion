package com.example

import com.example.game.manager.CharacterManager
import com.example.game.manager.MergeManager
import com.example.game.manager.PhysicsManager
import com.example.game.manager.ScoreManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun `all 11 evolution stages are defined with strictly increasing radii and scores`() {
        assertEquals(11, CharacterManager.evolutions.size)
        for (i in 1 until CharacterManager.evolutions.size) {
            val prev = CharacterManager.evolutions[i - 1]
            val curr = CharacterManager.evolutions[i]
            assertTrue("Stage $i radius should grow", curr.radius > prev.radius)
            assertTrue("Stage $i baseScore should grow", curr.baseScore > prev.baseScore)
        }
    }

    @Test
    fun `identical colliding creatures merge reliably without duplication`() {
        val physics = PhysicsManager()
        val score = ScoreManager()
        val merge = MergeManager(physics, score)

        val bodies = mutableListOf(
            physics.createBody(stage = 0, x = 290f, y = 700f),
            physics.createBody(stage = 0, x = 310f, y = 700f)
        )

        val step = physics.step(bodies, 1f / 60f, slowMoActive = false, checkOverflow = false)
        assertEquals(1, step.mergeCandidates.size)

        val events = merge.processMergeQueue(bodies, step.mergeCandidates, setOf(0))
        assertEquals(1, events.size)
        assertEquals(1, events[0].resultingStage)
        assertTrue(events[0].isNewDiscovery)
        assertEquals(1, bodies.size)
        assertEquals(1, bodies[0].stage)
        assertEquals(1, score.totalMerges)
        assertTrue(score.score > 0)
    }

    @Test
    fun `chain merges increase combo multiplier and score`() {
        val physics = PhysicsManager()
        val score = ScoreManager()
        val merge = MergeManager(physics, score)

        // First merge: stage 0 (r=31) + stage 0 (r=31) touching near x=300 -> stage 1 (r=38)
        val b1 = physics.createBody(stage = 0, x = 278f, y = 649f)
        val b2 = physics.createBody(stage = 0, x = 322f, y = 649f)
        // Third body (stage 1, r=38) falling from directly above (x=300, y=540) with zero initial overlap
        val b3 = physics.createBody(stage = 1, x = 300f, y = 540f)
        val bodies = mutableListOf(b1, b2, b3)

        val step1 = physics.step(bodies, 1f / 60f, slowMoActive = false, checkOverflow = false)
        val ev1 = merge.processMergeQueue(bodies, step1.mergeCandidates, setOf(0, 1))
        assertEquals(1, ev1.size)
        assertEquals(1, ev1[0].comboCount)

        // Step physics: b3 falls onto the newly evolved stage 1 -> stage 2 chain merge!
        var chained = false
        repeat(60) {
            val s = physics.step(bodies, 1f / 60f, slowMoActive = false, checkOverflow = false)
            if (s.mergeCandidates.isNotEmpty()) {
                val ev2 = merge.processMergeQueue(bodies, s.mergeCandidates, setOf(0, 1))
                if (ev2.isNotEmpty()) {
                    assertEquals(2, ev2[0].resultingStage)
                    assertEquals(2, ev2[0].comboCount)
                    chained = true
                }
            }
        }
        assertTrue("Chain merge should trigger combo x2", chained)
        assertEquals(2, score.bestCombo)
        assertEquals(1, bodies.size)
        assertEquals(2, bodies[0].stage)
    }

    @Test
    fun `progression manager handles leveling daily rewards missions and theme unlocks`() {
        var p = com.example.game.manager.ProgressionManager.ensureInitialized(com.example.game.model.PlayerProgress())
        assertTrue(com.example.game.manager.ProgressionManager.canClaimDailyReward(p))
        val beforeCoins = p.coins
        p = com.example.game.manager.ProgressionManager.claimDailyReward(p)
        assertFalse(com.example.game.manager.ProgressionManager.canClaimDailyReward(p))
        assertTrue(p.coins > beforeCoins)

        // Earn coins & unlock Cosmic Aurora theme (cost 200)
        p = com.example.game.manager.ProgressionManager.addXpAndCoins(p, xpGain = 300, coinGain = 250)
        assertTrue(p.level >= 2)
        p = com.example.game.manager.ProgressionManager.unlockOrSelectTheme(p, "neon_arcade")
        assertEquals("neon_arcade", p.selectedThemeId)
        assertTrue(p.unlockedThemes.contains("neon_arcade"))
    }

    @Test
    fun `stage 11 omega bosses trigger supernova clear`() {
        val physics = PhysicsManager()
        val score = ScoreManager()
        val merge = MergeManager(physics, score)

        val bodies = mutableListOf(
            physics.createBody(stage = CharacterManager.MAX_STAGE, x = 220f, y = 600f),
            physics.createBody(stage = CharacterManager.MAX_STAGE, x = 360f, y = 600f)
        )
        val step = physics.step(bodies, 1f / 60f, slowMoActive = false, checkOverflow = false)
        val events = merge.processMergeQueue(bodies, step.mergeCandidates, (0..10).toSet())
        assertEquals(1, events.size)
        assertTrue(events[0].isSupernova)
        assertTrue(bodies.isEmpty())
        assertTrue(score.score >= 6000)
    }

    @Test
    fun `creatures never escape container walls or floor during heavy stacking`() {
        val physics = PhysicsManager()
        val bodies = mutableListOf(
            physics.createBody(stage = 0, x = 20f, y = 200f, vx = -500f),
            physics.createBody(stage = 1, x = 580f, y = 220f, vx = 500f),
            physics.createBody(stage = 2, x = 300f, y = 300f, vy = 800f),
            physics.createBody(stage = 3, x = 310f, y = 500f),
            physics.createBody(stage = 4, x = 280f, y = 650f)
        )

        repeat(180) {
            physics.step(bodies, 1f / 60f, slowMoActive = false, checkOverflow = false)
            for (b in bodies) {
                assertTrue("Left wall breach: ${b.x - b.radius}", b.x - b.radius >= -0.5f)
                assertTrue("Right wall breach: ${b.x + b.radius}", b.x + b.radius <= PhysicsManager.WORLD_WIDTH + 0.5f)
                assertTrue("Floor breach: ${b.y + b.radius}", b.y + b.radius <= PhysicsManager.WORLD_HEIGHT + 0.5f)
            }
        }
    }

    @Test
    fun `container overflow triggers after sustained danger line breach`() {
        val physics = PhysicsManager()
        // Stack large bodies so the top one rests above DANGER_LINE_Y (128f)
        val bodies = mutableListOf(
            physics.createBody(stage = 10, x = 300f, y = 645f), // r=135 -> top 510
            physics.createBody(stage = 9, x = 300f, y = 390f),  // r=118 -> top 272
            physics.createBody(stage = 8, x = 300f, y = 160f)   // r=103 -> top 57 < 128!
        )
        bodies.forEach { it.age = 2.0f }

        var triggered = false
        repeat(200) {
            val res = physics.step(bodies, 1f / 60f, slowMoActive = false, checkOverflow = true)
            if (res.overflowTriggered) {
                triggered = true
                return@repeat
            }
        }
        assertTrue("Overflow must trigger when settled creature stays above danger line", triggered)
    }

    @Test
    fun `mega merge power up fuses identical pair or evolves unique creature`() {
        val physics = PhysicsManager()
        val score = ScoreManager()
        val merge = MergeManager(physics, score)

        val bodies = mutableListOf(
            physics.createBody(stage = 2, x = 100f, y = 700f),
            physics.createBody(stage = 2, x = 500f, y = 700f),
            physics.createBody(stage = 0, x = 300f, y = 720f)
        )

        val res1 = merge.triggerMegaMergePowerUp(bodies, setOf(0, 1, 2))
        assertNotNull(res1.event)
        assertEquals(3, res1.event!!.resultingStage)
        assertEquals(2, bodies.size)

        // Now all remaining creatures are unique (stage 3 and stage 0) -> fallback evolves lowest (stage 0 -> 1)
        val res2 = merge.triggerMegaMergePowerUp(bodies, setOf(0, 1, 2, 3))
        assertNotNull(res2.event)
        assertEquals(1, res2.event!!.resultingStage)
        assertFalse(bodies.any { it.stage == 0 })
    }

    @Test
    fun `daily missions rotate deterministically and reset chests on new day`() {
        val day1 = "2026-12-15"
        val day2 = "2026-12-16"

        val m1a = com.example.game.manager.ProgressionManager.dailyMissionsForDay(day1)
        val m1b = com.example.game.manager.ProgressionManager.dailyMissionsForDay(day1)
        assertEquals(5, m1a.size)
        assertEquals(m1a, m1b)

        val p1 = com.example.game.manager.ProgressionManager.ensureInitialized(
            com.example.game.model.PlayerProgress(
                missionDayKey = day1,
                dailyChest3Claimed = true,
                dailyChest5Claimed = true
            ),
            today = day2
        )
        assertEquals(day2, p1.missionDayKey)
        assertFalse(p1.dailyChest3Claimed)
        assertFalse(p1.dailyChest5Claimed)
        assertEquals(5, p1.missions.size)
    }

    @Test
    fun `daily login streak increments on consecutive days and resets after missed day`() {
        var p = com.example.game.model.PlayerProgress()
        val c1 = com.example.game.manager.ProgressionManager.claimDailyRewardWithSummary(p, today = "2026-12-14")
        assertNotNull(c1.summary)
        p = c1.progress
        assertEquals(1, p.dailyLoginStreak)

        // Consecutive day -> streak 2
        val c2 = com.example.game.manager.ProgressionManager.claimDailyRewardWithSummary(p, today = "2026-12-15")
        assertNotNull(c2.summary)
        p = c2.progress
        assertEquals(2, p.dailyLoginStreak)

        // Same day -> cannot claim twice
        val cSame = com.example.game.manager.ProgressionManager.claimDailyRewardWithSummary(p, today = "2026-12-15")
        assertEquals(null, cSame.summary)

        // Missed 2026-12-16, login on 2026-12-17 -> resets to 1
        val cGap = com.example.game.manager.ProgressionManager.claimDailyRewardWithSummary(p, today = "2026-12-17")
        assertNotNull(cGap.summary)
        assertEquals(1, cGap.progress.dailyLoginStreak)
    }

    @Test
    fun `milestone chests and claim all grant coins xp and prevent double claim`() {
        val missions = listOf(
            com.example.game.model.DailyMission("m1", "Q1", 10, 10, 50, 50, false),
            com.example.game.model.DailyMission("m2", "Q2", 10, 10, 50, 50, false),
            com.example.game.model.DailyMission("m3", "Q3", 10, 10, 50, 50, false),
            com.example.game.model.DailyMission("m4", "Q4", 10, 10, 50, 50, false),
            com.example.game.model.DailyMission("m5", "Q5", 10, 10, 50, 50, false)
        )
        val initial = com.example.game.model.PlayerProgress(
            coins = 100,
            xp = 0,
            level = 1,
            missionDayKey = "2026-12-16",
            missions = missions
        )

        val outcome = com.example.game.manager.ProgressionManager.claimAllDailyRewardsWithSummary(initial)
        assertNotNull(outcome.summary)
        val after = outcome.progress
        assertTrue(after.missions.all { it.claimed })
        assertTrue(after.dailyChest3Claimed)
        assertTrue(after.dailyChest5Claimed)
        assertTrue(after.level >= 2)
        // 5*50 (250) + chest3 (100) + chest5 (250) + level-up bonuses (>=40)
        assertTrue(after.coins >= 100 + 250 + 100 + 250 + 40)

        // Second claimAll should do nothing
        val second = com.example.game.manager.ProgressionManager.claimAllDailyRewardsWithSummary(after)
        assertEquals(null, second.summary)
    }

    @Test
    fun `zero g mood uses lower gravity and new mood themes are available`() {
        val physics = PhysicsManager()
        val normalBody = physics.createBody(stage = 0, x = 300f, y = 200f)
        val zeroGBody = physics.createBody(stage = 0, x = 300f, y = 200f)

        val normalList = mutableListOf(normalBody)
        val zeroGList = mutableListOf(zeroGBody)

        repeat(15) {
            physics.step(normalList, 1f / 60f, slowMoActive = false, checkOverflow = false, gravityScale = 1f)
            physics.step(zeroGList, 1f / 60f, slowMoActive = false, checkOverflow = false, gravityScale = 0.52f, bounceRestitution = 0.44f)
        }
        assertTrue("Zero-G creature should fall slower than normal gravity", zeroGBody.y < normalBody.y)

        assertTrue(CharacterManager.themes.any { it.id == "sunset_galaxy" })
        assertTrue(CharacterManager.themes.any { it.id == "sakura_dream" })
        assertEquals(6, com.example.game.model.GameMode.entries.size)
    }

    @Test
    fun `synthetic audio bank generates valid WAV files for all SFX and looping BGM`() {
        val tempDir = kotlin.io.path.createTempDirectory("mega_fusion_audio_test").toFile()
        try {
            val bank = com.example.game.manager.SyntheticAudioBank.ensureAudioFiles(tempDir)
            assertEquals(com.example.game.manager.SoundEffect.entries.size, bank.sfxFiles.size)

            for ((effect, file) in bank.sfxFiles) {
                assertTrue("$effect WAV file should exist", file.exists())
                val bytes = file.readBytes()
                assertTrue("$effect WAV must exceed 44-byte header", bytes.size > 44)
                assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
                assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
                val samples = com.example.game.manager.SyntheticAudioBank.synthesizeSfx(effect)
                assertTrue("$effect should have non-zero waveform", samples.any { it != 0.toShort() })
            }

            assertTrue("BGM WAV file should exist", bank.bgmFile.exists())
            val bgmBytes = bank.bgmFile.readBytes()
            val expectedBgmSamples = (com.example.game.manager.SyntheticAudioBank.SAMPLE_RATE * 12.8).toInt()
            assertEquals(44 + expectedBgmSamples * 2, bgmBytes.size)
            assertEquals("RIFF", String(bgmBytes, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(bgmBytes, 8, 4, Charsets.US_ASCII))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `in-app purchase catalog defines remove ads and coin packs with unique IDs`() {
        val products = com.example.game.manager.InAppProduct.entries
        assertEquals(4, products.size)
        assertEquals(4, products.map { it.productId }.toSet().size)

        val removeAds = com.example.game.manager.InAppProduct.byId("remove_ads_forever")
        assertNotNull(removeAds)
        assertFalse(removeAds!!.isConsumable)
        assertTrue(removeAds.removesAds)

        val small = requireNotNull(com.example.game.manager.InAppProduct.byId("coins_pack_small"))
        val medium = requireNotNull(com.example.game.manager.InAppProduct.byId("coins_pack_medium"))
        val mega = requireNotNull(com.example.game.manager.InAppProduct.byId("coins_pack_mega"))
        assertTrue(small.isConsumable && medium.isConsumable && mega.isConsumable)
        assertTrue(mega.coinAmount > medium.coinAmount && medium.coinAmount > small.coinAmount)
    }
}
