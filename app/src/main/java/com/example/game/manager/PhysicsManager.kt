package com.example.game.manager

import com.example.game.model.CreatureBody
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * PhysicsManager: Stable, 60fps mobile-optimized 2D circle rigid-body physics engine.
 * Features sub-stepped impulse + position solving, mass-weighted inertia, angular rolling,
 * zero wall tunneling, sleep damping to eliminate stack jitter, and safe overflow detection.
 */
class PhysicsManager {

    companion object {
        const val WORLD_WIDTH = 600f
        const val WORLD_HEIGHT = 680f
        const val DANGER_LINE_Y = 120f
        const val SPAWN_Y = 48f
        const val OVERFLOW_DURATION_SECONDS = 2.4f

        private const val GRAVITY = 1520f
        private const val SUB_STEPS = 8
        private const val RESTITUTION = 0.16f
        private const val RESTITUTION_VELOCITY_THRESHOLD = 95f
        private const val WALL_FRICTION = 0.94f
        private const val BODY_FRICTION = 0.18f
        private const val LINEAR_DAMPING = 0.996f
        private const val ANGULAR_DAMPING = 0.96f
        private const val SLEEP_SPEED_THRESHOLD = 7.5f
    }

    data class PendingCollisionPair(
        val idA: Long,
        val idB: Long,
        val stage: Int
    )

    data class StepResult(
        val mergeCandidates: List<PendingCollisionPair>,
        val maxBounceIntensity: Float,
        val maxDangerFraction: Float,
        val overflowTriggered: Boolean
    )

    private var nextBodyId = 1L
    private var gracePeriodSeconds = 0f

    fun reset() {
        nextBodyId = 1L
        gracePeriodSeconds = 0f
    }

    fun grantOverflowGrace(seconds: Float) {
        gracePeriodSeconds = max(gracePeriodSeconds, seconds)
    }

    fun createBody(
        stage: Int,
        x: Float,
        y: Float,
        vx: Float = 0f,
        vy: Float = 0f,
        isFreshMerge: Boolean = false
    ): CreatureBody {
        val def = CharacterManager.get(stage)
        val clampedX = x.coerceIn(def.radius + 2f, WORLD_WIDTH - def.radius - 2f)
        val clampedY = y.coerceIn(def.radius, WORLD_HEIGHT - def.radius)
        val mass = (def.radius * def.radius) * 0.01f
        return CreatureBody(
            id = nextBodyId++,
            stage = stage,
            x = clampedX,
            y = clampedY,
            vx = vx,
            vy = vy,
            radius = def.radius,
            mass = mass,
            scalePop = if (isFreshMerge) 0.45f else 0.82f,
            squashX = if (isFreshMerge) 1.24f else 1f,
            squashY = if (isFreshMerge) 0.78f else 1f,
            blinkPhase = (nextBodyId * 1.37f) % 6.28f,
            isFreshMerge = isFreshMerge
        )
    }

