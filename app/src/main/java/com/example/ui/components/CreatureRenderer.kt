package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.game.manager.CharacterManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun rememberDropCreatureBitmaps(): Map<Int, ImageBitmap> {
    val context = LocalContext.current
    return remember(context) {
        val resIds = mapOf(
            0 to R.drawable.img_drop_spudling,
            1 to R.drawable.img_drop_berrybloop,
            2 to R.drawable.img_drop_nanaboing,
            3 to R.drawable.img_drop_zestzilla,
            4 to R.drawable.img_drop_pinaknight
        )
        resIds.mapNotNull { (stage, resId) ->
            BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()?.let { stage to it }
        }.toMap()
    }
}

/**
 * Composable portrait wrapper to draw any of the 11 stylized 3D cartoon creatures
 * anywhere in menus, collection cards, previews, or banners.
 */
@Composable
fun CreatureAvatar(
    stage: Int,
    modifier: Modifier = Modifier,
    skinId: String = "classic_gloss",
    locked: Boolean = false,
    timeSec: Float = 0f
) {
    val dropBitmaps = rememberDropCreatureBitmaps()
    Canvas(modifier = modifier) {
        val radius = size.minDimension * 0.42f
        val center = Offset(size.width * 0.5f, size.height * 0.53f)
        if (locked) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF473175), Color(0xFF1F113B)),
                    center = center - Offset(radius * 0.25f, radius * 0.25f),
                    radius = radius * 1.4f
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color(0x55FFFFFF),
                radius = radius,
                center = center,
                style = Stroke(width = radius * 0.08f)
            )
            // Cute glowing mystery eyes
            val eyeY = center.y - radius * 0.05f
            drawCircle(Color(0x99E0AAFF), radius * 0.12f, Offset(center.x - radius * 0.26f, eyeY))
            drawCircle(Color(0x99E0AAFF), radius * 0.12f, Offset(center.x + radius * 0.26f, eyeY))
        } else {
            val bob = sin(timeSec * 3f + stage) * 0.03f
            drawCreature(
                stage = stage,
                center = center,
                radius = radius,
                angleRad = sin(timeSec * 1.8f + stage) * 0.06f,
                scaleX = 1f + bob,
                scaleY = 1f - bob,
                skinId = skinId,
                blinkPhase = timeSec + stage * 0.9f,
                excitedGlow = 0f,
                timeSec = timeSec,
                creatureBitmaps = dropBitmaps
            )
        }
    }
}

/**
 * High-craft 3D cartoon renderer for all 11 Mega Fusion evolution stages.
 * Uses generated transparent PNG sprites for drop creatures (stages 0..4)
 * and procedural 3D Canvas art for evolved higher stages (5..10).
 */
