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
}