    fun step(
        bodies: MutableList<CreatureBody>,
        rawDt: Float,
        slowMoActive: Boolean,
        checkOverflow: Boolean,
        gravityScale: Float = 1f,
        bounceRestitution: Float = RESTITUTION
    ): StepResult {
        val clampedDt = rawDt.coerceIn(0.001f, 1f / 30f)
        val timeScale = if (slowMoActive) 0.38f else 1.0f
        val dt = clampedDt * timeScale
        val subDt = dt / SUB_STEPS

        if (gracePeriodSeconds > 0f) {
            gracePeriodSeconds = max(0f, gracePeriodSeconds - clampedDt)
        }

        val mergeCandidates = mutableListOf<PendingCollisionPair>()
        val queuedIds = HashSet<Long>()
        var maxBounce = 0f

        // Animate visual springs once per frame
        for (b in bodies) {
            b.age += clampedDt
            b.blinkPhase += clampedDt
            // Spring scalePop back to 1.0f
            b.scalePop += (1f - b.scalePop) * min(1f, clampedDt * 14f)
            b.squashX += (1f - b.squashX) * min(1f, clampedDt * 13f)
            b.squashY += (1f - b.squashY) * min(1f, clampedDt * 13f)
            b.excitedGlow = max(0f, b.excitedGlow - clampedDt * 2.5f)
        }

        // Physics sub-steps
        repeat(SUB_STEPS) {
            // 1. Integrate forces & positions
            for (b in bodies) {
                b.vy += (GRAVITY * gravityScale) * subDt
                b.vx *= LINEAR_DAMPING
                b.vy *= LINEAR_DAMPING
                b.angularVelocity *= ANGULAR_DAMPING

                b.x += b.vx * subDt
                b.y += b.vy * subDt
                b.angle += b.angularVelocity * subDt
            }

            // 2. Pairwise circle collisions & merge detection
            val count = bodies.size
            for (i in 0 until count) {
                val a = bodies[i]
                for (j in i + 1 until count) {
                    val b = bodies[j]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val minDist = a.radius + b.radius

                    // Fast AABB rejection before sqrt
                    if (abs(dx) > minDist * 1.15f || abs(dy) > minDist * 1.15f) continue

                    val distSq = dx * dx + dy * dy

                    // Proximity glow & subtle magnetic assist when two matching creatures are nearly touching
                    if (a.stage == b.stage && distSq < (minDist * 1.38f) * (minDist * 1.38f)) {
                        a.excitedGlow = 1f
                        b.excitedGlow = 1f
                        if (distSq > (minDist * 1.03f) * (minDist * 1.03f) && distSq < (minDist * 1.13f) * (minDist * 1.13f)) {
                            val d = sqrt(distSq)
                            val pull = 120f * subDt
                            val ux = dx / d
                            val uy = dy / d
                            a.vx += ux * pull
                            a.vy += uy * pull
                            b.vx -= ux * pull
                            b.vy -= uy * pull
                        }
                    }

                    // Merge check: slightly generous 1.03f contact radius so touching matches reliably fuse
                    val mergeDist = minDist * 1.03f
                    if (a.stage == b.stage && distSq <= mergeDist * mergeDist) {
                        if (!queuedIds.contains(a.id) && !queuedIds.contains(b.id)) {
                            queuedIds.add(a.id)
                            queuedIds.add(b.id)
                            mergeCandidates.add(PendingCollisionPair(a.id, b.id, a.stage))
                            continue
                        }
                    }

                    if (distSq < minDist * minDist) {
                        val dist = if (distSq > 0.0001f) sqrt(distSq) else 0.01f
                        val nx = if (distSq > 0.0001f) dx / dist else 1f
                        val ny = if (distSq > 0.0001f) dy / dist else 0f
                        val overlap = minDist - dist

                        val invMassA = 1f / a.mass
                        val invMassB = 1f / b.mass
                        val totalInvMass = invMassA + invMassB

                        // Positional correction (slop prevents micro-jitter)
                        val correction = max(overlap - 0.12f, 0f) * 0.85f / totalInvMass
                        a.x -= nx * correction * invMassA
                        a.y -= ny * correction * invMassA
                        b.x += nx * correction * invMassB
                        b.y += ny * correction * invMassB

                        // Relative velocity along normal
                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny

                        if (velAlongNormal < 0f) {
                            val impactSpeed = -velAlongNormal
                            val e = if (impactSpeed > RESTITUTION_VELOCITY_THRESHOLD) bounceRestitution else 0f
                            val jImpulse = -(1f + e) * velAlongNormal / totalInvMass

                            val impulseX = jImpulse * nx
                            val impulseY = jImpulse * ny
                            a.vx -= impulseX * invMassA
                            a.vy -= impulseY * invMassA
                            b.vx += impulseX * invMassB
                            b.vy += impulseY * invMassB

                            // Tangential friction & natural rolling spin
                            val tx = -ny
                            val ty = nx
                            val velAlongTangent = rvx * tx + rvy * ty
                            val jt = (-velAlongTangent / totalInvMass) * BODY_FRICTION
                            a.vx -= jt * tx * invMassA
                            a.vy -= jt * ty * invMassA
                            b.vx += jt * tx * invMassB
                            b.vy += jt * ty * invMassB

                            a.angularVelocity += (velAlongTangent / max(a.radius, 18f)) * 0.12f
                            b.angularVelocity -= (velAlongTangent / max(b.radius, 18f)) * 0.12f

                            if (impactSpeed > 150f) {
                                val normalized = ((impactSpeed - 150f) / 600f).coerceIn(0.05f, 1f)
                                if (normalized > maxBounce) maxBounce = normalized
                                val squashAmt = normalized * 0.14f
                                a.squashX = (1f + squashAmt * abs(ny)).coerceAtMost(1.18f)
                                a.squashY = (1f - squashAmt * abs(ny)).coerceAtLeast(0.84f)
                                b.squashX = (1f + squashAmt * abs(ny)).coerceAtMost(1.18f)
                                b.squashY = (1f - squashAmt * abs(ny)).coerceAtLeast(0.84f)
                            }
                        }
                    }
                }
            }

            // 3. Hard container wall & floor constraints (zero escaping/tunneling)
            for (b in bodies) {
                if (b.x - b.radius < 0f) {
                    b.x = b.radius
                    if (b.vx < 0f) {
                        val impact = -b.vx
                        b.vx = if (impact > RESTITUTION_VELOCITY_THRESHOLD) impact * bounceRestitution else 0f
                        b.vy *= WALL_FRICTION
                        b.angularVelocity -= b.vy / max(b.radius, 20f) * 0.08f
                    }
                } else if (b.x + b.radius > WORLD_WIDTH) {
                    b.x = WORLD_WIDTH - b.radius
                    if (b.vx > 0f) {
                        val impact = b.vx
                        b.vx = if (impact > RESTITUTION_VELOCITY_THRESHOLD) -impact * bounceRestitution else 0f
                        b.vy *= WALL_FRICTION
                        b.angularVelocity += b.vy / max(b.radius, 20f) * 0.08f
                    }
                }

                if (b.y + b.radius > WORLD_HEIGHT) {
                    b.y = WORLD_HEIGHT - b.radius
                    if (b.vy > 0f) {
                        val impact = b.vy
                        if (impact > 180f) {
                            val normalized = ((impact - 180f) / 650f).coerceIn(0.08f, 1f)
                            if (normalized > maxBounce) maxBounce = normalized
                            b.squashX = (1f + normalized * 0.18f).coerceAtMost(1.22f)
                            b.squashY = (1f - normalized * 0.16f).coerceAtLeast(0.82f)
                        }
                        b.vy = if (impact > RESTITUTION_VELOCITY_THRESHOLD) -impact * bounceRestitution else 0f
                        b.vx *= WALL_FRICTION
                        b.angularVelocity = b.vx / max(b.radius, 20f)
                    }
                }
            }
        }

        // 4. Micro-velocity sleep damping & overflow detection
        var maxDanger = 0f
        var overflow = false

        for (b in bodies) {
            val speed = hypot(b.vx, b.vy)
            val nearFloor = (b.y + b.radius) >= WORLD_HEIGHT - 2f
            if (speed < SLEEP_SPEED_THRESHOLD && (nearFloor || b.age > 0.6f)) {
                b.vx *= 0.72f
                b.vy *= 0.72f
                b.angularVelocity *= 0.75f
            }

            if (checkOverflow && gracePeriodSeconds <= 0f && b.age > 1.25f) {
                val topEdge = b.y - b.radius
                if (topEdge < DANGER_LINE_Y && abs(b.vy) < 120f) {
                    b.dangerSeconds += clampedDt
                    val frac = (b.dangerSeconds / OVERFLOW_DURATION_SECONDS).coerceIn(0f, 1f)
                    if (frac > maxDanger) maxDanger = frac
                    if (b.dangerSeconds >= OVERFLOW_DURATION_SECONDS) {
                        overflow = true
                    }
                } else {
                    b.dangerSeconds = max(0f, b.dangerSeconds - clampedDt * 2.2f)
                    val frac = (b.dangerSeconds / OVERFLOW_DURATION_SECONDS).coerceIn(0f, 1f)
                    if (frac > maxDanger) maxDanger = frac
                }
            } else {
                b.dangerSeconds = max(0f, b.dangerSeconds - clampedDt * 3f)
            }
        }

        return StepResult(
            mergeCandidates = mergeCandidates,
            maxBounceIntensity = maxBounce,
            maxDangerFraction = maxDanger,
            overflowTriggered = overflow
        )
    }