fun DrawScope.drawCreature(
    stage: Int,
    center: Offset,
    radius: Float,
    angleRad: Float = 0f,
    scaleX: Float = 1f,
    scaleY: Float = 1f,
    skinId: String = "classic_gloss",
    blinkPhase: Float = 0f,
    excitedGlow: Float = 0f,
    timeSec: Float = 0f,
    creatureBitmaps: Map<Int, ImageBitmap>? = null
) {
    if (radius <= 1f) return
    val def = CharacterManager.get(stage)
    val isCyber = skinId == "neon_cyber"
    val isPastel = skinId == "pastel_plush"

    val primary = when {
        isPastel -> blendColor(def.primaryColor, Color(0xFFFFF0F6), 0.34f)
        isCyber -> blendColor(def.primaryColor, Color(0xFF00E5FF), 0.18f)
        else -> def.primaryColor
    }
    val secondary = when {
        isPastel -> blendColor(def.secondaryColor, Color(0xFFE1BEE7), 0.28f)
        isCyber -> blendColor(def.secondaryColor, Color(0xFF140038), 0.32f)
        else -> def.secondaryColor
    }
    val highlight = when {
        isPastel -> Color(0xFFFFFBF7)
        isCyber -> Color(0xFFB8FFFF)
        else -> def.highlightColor
    }

    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = (angleRad * 180f / PI.toFloat()), pivot = Offset.Zero)
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero)
    }) {
        // 1. Proximity match aura or Legendary/Cosmic aura
        if (excitedGlow > 0.05f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFEA00).copy(alpha = 0.55f * excitedGlow),
                        Color.Transparent
                    ),
                    radius = radius * 1.45f
                ),
                radius = radius * 1.45f,
                center = Offset.Zero
            )
        }
        if (stage >= 8) {
            val auraColor = if (stage == 10) Color(0xFFFFD54F) else if (stage == 9) Color(0xFF00E5FF) else Color(0xFFFF66CC)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(auraColor.copy(alpha = 0.38f), Color.Transparent),
                    radius = radius * 1.38f
                ),
                radius = radius * 1.38f,
                center = Offset.Zero
            )
        }

        // 2. Soft grounding shadow inside container
        drawCircle(
            color = Color(0x360D0421),
            radius = radius * 1.02f,
            center = Offset(radius * 0.06f, radius * 0.1f)
        )

        val pngSprite = creatureBitmaps?.get(stage)
        if (pngSprite != null) {
            val spriteSize = (radius * 2.22f).roundToInt().coerceAtLeast(2)
            val half = spriteSize / 2
            val tintFilter = when {
                isCyber -> ColorFilter.tint(Color(0x3300E5FF), androidx.compose.ui.graphics.BlendMode.SrcAtop)
                isPastel -> ColorFilter.tint(Color(0x28FFF0F6), androidx.compose.ui.graphics.BlendMode.SrcAtop)
                else -> null
            }
            drawImage(
                image = pngSprite,
                dstOffset = IntOffset(-half, -half),
                dstSize = IntSize(spriteSize, spriteSize),
                colorFilter = tintFilter
            )
            if (isCyber) {
                drawCircle(
                    color = Color(0xCC00E5FF),
                    radius = radius * 0.99f,
                    center = Offset.Zero,
                    style = Stroke(width = (radius * 0.075f).coerceAtLeast(1.8f))
                )
            }
            return@withTransform
        }

        // 3. Back accessories (crowns, sprouts, leaves, dragon spikes, halo)
        drawTopBackAccessory(stage, radius, def.accentColor, timeSec)

        // 4. Main 3D spherical cartoon body
        val lightOrigin = Offset(-radius * 0.34f, -radius * 0.38f)
        if (stage == 8) {
            // Rainbow Prismo-Blob body
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFFFF4D94),
                        Color(0xFFFFCA28),
                        Color(0xFF00E676),
                        Color(0xFF00E5FF),
                        Color(0xFF7C4DFF),
                        Color(0xFFFF4D94)
                    )
                ),
                radius = radius,
                center = Offset.Zero
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x88FFFFFF), Color.Transparent, Color(0x661C0640)),
                    center = lightOrigin,
                    radius = radius * 1.45f
                ),
                radius = radius,
                center = Offset.Zero
            )
        } else if (stage == 10) {
            // Legendary Omega Boss celestial gradient
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF9C4), Color(0xFFFFB300), Color(0xFFFF2E93), Color(0xFF4A00B0)),
                    center = lightOrigin,
                    radius = radius * 1.55f
                ),
                radius = radius,
                center = Offset.Zero
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlight, primary, secondary),
                    center = lightOrigin,
                    radius = radius * 1.45f
                ),
                radius = radius,
                center = Offset.Zero
            )
        }

        // 5. Stage-specific surface textures (seeds, stripes, pineapple lattice, belly, lightning)
        drawStageTexture(stage, radius, primary, secondary, def.accentColor)

        // 6. Subsurface bounce glow at bottom edge
        drawArc(
            color = highlight.copy(alpha = 0.28f),
            startAngle = 35f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(-radius * 0.86f, -radius * 0.86f),
            size = Size(radius * 1.72f, radius * 1.72f),
            style = Stroke(width = radius * 0.11f, cap = StrokeCap.Round)
        )

        // 7. Glossy 3D specular jelly bean highlight
        withTransform({
            translate(-radius * 0.35f, -radius * 0.42f)
            rotate(-32f, Offset.Zero)
        }) {
            drawOval(
                color = Color.White.copy(alpha = if (isPastel) 0.42f else 0.58f),
                topLeft = Offset(-radius * 0.25f, -radius * 0.13f),
                size = Size(radius * 0.5f, radius * 0.26f)
            )
        }
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = radius * 0.065f,
            center = Offset(-radius * 0.54f, -radius * 0.18f)
        )

        // 8. Crisp cartoon rim outline (glows cyan in Cyber Jelly skin)
        drawCircle(
            color = if (isCyber) Color(0xDD00E5FF) else Color(0x4D1E0836),
            radius = radius - (radius * 0.03f),
            center = Offset.Zero,
            style = Stroke(width = (radius * if (isCyber) 0.08f else 0.055f).coerceAtLeast(1.8f))
        )

        // 9. Expressive Brainrot cartoon face (blinking, big glossy eyes, blushing cheeks, funny mouths)
        val isBlinking = (blinkPhase % 4.3f) > 4.12f
        drawExpressiveFace(stage, radius, isBlinking, isCyber, timeSec)
    }
}

