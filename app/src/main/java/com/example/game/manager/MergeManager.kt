package com.example.game.manager

import com.example.game.model.CreatureBody
import com.example.game.model.MergeEvent
import kotlin.math.hypot

/**
 * MergeManager: Reliable, deduplicated merge queue processor.
 * Guarantees each creature participates in at most one merge per step, preventing duplicate merges,
 * infinite loops, or double scoring. Also powers the Mega Merge power-up!
 */
class MergeManager(
    private val physicsManager: PhysicsManager,
    private val scoreManager: ScoreManager
) {
    /**
     * Atomically processes queued collision pairs from PhysicsManager.
     */
    fun processMergeQueue(
        bodies: MutableList<CreatureBody>,
        candidates: List<PhysicsManager.PendingCollisionPair>,
        discoveredStages: Set<Int>
    ): List<MergeEvent> {
        if (candidates.isEmpty()) return emptyList()

        val consumedIds = HashSet<Long>()
        val events = mutableListOf<MergeEvent>()
        val locallyDiscovered = discoveredStages.toMutableSet()

        for (pair in candidates) {
            if (consumedIds.contains(pair.idA) || consumedIds.contains(pair.idB)) continue

            val idxA = bodies.indexOfFirst { it.id == pair.idA }
            val idxB = bodies.indexOfFirst { it.id == pair.idB }
            if (idxA < 0 || idxB < 0 || idxA == idxB) continue

            val bodyA = bodies[idxA]
            val bodyB = bodies[idxB]
            if (bodyA.stage != bodyB.stage) continue

            consumedIds.add(bodyA.id)
            consumedIds.add(bodyB.id)

            val midX = (bodyA.x + bodyB.x) * 0.5f
            val midY = (bodyA.y + bodyB.y) * 0.5f

            // Remove higher index first to keep indices valid
            if (idxA > idxB) {
                bodies.removeAt(idxA)
                bodies.removeAt(idxB)
            } else {
                bodies.removeAt(idxB)
                bodies.removeAt(idxA)
            }

            if (bodyA.stage >= CharacterManager.MAX_STAGE) {
                // Two Stage 11 Legendary Omega Bosses fuse into a SUPERNOVA CLEAR!
                val scoreResult = scoreManager.registerMerge(
                    resultingStage = CharacterManager.MAX_STAGE,
                    isSupernova = true
                )
                physicsManager.applyMergeShockwave(
                    bodies = bodies,
                    originX = midX,
                    originY = midY,
                    blastRadius = 380f,
                    strength = 520f,
                    excludeId = -1L
                )
                events.add(
                    MergeEvent(
                        idA = bodyA.id,
                        idB = bodyB.id,
                        resultingStage = CharacterManager.MAX_STAGE,
                        isSupernova = true,
                        x = midX,
                        y = midY,
                        pointsAwarded = scoreResult.points,
                        comboCount = scoreResult.comboCount,
                        coinsAwarded = scoreResult.coins,
                        isNewDiscovery = false
                    )
                )
            } else {
                val nextStage = bodyA.stage + 1
                val newBody = physicsManager.createBody(
                    stage = nextStage,
                    x = midX,
                    y = midY,
                    vx = (bodyA.vx + bodyB.vx) * 0.25f,
                    vy = -135f, // Joyful upward pop
                    isFreshMerge = true
                )
                bodies.add(newBody)

                physicsManager.applyMergeShockwave(
                    bodies = bodies,
                    originX = newBody.x,
                    originY = newBody.y,
                    blastRadius = newBody.radius * 2.8f + 50f,
                    strength = 220f + nextStage * 22f,
                    excludeId = newBody.id,
                    mergedStage = nextStage
                )

                val scoreResult = scoreManager.registerMerge(
                    resultingStage = nextStage,
                    isSupernova = false
                )
                val isNew = locallyDiscovered.add(nextStage)

                events.add(
                    MergeEvent(
                        idA = bodyA.id,
                        idB = bodyB.id,
                        resultingStage = nextStage,
                        isSupernova = false,
                        x = newBody.x,
                        y = newBody.y,
                        pointsAwarded = scoreResult.points,
                        comboCount = scoreResult.comboCount,
                        coinsAwarded = scoreResult.coins,
                        isNewDiscovery = isNew
                    )
                )
            }
        }
        return events
    }

    data class MegaMergeResult(
        val event: MergeEvent?,
        val arcStart: Pair<Float, Float>?,
        val arcEnd: Pair<Float, Float>?
    )

    /**
     * Powers the Mega Merge power-up:
     * 1) Finds the highest-tier pair of identical creatures anywhere in the container and fuses them instantly.
     * 2) If every creature in the container is a unique stage, evolves the lowest-stage creature by +1 stage!
     */
    fun triggerMegaMergePowerUp(
        bodies: MutableList<CreatureBody>,
        discoveredStages: Set<Int>
    ): MegaMergeResult {
        if (bodies.isEmpty()) return MegaMergeResult(null, null, null)

        // Find highest-stage matching pair (prefer closest pair at that stage)
        var bestPair: Pair<CreatureBody, CreatureBody>? = null
        var bestStage = -1
        var bestDist = Float.MAX_VALUE

        for (i in 0 until bodies.size) {
            for (j in i + 1 until bodies.size) {
                val a = bodies[i]
                val b = bodies[j]
                if (a.stage == b.stage) {
                    val d = hypot(b.x - a.x, b.y - a.y)
                    if (a.stage > bestStage || (a.stage == bestStage && d < bestDist)) {
                        bestStage = a.stage
                        bestDist = d
                        bestPair = a to b
                    }
                }
            }
        }

        if (bestPair != null) {
            val (a, b) = bestPair
            val arcStart = a.x to a.y
            val arcEnd = b.x to b.y
            val events = processMergeQueue(
                bodies = bodies,
                candidates = listOf(PhysicsManager.PendingCollisionPair(a.id, b.id, a.stage)),
                discoveredStages = discoveredStages
            )
            return MegaMergeResult(events.firstOrNull(), arcStart, arcEnd)
        }

        // Fallback: evolve the lowest non-max creature so Mega Merge always delivers value!
        val candidate = bodies.filter { it.stage < CharacterManager.MAX_STAGE }
            .minByOrNull { it.stage } ?: return MegaMergeResult(null, null, null)

        val idx = bodies.indexOfFirst { it.id == candidate.id }
        if (idx < 0) return MegaMergeResult(null, null, null)

        val x = candidate.x
        val y = candidate.y
        val nextStage = candidate.stage + 1
        bodies.removeAt(idx)
        val evolved = physicsManager.createBody(
            stage = nextStage,
            x = x,
            y = y,
            vy = -140f,
            isFreshMerge = true
        )
        bodies.add(evolved)

        val scoreResult = scoreManager.registerMerge(resultingStage = nextStage, isSupernova = false)
        val event = MergeEvent(
            idA = candidate.id,
            idB = candidate.id,
            resultingStage = nextStage,
            isSupernova = false,
            x = evolved.x,
            y = evolved.y,
            pointsAwarded = scoreResult.points,
            comboCount = scoreResult.comboCount,
            coinsAwarded = scoreResult.coins,
            isNewDiscovery = !discoveredStages.contains(nextStage)
        )
        return MegaMergeResult(event, x to (y - 120f), evolved.x to evolved.y)
    }
}