    /**
     * Applies a radial shockwave push to neighboring creatures when a merge occurs.
     */
    fun applyMergeShockwave(
        bodies: MutableList<CreatureBody>,
        originX: Float,
        originY: Float,
        blastRadius: Float,
        strength: Float,
        excludeId: Long,
        mergedStage: Int = -1
    ) {
        for (b in bodies) {
            if (b.id == excludeId) continue
            // Never push away a same-stage neighbor that is ready to chain-merge!
            if (mergedStage >= 0 && b.stage == mergedStage) continue
            val dx = b.x - originX
            val dy = b.y - originY
            val dist = hypot(dx, dy)
            if (dist > 0.01f && dist < blastRadius) {
                val falloff = 1f - (dist / blastRadius)
                val impulse = strength * falloff / max(1f, sqrt(b.mass))
                b.vx += (dx / dist) * impulse
                b.vy += ((dy / dist) * impulse - 65f * falloff)
            }
        }
    }

    /**
     * Fair, energetic Shuffle power-up swirl that reorganizes stuck creatures without ejecting them.
     */
    fun applyShuffleSwirl(bodies: MutableList<CreatureBody>) {
        grantOverflowGrace(2.0f)
        val centerX = WORLD_WIDTH * 0.5f
        for ((index, b) in bodies.withIndex()) {
            val dir = if (b.x < centerX) 1f else -1f
            val jitter = ((index % 3) - 1) * 85f
            b.vx = dir * (220f + (index % 4) * 55f) + jitter
            b.vy = -(360f + (index % 3) * 90f)
            b.angularVelocity = dir * 5.5f
            b.dangerSeconds = 0f
            b.squashX = 1.15f
            b.squashY = 0.86f
        }
    }

    /**
     * Computes the exact vertical world Y where a dropped creature of [radius] at [aimX]
     * will first touch either the floor or an existing creature in the stack.
     */
    fun predictLandingY(bodies: List<CreatureBody>, aimX: Float, radius: Float): Float {
        var bestY = WORLD_HEIGHT - radius
        for (b in bodies) {
            val dx = abs(aimX - b.x)
            val sumR = radius + b.radius
            if (dx < sumR) {
                val dy = sqrt((sumR * sumR - dx * dx).coerceAtLeast(0f))
                val hitY = b.y - dy
                if (hitY < bestY && hitY > SPAWN_Y) {
                    bestY = hitY
                }
            }
        }
        return bestY.coerceIn(SPAWN_Y + radius, WORLD_HEIGHT - radius)
    }
}