private fun DrawScope.drawTopBackAccessory(
    stage: Int,
    r: Float,
    accent: Color,
    timeSec: Float
) {
    when (stage) {
        0 -> {
            // Spudling tiny sprout leaves
            val stemTop = Offset(0f, -r * 1.24f)
            drawLine(Color(0xFF43A047), Offset(0f, -r * 0.92f), stemTop, strokeWidth = r * 0.12f, cap = StrokeCap.Round)
            drawOval(Color(0xFF66BB6A), Offset(-r * 0.34f, -r * 1.38f), Size(r * 0.36f, r * 0.22f))
            drawOval(Color(0xFF81C784), Offset(0f, -r * 1.35f), Size(r * 0.34f, r * 0.2f))
        }
        1 -> {
            // Berrybloop 3-petal leafy crown
            val leaf = Path().apply {
                moveTo(0f, -r * 0.78f)
                lineTo(-r * 0.44f, -r * 1.12f)
                lineTo(-r * 0.12f, -r * 0.96f)
                lineTo(0f, -r * 1.25f)
                lineTo(r * 0.12f, -r * 0.96f)
                lineTo(r * 0.44f, -r * 1.12f)
                close()
            }
            drawPath(leaf, Color(0xFF2E7D32))
            drawPath(leaf, Color(0xFF66BB6A), style = Stroke(width = r * 0.05f))
        }
        2 -> {
            // Nana-Boing banana tip cap
            drawRoundRect(
                color = Color(0xFF6D4C41),
                topLeft = Offset(-r * 0.14f, -r * 1.18f),
                size = Size(r * 0.28f, r * 0.28f),
                cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
            )
        }
        3 -> {
            // Zestzilla leafy tuft + fiery spike
            drawOval(Color(0xFF2E7D32), Offset(r * 0.05f, -r * 1.22f), Size(r * 0.36f, r * 0.2f))
            val tuft = Path().apply {
                moveTo(-r * 0.2f, -r * 0.92f)
                lineTo(-r * 0.08f, -r * 1.26f)
                lineTo(r * 0.12f, -r * 0.94f)
                close()
            }
            drawPath(tuft, Color(0xFFFF5722))
        }
        4 -> {
            // Pina-Knight spiky pineapple crown plume
            val crown = Path().apply {
                moveTo(-r * 0.42f, -r * 0.86f)
                lineTo(-r * 0.48f, -r * 1.22f)
                lineTo(-r * 0.18f, -r * 1.02f)
                lineTo(0f, -r * 1.34f)
                lineTo(r * 0.18f, -r * 1.02f)
                lineTo(r * 0.48f, -r * 1.22f)
                lineTo(r * 0.42f, -r * 0.86f)
                close()
            }
            drawPath(crown, Color(0xFF00BFA5))
            drawPath(crown, Color(0xFF00695C), style = Stroke(width = r * 0.045f))
        }
        5 -> {
            // Coco-Rex golden royal mini-crown
            val crown = Path().apply {
                moveTo(-r * 0.34f, -r * 0.88f)
                lineTo(-r * 0.38f, -r * 1.24f)
                lineTo(-r * 0.14f, -r * 1.06f)
                lineTo(0f, -r * 1.32f)
                lineTo(r * 0.14f, -r * 1.06f)
                lineTo(r * 0.38f, -r * 1.24f)
                lineTo(r * 0.34f, -r * 0.88f)
                close()
            }
            drawPath(crown, Color(0xFFFFD54F))
            drawPath(crown, Color(0xFFF57F17), style = Stroke(width = r * 0.045f))
            drawCircle(Color(0xFFFF1744), r * 0.08f, Offset(0f, -r * 1.04f))
        }
        7 -> {
            // Drago-Fury neon lime dragon fins & twin gold horns
            for (dir in listOf(-1f, 1f)) {
                val horn = Path().apply {
                    moveTo(dir * r * 0.34f, -r * 0.82f)
                    lineTo(dir * r * 0.62f, -r * 1.26f)
                    lineTo(dir * r * 0.56f, -r * 0.68f)
                    close()
                }
                drawPath(horn, Color(0xFF76FF03))
                drawPath(horn, Color(0xFF1B5E20), style = Stroke(width = r * 0.04f))
            }
        }
        9 -> {
            // Hyper-Brainz electric floating plasma spikes
            val pulse = 1f + sin(timeSec * 6f) * 0.06f
            for (k in 0..5) {
                val a = (k * 60f + timeSec * 40f) * (PI / 180.0)
                val tip = Offset((cos(a) * r * 1.22f * pulse).toFloat(), (sin(a) * r * 1.22f * pulse).toFloat())
                drawCircle(Color(0xAA00E5FF), r * 0.08f, tip)
            }
        }
        10 -> {
            // OMEGA FUSION BOSS celestial spinning ring + grand diamond crown
            val ringAngle = timeSec * 50f
            rotate(ringAngle, Offset.Zero) {
                drawOval(
                    color = Color(0x9900E5FF),
                    topLeft = Offset(-r * 1.26f, -r * 0.36f),
                    size = Size(r * 2.52f, r * 0.72f),
                    style = Stroke(width = r * 0.06f)
                )
            }
            val grandCrown = Path().apply {
                moveTo(-r * 0.42f, -r * 0.88f)
                lineTo(-r * 0.50f, -r * 1.28f)
                lineTo(-r * 0.20f, -r * 1.06f)
                lineTo(0f, -r * 1.38f)
                lineTo(r * 0.20f, -r * 1.06f)
                lineTo(r * 0.50f, -r * 1.28f)
                lineTo(r * 0.42f, -r * 0.88f)
                close()
            }
            drawPath(grandCrown, Color(0xFFFFD54F))
            drawPath(grandCrown, Color(0xFFFF6F00), style = Stroke(width = r * 0.045f))
            drawCircle(Color(0xFF00E5FF), r * 0.09f, Offset(0f, -r * 1.08f))
            drawCircle(Color(0xFFFF2E93), r * 0.06f, Offset(-r * 0.26f, -r * 1.04f))
            drawCircle(Color(0xFFFF2E93), r * 0.06f, Offset(r * 0.26f, -r * 1.04f))
        }
    }
}

private fun DrawScope.drawStageTexture(
    stage: Int,
    r: Float,
    primary: Color,
    secondary: Color,
    accent: Color
) {
    when (stage) {
        0 -> {
            // Cute potato freckles
            val spots = listOf(Offset(-r * 0.52f, r * 0.28f), Offset(r * 0.55f, -r * 0.22f), Offset(r * 0.42f, r * 0.45f))
            for (s in spots) drawCircle(secondary.copy(alpha = 0.42f), r * 0.075f, s)
        }
        1 -> {
            // Golden strawberry seeds
            val seeds = listOf(
                Offset(-r * 0.56f, -r * 0.14f), Offset(r * 0.56f, -r * 0.14f),
                Offset(-r * 0.48f, r * 0.35f), Offset(r * 0.48f, r * 0.35f),
                Offset(0f, r * 0.62f)
            )
            for (s in seeds) {
                drawOval(Color(0xFFFFE57F), Offset(s.x - r * 0.05f, s.y - r * 0.08f), Size(r * 0.1f, r * 0.16f))
            }
        }
        4 -> {
            // Pineapple warrior criss-cross + hero headband
            val bandY = -r * 0.48f
            drawLine(Color(0xFFFF1744), Offset(-r * 0.82f, bandY), Offset(r * 0.82f, bandY), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFD54F), r * 0.09f, Offset(0f, bandY))
        }
        5 -> {
            // Coconut milk cream belly patch
            drawOval(
                color = Color(0xFFFFF8E1).copy(alpha = 0.82f),
                topLeft = Offset(-r * 0.52f, r * 0.16f),
                size = Size(r * 1.04f, r * 0.68f)
            )
        }
        6 -> {
            // Watermelon emerald dark rind stripes
            for (xOff in listOf(-0.58f, -0.22f, 0.22f, 0.58f)) {
                drawLine(
                    color = Color(0xFF0A4F22).copy(alpha = 0.48f),
                    start = Offset(r * xOff, -r * 0.78f),
                    end = Offset(r * (xOff * 0.82f), r * 0.78f),
                    strokeWidth = r * 0.11f,
                    cap = StrokeCap.Round
                )
            }
        }
        7 -> {
            // Dragon Fruit neon lime scale speckles
            val scales = listOf(
                Offset(-r * 0.62f, r * 0.25f), Offset(r * 0.62f, r * 0.25f),
                Offset(-r * 0.52f, -r * 0.42f), Offset(r * 0.52f, -r * 0.42f)
            )
            for (s in scales) {
                drawCircle(accent.copy(alpha = 0.72f), r * 0.09f, s)
            }
        }
        8 -> {
            // Prismo-Blob sparkles
            val stars = listOf(Offset(-r * 0.56f, -r * 0.42f), Offset(r * 0.58f, r * 0.32f), Offset(-r * 0.44f, r * 0.54f))
            for (st in stars) drawCircle(Color.White.copy(alpha = 0.85f), r * 0.07f, st)
        }
        9 -> {
            // Hyper-Brainz cosmic visor glow band
            drawLine(
                color = Color(0x6600E5FF),
                start = Offset(-r * 0.78f, -r * 0.1f),
                end = Offset(r * 0.78f, -r * 0.1f),
                strokeWidth = r * 0.34f,
                cap = StrokeCap.Round
            )
        }
        10 -> {
            // Omega Boss radiant star emblem on forehead
            drawCircle(Color(0xFFFFFDE7).copy(alpha = 0.7f), r * 0.1f, Offset(0f, -r * 0.54f))
            drawCircle(Color(0xFF00E5FF), r * 0.06f, Offset(0f, -r * 0.54f))
        }
    }
}

private fun DrawScope.drawExpressiveFace(
    stage: Int,
    r: Float,
    isBlinking: Boolean,
    isCyber: Boolean,
    timeSec: Float
) {
    val eyeSpacing = r * 0.31f
    val eyeY = -r * 0.07f
    val eyeR = r * when (stage) {
        0, 1 -> 0.21f
        8, 9, 10 -> 0.22f
        else -> 0.19f
    }

    // Rosy cartoon cheeks
    val cheekColor = if (stage == 1 || stage == 7) Color(0x66FFE082) else Color(0x70FF6B9D)
    drawOval(cheekColor, Offset(-eyeSpacing - eyeR * 1.05f, eyeY + eyeR * 0.7f), Size(r * 0.24f, r * 0.14f))
    drawOval(cheekColor, Offset(eyeSpacing + eyeR * 0.15f, eyeY + eyeR * 0.7f), Size(r * 0.24f, r * 0.14f))

    // Eyes
    val leftEye = Offset(-eyeSpacing, eyeY)
    val rightEye = Offset(eyeSpacing, eyeY)

    if (isBlinking) {
        for (pos in listOf(leftEye, rightEye)) {
            drawArc(
                color = Color(0xFF1F0C38),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(pos.x - eyeR, pos.y - eyeR * 0.4f),
                size = Size(eyeR * 2f, eyeR * 1.1f),
                style = Stroke(width = (r * 0.065f).coerceAtLeast(2f), cap = StrokeCap.Round)
            )
        }
    } else {
        for ((idx, pos) in listOf(leftEye, rightEye).withIndex()) {
            val thisEyeR = if (stage == 0 && idx == 1) eyeR * 0.82f else eyeR // Spudling goofy asymmetric eye!
            // White sclera
            drawCircle(Color.White, thisEyeR, pos)
            drawCircle(Color(0xFF230E3D), thisEyeR, pos, style = Stroke(width = (r * 0.04f).coerceAtLeast(1.4f)))

            // Pupil offset (Spudling is cross-eyed, Melon-Chomp is googly!)
            val pupilShiftX = when {
                stage == 0 -> if (idx == 0) thisEyeR * 0.24f else -thisEyeR * 0.24f
                stage == 6 -> sin(timeSec * 4f + idx * 2f) * thisEyeR * 0.2f
                else -> 0f
            }
            val pupilShiftY = if (stage == 6) cos(timeSec * 3.5f + idx) * thisEyeR * 0.16f else 0f
            val pupilCenter = pos + Offset(pupilShiftX, pupilShiftY)

            val irisColor = when {
                isCyber -> Color(0xFF00E5FF)
                stage == 7 -> Color(0xFFFFAB00)
                stage == 8 -> Color(0xFFE040FB)
                stage == 9 -> Color(0xFF00E5FF)
                stage == 10 -> Color(0xFFFFD54F)
                else -> Color(0xFF1E0D38)
            }

            drawCircle(irisColor, thisEyeR * 0.66f, pupilCenter)
            if (stage >= 7 || isCyber) {
                drawCircle(Color(0xFF140626), thisEyeR * 0.36f, pupilCenter)
            }
            // Big sparkly catchlights
            drawCircle(Color.White, thisEyeR * 0.26f, pupilCenter + Offset(-thisEyeR * 0.22f, -thisEyeR * 0.24f))
            drawCircle(Color.White.copy(alpha = 0.85f), thisEyeR * 0.12f, pupilCenter + Offset(thisEyeR * 0.22f, thisEyeR * 0.2f))
        }

        // Expressive eyebrows for fierce/cool stages
        when (stage) {
            2 -> {
                // Raised cheeky eyebrow on Nana-Boing
                drawLine(Color(0xFF3E2723), leftEye + Offset(-eyeR, -eyeR * 1.2f), leftEye + Offset(eyeR * 0.8f, -eyeR * 1.35f), r * 0.06f, StrokeCap.Round)
                drawLine(Color(0xFF3E2723), rightEye + Offset(-eyeR * 0.8f, -eyeR * 1.55f), rightEye + Offset(eyeR, -eyeR * 1.25f), r * 0.06f, StrokeCap.Round)
            }
            3, 4, 7 -> {
                // Determined/fierce-cute angled brows
                drawLine(Color(0xFF230E3D), leftEye + Offset(-eyeR, -eyeR * 1.25f), leftEye + Offset(eyeR * 0.85f, -eyeR * 0.78f), r * 0.075f, StrokeCap.Round)
                drawLine(Color(0xFF230E3D), rightEye + Offset(-eyeR * 0.85f, -eyeR * 0.78f), rightEye + Offset(eyeR, -eyeR * 1.25f), r * 0.075f, StrokeCap.Round)
            }
            5 -> {
                // Coco-Rex smug royal eyelids
                drawLine(Color(0xFF4E2A0E), leftEye + Offset(-eyeR, -eyeR * 0.45f), leftEye + Offset(eyeR, -eyeR * 0.45f), r * 0.08f, StrokeCap.Round)
                drawLine(Color(0xFF4E2A0E), rightEye + Offset(-eyeR, -eyeR * 0.45f), rightEye + Offset(eyeR, -eyeR * 0.45f), r * 0.08f, StrokeCap.Round)
            }
        }
    }

    // Mouths & funny cartoon expressions
    val mouthY = r * 0.24f
    val strokeW = (r * 0.065f).coerceAtLeast(2f)
    when (stage) {
        0 -> {
            // Cute blep smile with pink tongue
            drawArc(Color(0xFF230E3D), 10f, 160f, false, Offset(-r * 0.18f, mouthY - r * 0.1f), Size(r * 0.36f, r * 0.22f), style = Stroke(strokeW, cap = StrokeCap.Round))
            drawOval(Color(0xFFFF6E9C), Offset(-r * 0.07f, mouthY + r * 0.04f), Size(r * 0.14f, r * 0.14f))
        }
        1, 7 -> {
            // Big mischievous grin with cute white fangs
            drawArc(Color(0xFF3E0A24), 0f, 180f, true, Offset(-r * 0.26f, mouthY - r * 0.08f), Size(r * 0.52f, r * 0.34f))
            drawArc(Color(0xFFFF5277), 15f, 150f, true, Offset(-r * 0.16f, mouthY + r * 0.04f), Size(r * 0.32f, r * 0.18f))
            // Little fang
            val fang = Path().apply {
                moveTo(r * 0.08f, mouthY + r * 0.08f)
                lineTo(r * 0.15f, mouthY + r * 0.2f)
                lineTo(r * 0.21f, mouthY + r * 0.08f)
                close()
            }
            drawPath(fang, Color.White)
        }
        2 -> {
            // Goofy buck-tooth grin
            drawArc(Color(0xFF3E2723), 0f, 180f, true, Offset(-r * 0.24f, mouthY - r * 0.06f), Size(r * 0.48f, r * 0.3f))
            drawRoundRect(Color.White, Offset(-r * 0.07f, mouthY + r * 0.07f), Size(r * 0.14f, r * 0.11f), CornerRadius(r * 0.03f, r * 0.03f))
        }
        3 -> {
            // Fierce roaring "O" mouth
            drawOval(Color(0xFF4A0E0E), Offset(-r * 0.18f, mouthY - r * 0.05f), Size(r * 0.36f, r * 0.32f))
            drawOval(Color(0xFFFF5252), Offset(-r * 0.1f, mouthY + r * 0.08f), Size(r * 0.2f, r * 0.15f))
        }
        5 -> {
            // Coco-Rex royal curled mustache!
            val stache = Path().apply {
                moveTo(0f, mouthY + r * 0.04f)
                cubicTo(-r * 0.15f, mouthY - r * 0.12f, -r * 0.38f, mouthY + r * 0.16f, -r * 0.42f, mouthY - r * 0.02f)
                moveTo(0f, mouthY + r * 0.04f)
                cubicTo(r * 0.15f, mouthY - r * 0.12f, r * 0.38f, mouthY + r * 0.16f, r * 0.42f, mouthY - r * 0.02f)
            }
            drawPath(stache, Color(0xFF3E2723), style = Stroke(width = r * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        6 -> {
            // Melon-Chomp huge pink watermelon grin with seed teeth!
            drawArc(Color(0xFFFF3366), 0f, 180f, true, Offset(-r * 0.38f, mouthY - r * 0.08f), Size(r * 0.76f, r * 0.46f))
            drawArc(Color(0xFF1F0C38), 0f, 180f, false, Offset(-r * 0.38f, mouthY - r * 0.08f), Size(r * 0.76f, r * 0.46f), style = Stroke(strokeW))
            for (xSeed in listOf(-0.18f, 0f, 0.18f)) {
                drawCircle(Color(0xFF1E0D38), r * 0.045f, Offset(r * xSeed, mouthY + r * 0.18f))
            }
        }
        else -> {
            // Huge joyful beaming cartoon grin (Pina-Knight, Prismo-Blob, Hyper-Brainz, Omega Boss)
            drawArc(Color(0xFF230E3D), 0f, 180f, true, Offset(-r * 0.3f, mouthY - r * 0.06f), Size(r * 0.6f, r * 0.36f))
            drawArc(Color(0xFFFF5C8D), 20f, 140f, true, Offset(-r * 0.18f, mouthY + r * 0.08f), Size(r * 0.36f, r * 0.18f))
            drawLine(Color.White, Offset(-r * 0.22f, mouthY + r * 0.12f), Offset(r * 0.22f, mouthY + r * 0.12f), strokeWidth = r * 0.06f, cap = StrokeCap.Round)
        }
    }
}

private fun blendColor(a: Color, b: Color, ratio: Float): Color {
    val inv = 1f - ratio
    return Color(
        red = (a.red * inv + b.red * ratio).coerceIn(0f, 1f),
        green = (a.green * inv + b.green * ratio).coerceIn(0f, 1f),
        blue = (a.blue * inv + b.blue * ratio).coerceIn(0f, 1f),
        alpha = a.alpha
    )
}
