package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.example.domain.Gender

/**
 * High-craft front anatomical human figure with multi-source photographic studio lighting,
 * subcutaneous warmth, sculpted muscles & bony landmarks (clavicles, SCM, deltoids, quads,
 * knees, ankle malleoli), realistic hands with thumbs/fingers, natural feet & toes,
 * detailed editorial hair & facial plane lighting, and tailored stitched athletic wear.
 */
internal fun DrawScope.drawRealisticFrontFigure(
    cx: Float, w: Float, h: Float, floorY: Float,
    chestCm: Float, waistCm: Float, hipCm: Float,
    thighCm: Float, armCm: Float, inseamCm: Float,
    heightCm: Float, gender: Gender,
    tone: BodyTonePalette, showSuit: Boolean, showTapeGuides: Boolean
) {
    val c = computeBodyMetrics(w, h, floorY, chestCm, waistCm, hipCm, thighCm, armCm, inseamCm, heightCm, gender)
    val s = c.scale
    val isMale = gender == Gender.MALE

    // 3D cylindrical studio lighting (warm key left, crisp core light, cool bounce right)
    val skinBrush = Brush.horizontalGradient(
        0.0f to tone.skinShadow,
        0.16f to tone.skinLight,
        0.38f to tone.rimLight.copy(alpha = 0.96f),
        0.64f to tone.skinMid,
        0.87f to tone.skinShadow,
        1.0f to tone.skinDeep,
        startX = cx - c.hipHw * 1.25f,
        endX = cx + c.hipHw * 1.25f
    )
    val suitBrush = Brush.horizontalGradient(
        0.0f to tone.garmentDark,
        0.24f to tone.garmentLight,
        0.50f to tone.garmentMid,
        0.82f to tone.garmentDark,
        1.0f to tone.garmentDark,
        startX = cx - c.hipHw * 1.1f,
        endX = cx + c.hipHw * 1.1f
    )

    // 1. Back hair mass behind neck & ears for realistic depth
    if (!isMale) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(tone.hairColor.copy(alpha = 0.95f), Color(0xFF1A120E).copy(alpha = 0.85f)),
                center = Offset(cx, c.headTopY + c.headH * 0.25f),
                radius = c.headW * 0.68f
            ),
            topLeft = Offset(cx - c.headW * 0.56f, c.headTopY - 12f * s),
            size = Size(c.headW * 1.12f, c.headH * 0.72f)
        )
    }

    // 2. Sculpted Arms with deltoid cap, biceps, elbow dimple, tapered forearm & hand w/ thumb!
    for (dir in listOf(-1f, 1f)) {
        val shX = cx + dir * (c.shoulderHw - c.armW * 0.24f)
        val shY = c.shoulderY + 5f * s
        val elX = cx + dir * (c.shoulderHw + c.armW * 0.86f + (c.hipHw - c.waistHw) * 0.14f)
        val elY = c.waistY - 6f * s
        val wrX = cx + dir * (c.hipHw + c.armW * 1.10f + 5f * s)
        val wrY = c.crotchY + 4f * s
        val handLen = 28f * s

        val armBrush = Brush.linearGradient(
            colors = if (dir < 0) listOf(tone.rimLight.copy(alpha = 0.92f), tone.skinLight, tone.skinMid, tone.skinShadow)
            else listOf(tone.skinShadow, tone.skinMid, tone.skinLight, tone.rimLight.copy(alpha = 0.62f)),
            start = Offset(shX - c.armW * 1.1f, shY),
            end = Offset(shX + c.armW * 1.1f, shY)
        )
        val armPath = Path().apply {
            // Outer rounded deltoid -> biceps -> forearm -> wrist
            moveTo(shX - dir * c.armW * 0.50f, shY + 6f * s)
            cubicTo(shX + dir * c.armW * 0.78f, shY - 8f * s, shX + dir * c.armW * 1.24f, shY + 26f * s, elX + dir * c.armW * 0.56f, elY)
            cubicTo(elX + dir * c.armW * 0.54f, elY + 22f * s, wrX + dir * c.armW * 0.36f, wrY - 14f * s, wrX + dir * c.armW * 0.32f, wrY)
            // Outer palm -> tapered natural fingers
            cubicTo(wrX + dir * c.armW * 0.52f, wrY + handLen * 0.38f, wrX + dir * c.armW * 0.42f, wrY + handLen * 0.88f, wrX + dir * c.armW * 0.14f, wrY + handLen)
            cubicTo(wrX - dir * c.armW * 0.08f, wrY + handLen * 1.02f, wrX - dir * c.armW * 0.24f, wrY + handLen * 0.80f, wrX - dir * c.armW * 0.22f, wrY + handLen * 0.52f)
            // Articulated inner thumb silhouette
            cubicTo(wrX - dir * c.armW * 0.58f, wrY + handLen * 0.46f, wrX - dir * c.armW * 0.66f, wrY + handLen * 0.26f, wrX - dir * c.armW * 0.30f, wrY + 4f * s)
            // Inner wrist -> brachioradialis -> antecubital crease -> inner bicep -> axilla
            cubicTo(elX - dir * c.armW * 0.46f, elY + 22f * s, elX - dir * c.armW * 0.48f, elY + 2f * s, elX - dir * c.armW * 0.46f, elY - 2f * s)
            cubicTo(shX - dir * c.armW * 0.58f, elY - 24f * s, shX - dir * c.armW * 0.52f, shY + 18f * s, shX - dir * c.armW * 0.50f, shY + 6f * s)
            close()
        }
        drawPath(armPath, brush = armBrush)
        clipPath(armPath) {
            // Subtle warm subsurface bounce along outer biceps
            drawLine(
                color = tone.rimLight.copy(alpha = if (dir < 0) 0.42f else 0.18f),
                start = Offset(shX + dir * c.armW * 0.55f, shY + 10f * s),
                end = Offset(elX + dir * c.armW * 0.24f, elY - 6f * s),
                strokeWidth = c.armW * 0.28f,
                cap = StrokeCap.Round
            )
            // Axilla / inner bicep contact shadow
            drawLine(
                color = tone.skinDeep.copy(alpha = 0.26f),
                start = Offset(shX - dir * c.armW * 0.48f, shY + 16f * s),
                end = Offset(elX - dir * c.armW * 0.42f, elY - 12f * s),
                strokeWidth = c.armW * 0.22f,
                cap = StrokeCap.Round
            )
        }
        // Subtle elbow crease + delicate finger separation lines
        drawLine(
            color = tone.skinShadow.copy(alpha = 0.36f),
            start = Offset(elX - dir * c.armW * 0.24f, elY + 2f * s),
            end = Offset(elX + dir * c.armW * 0.20f, elY + 3f * s),
            strokeWidth = 1.1f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tone.skinDeep.copy(alpha = 0.24f),
            start = Offset(wrX + dir * c.armW * 0.08f, wrY + handLen * 0.62f),
            end = Offset(wrX + dir * c.armW * 0.06f, wrY + handLen * 0.96f),
            strokeWidth = 0.9f * s,
            cap = StrokeCap.Round
        )
        drawPath(armPath, color = tone.skinDeep.copy(alpha = 0.26f), style = Stroke(width = 1.0f))
    }

    // 3. Sculpted Legs with quadriceps planes, patella/tendon shadows, calves, ankle malleoli & grounded feet
    val innerGap = ((10.5f - (thighCm - 52f) * 0.30f).coerceIn(1.5f, 12.5f)) * s
    for (dir in listOf(-1f, 1f)) {
        val outerHipX = cx + dir * c.hipHw
        val innerThighX = cx + dir * innerGap
        val midKneeX = cx + dir * (innerGap + c.thighW * 0.58f)
        val kneeHw = c.thighW * 0.40f
        val calfOuterX = cx + dir * (innerGap + c.thighW * 1.05f)
        val calfInnerX = cx + dir * (innerGap + c.thighW * 0.22f)
        val ankleX = midKneeX - dir * 1.5f * s
        val ankleHw = c.thighW * 0.245f

        val legBrush = Brush.horizontalGradient(
            0.0f to if (dir < 0) tone.skinShadow else tone.skinDeep.copy(alpha = 0.92f),
            0.28f to tone.rimLight.copy(alpha = 0.92f),
            0.55f to tone.skinLight,
            0.85f to tone.skinMid,
            1.0f to tone.skinShadow,
            startX = midKneeX - c.thighW * 0.65f,
            endX = midKneeX + c.thighW * 0.65f
        )

        val legPath = Path().apply {
            moveTo(outerHipX, c.hipY)
            // Lateral thigh (vastus lateralis sweep)
            cubicTo(outerHipX + dir * 2.8f * s, c.crotchY + 18f * s, midKneeX + dir * (kneeHw + c.thighW * 0.34f), c.kneeY - 30f * s, midKneeX + dir * kneeHw, c.kneeY)
            // Lateral gastrocnemius calf
            cubicTo(calfOuterX + dir * 3.0f * s, c.calfY - 12f * s, calfOuterX + dir * 1.5f * s, c.calfY + 14f * s, ankleX + dir * ankleHw, c.ankleY)
            // Grounded natural foot silhouette with subtle toe spread
            cubicTo(ankleX + dir * (ankleHw + 9f * s), floorY - 4f * s, ankleX + dir * (ankleHw + 8f * s), floorY + 2f * s, ankleX - dir * (ankleHw + 2f * s), floorY + 2f * s)
            cubicTo(ankleX - dir * (ankleHw + 4f * s), floorY - 4f * s, ankleX - dir * ankleHw * 0.92f, c.ankleY + 2f * s, ankleX - dir * ankleHw, c.ankleY)
            // Medial gastrocnemius calf
            cubicTo(calfInnerX - dir * 1f * s, c.calfY + 12f * s, calfInnerX - dir * 3.2f * s, c.calfY - 12f * s, midKneeX - dir * kneeHw, c.kneeY)
            // Medial thigh (vastus medialis + gracilis)
            cubicTo(innerThighX + dir * 0.5f * s, c.kneeY - 26f * s, innerThighX, c.crotchY + 14f * s, cx + dir * 1.2f * s, c.crotchY - 4f * s)
            close()
        }
        drawPath(legPath, brush = legBrush)

        // Contact ground shadow directly under each sole
        drawOval(
            color = Color(0xFF3E3125).copy(alpha = 0.28f),
            topLeft = Offset(ankleX - ankleHw * 1.45f, floorY - 1.5f * s),
            size = Size(ankleHw * 2.95f, 5.5f * s)
        )

        clipPath(legPath) {
            // Front thigh studio sheen (quadriceps crest)
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.08f)),
                    startY = c.crotchY + 8f * s,
                    endY = c.kneeY
                ),
                start = Offset(cx + dir * (c.hipHw * 0.54f), c.crotchY + 10f * s),
                end = Offset(midKneeX - dir * 1f * s, c.kneeY - 8f * s),
                strokeWidth = (c.thighW * 0.28f).coerceAtLeast(4f),
                cap = StrokeCap.Round
            )
            // Shin tibia specular strip
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                    startY = c.kneeY + 10f * s,
                    endY = c.ankleY
                ),
                start = Offset(midKneeX - dir * 1.2f * s, c.kneeY + 12f * s),
                end = Offset(ankleX, c.ankleY - 4f * s),
                strokeWidth = (c.thighW * 0.14f).coerceAtLeast(2.5f),
                cap = StrokeCap.Round
            )
            // Inner thigh soft ambient occlusion
            drawLine(
                color = tone.skinDeep.copy(alpha = 0.22f),
                start = Offset(innerThighX + dir * 2f * s, c.crotchY + 6f * s),
                end = Offset(midKneeX - dir * kneeHw, c.kneeY - 10f * s),
                strokeWidth = 4.5f * s,
                cap = StrokeCap.Round
            )
        }
        // Sculpted patella (kneecap) planes & tiny shadow crescents
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(tone.rimLight.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(midKneeX - 1.5f * s, c.kneeY - 2f * s),
                radius = kneeHw * 0.85f
            ),
            topLeft = Offset(midKneeX - kneeHw * 0.58f, c.kneeY - 7f * s),
            size = Size(kneeHw * 1.16f, 14f * s)
        )
        drawArc(
            color = tone.skinShadow.copy(alpha = 0.38f),
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(midKneeX - kneeHw * 0.52f, c.kneeY - 3f * s),
            size = Size(kneeHw * 1.04f, 9f * s),
            style = Stroke(1.3f * s, cap = StrokeCap.Round)
        )
        // Subtle toe separation lines for grounded realism
        for (t in listOf(-0.45f, 0.05f, 0.50f)) {
            drawLine(
                color = tone.skinDeep.copy(alpha = 0.22f),
                start = Offset(ankleX + dir * ankleHw * t, floorY - 3.6f * s),
                end = Offset(ankleX + dir * ankleHw * (t + 0.08f), floorY + 1.2f * s),
                strokeWidth = 0.9f * s
            )
        }
        // Inner ankle malleolus highlight
        drawCircle(
            color = tone.rimLight.copy(alpha = 0.30f),
            radius = 2.6f * s,
            center = Offset(ankleX - dir * ankleHw * 0.58f, c.ankleY)
        )
        drawPath(legPath, color = tone.skinDeep.copy(alpha = 0.24f), style = Stroke(width = 1.05f))
    }

    // 4. Sculpted Neck with Sternocleidomastoid (SCM) muscle V-lines & Suprasternal notch
    val neckPath = Path().apply {
        moveTo(cx - c.neckHw * 0.92f, c.chinY - 4f * s)
        lineTo(cx + c.neckHw * 0.92f, c.chinY - 4f * s)
        cubicTo(cx + c.neckHw * 1.02f, c.neckBaseY - 4f * s, cx + c.neckHw * 1.44f, c.shoulderY - 2f * s, cx + c.neckHw * 1.65f, c.shoulderY + 4f * s)
        lineTo(cx - c.neckHw * 1.65f, c.shoulderY + 4f * s)
        cubicTo(cx - c.neckHw * 1.44f, c.shoulderY - 2f * s, cx - c.neckHw * 1.02f, c.neckBaseY - 4f * s, cx - c.neckHw * 0.92f, c.chinY - 4f * s)
        close()
    }
    drawPath(neckPath, brush = skinBrush)
    // Soft ambient occlusion cast shadow under jaw/chin
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(tone.skinDeep.copy(alpha = 0.44f), tone.skinShadow.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(cx, c.chinY + 1f * s),
            radius = c.neckHw * 1.35f
        ),
        topLeft = Offset(cx - c.neckHw * 1.1f, c.chinY - 2f * s),
        size = Size(c.neckHw * 2.2f, 14f * s)
    )
    // SCM neck tendons curving gently to suprasternal hollow
    for (dir in listOf(-1f, 1f)) {
        drawLine(
            color = tone.skinShadow.copy(alpha = 0.34f),
            start = Offset(cx + dir * c.neckHw * 0.72f, c.chinY + 4f * s),
            end = Offset(cx + dir * c.neckHw * 0.16f, c.neckBaseY + 6f * s),
            strokeWidth = 1.6f * s,
            cap = StrokeCap.Round
        )
    }

    // 5. Sculpted Torso
    val torsoPath = Path().apply {
        moveTo(cx - c.neckHw * 1.46f, c.shoulderY - 2f * s)
        cubicTo(cx - c.shoulderHw * 0.72f, c.shoulderY - 2f * s, cx - c.shoulderHw * 1.04f, c.shoulderY + 5f * s, cx - c.shoulderHw, c.shoulderY + 14f * s)
        cubicTo(cx - c.chestHw * 1.08f, c.chestY - 12f * s, cx - c.chestHw * 1.06f, c.chestY + 10f * s, cx - c.chestHw * 0.96f, c.underBustY)
        cubicTo(cx - c.waistHw * 1.08f, c.underBustY + 14f * s, cx - c.waistHw * 1.01f, c.waistY - 8f * s, cx - c.waistHw, c.waistY)
        cubicTo(cx - c.waistHw * 1.05f, c.waistY + 16f * s, cx - c.hipHw * 1.03f, c.hipY - 20f * s, cx - c.hipHw, c.hipY)
        cubicTo(cx - c.hipHw * 0.96f, c.crotchY - 4f * s, cx - c.hipHw * 0.35f, c.crotchY + 4f * s, cx, c.crotchY + 2f * s)
        cubicTo(cx + c.hipHw * 0.35f, c.crotchY + 4f * s, cx + c.hipHw * 0.96f, c.crotchY - 4f * s, cx + c.hipHw, c.hipY)
        cubicTo(cx + c.hipHw * 1.03f, c.hipY - 20f * s, cx + c.waistHw * 1.05f, c.waistY + 16f * s, cx + c.waistHw, c.waistY)
        cubicTo(cx + c.waistHw * 1.01f, c.waistY - 8f * s, cx + c.waistHw * 1.08f, c.underBustY + 14f * s, cx + c.chestHw * 0.96f, c.underBustY)
        cubicTo(cx + c.chestHw * 1.06f, c.chestY + 10f * s, cx + c.chestHw * 1.08f, c.chestY - 12f * s, cx + c.shoulderHw, c.shoulderY + 14f * s)
        cubicTo(cx + c.shoulderHw * 1.04f, c.shoulderY + 5f * s, cx + c.shoulderHw * 0.72f, c.shoulderY - 2f * s, cx + c.neckHw * 1.46f, c.shoulderY - 2f * s)
        close()
    }
    drawPath(torsoPath, brush = skinBrush)

    // Collarbones & suprasternal notch
    drawCircle(
        color = tone.skinShadow.copy(alpha = 0.28f),
        radius = 3.2f * s,
        center = Offset(cx, c.neckBaseY + 5f * s)
    )
    for (dir in listOf(-1f, 1f)) {
        val clavPath = Path().apply {
            moveTo(cx + dir * 5f * s, c.neckBaseY + 6f * s)
            quadraticTo(cx + dir * c.shoulderHw * 0.28f, c.neckBaseY + 2f * s, cx + dir * (c.shoulderHw * 0.62f), c.shoulderY + 4f * s)
        }
        drawPath(clavPath, color = tone.skinShadow.copy(alpha = 0.44f), style = Stroke(2.2f * s, cap = StrokeCap.Round))
        drawLine(
            color = tone.rimLight.copy(alpha = 0.56f),
            start = Offset(cx + dir * 6f * s, c.neckBaseY + 4.4f * s),
            end = Offset(cx + dir * (c.shoulderHw * 0.58f), c.shoulderY + 2.2f * s),
            strokeWidth = 1.6f * s,
            cap = StrokeCap.Round
        )
    }

    // Subtle anatomical abdominal shading (linea alba + obliques)
    drawLine(
        color = tone.skinShadow.copy(alpha = 0.20f),
        start = Offset(cx, c.underBustY + 10f * s),
        end = Offset(cx, c.waistY - 4f * s),
        strokeWidth = 2.0f * s,
        cap = StrokeCap.Round
    )
    for (dir in listOf(-1f, 1f)) {
        drawLine(
            color = tone.skinShadow.copy(alpha = 0.14f),
            start = Offset(cx + dir * c.waistHw * 0.52f, c.underBustY + 14f * s),
            end = Offset(cx + dir * c.waistHw * 0.44f, c.waistY + 6f * s),
            strokeWidth = 3.0f * s,
            cap = StrokeCap.Round
        )
        // Bust/pectoral volumetric highlight
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(cx + dir * c.chestHw * 0.40f - 2f * s, c.chestY - 3f * s),
                radius = c.chestHw * 0.46f
            ),
            topLeft = Offset(cx + dir * c.chestHw * 0.40f - c.chestHw * 0.36f, c.chestY - 12f * s),
            size = Size(c.chestHw * 0.72f, 22f * s)
        )
    }
    // Navel dimple
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(tone.skinDeep.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(cx, c.waistY + 4f * s),
            radius = 5.2f * s
        ),
        topLeft = Offset(cx - 2.3f * s, c.waistY + 1f * s),
        size = Size(4.6f * s, 6.2f * s)
    )

    // 6. Tailored Stitched Studio Athletic Wear (Female two-piece vs Male compression shorts)
    if (showSuit) {
        if (!isMale) {
            val topPath = Path().apply {
                moveTo(cx - c.shoulderHw * 0.43f, c.shoulderY + 1f * s)
                lineTo(cx - c.shoulderHw * 0.27f, c.shoulderY + 2f * s)
                quadraticTo(cx, c.chestY - 5f * s, cx + c.shoulderHw * 0.27f, c.shoulderY + 2f * s)
                lineTo(cx + c.shoulderHw * 0.43f, c.shoulderY + 1f * s)
                cubicTo(cx + c.chestHw * 0.72f, c.chestY - 12f * s, cx + c.chestHw * 0.99f, c.chestY, cx + c.chestHw * 0.95f, c.underBustY + 2f * s)
                quadraticTo(cx, c.underBustY + 8f * s, cx - c.chestHw * 0.95f, c.underBustY + 2f * s)
                cubicTo(cx - c.chestHw * 0.99f, c.chestY, cx - c.chestHw * 0.72f, c.chestY - 12f * s, cx - c.shoulderHw * 0.43f, c.shoulderY + 1f * s)
                close()
            }
            // Soft cast shadow on skin beneath underband
            drawPath(
                Path().apply {
                    moveTo(cx - c.chestHw * 0.95f, c.underBustY + 4f * s)
                    quadraticTo(cx, c.underBustY + 10.5f * s, cx + c.chestHw * 0.95f, c.underBustY + 4f * s)
                },
                color = tone.skinDeep.copy(alpha = 0.26f),
                style = Stroke(3.2f * s, cap = StrokeCap.Round)
            )
            drawPath(topPath, brush = suitBrush)
            // Subtle ribbed underband & fabric sheen
            drawPath(
                Path().apply {
                    moveTo(cx - c.chestHw * 0.94f, c.underBustY - 3f * s)
                    quadraticTo(cx, c.underBustY + 2.5f * s, cx + c.chestHw * 0.94f, c.underBustY - 3f * s)
                },
                color = Color.White.copy(alpha = 0.22f),
                style = Stroke(1.2f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
            )
            drawPath(topPath, color = tone.garmentDark.copy(alpha = 0.34f), style = Stroke(1.1f))
        }

        val bottomTopY = c.waistY + (if (isMale) 14f else 9f) * s
        val shortBottomY = c.crotchY + (if (isMale) 32f else 18f) * s
        val bottomPath = Path().apply {
            moveTo(cx - c.waistHw * 1.01f, bottomTopY)
            quadraticTo(cx, bottomTopY + 5f * s, cx + c.waistHw * 1.01f, bottomTopY)
            cubicTo(cx + c.hipHw * 1.04f, c.hipY - 16f * s, cx + c.hipHw * 1.02f, c.hipY + 10f * s, cx + c.hipHw * 0.94f, shortBottomY)
            lineTo(cx + innerGap + 1f * s, shortBottomY - 3f * s)
            lineTo(cx, c.crotchY + 2f * s)
            lineTo(cx - innerGap - 1f * s, shortBottomY - 3f * s)
            lineTo(cx - c.hipHw * 0.94f, shortBottomY)
            cubicTo(cx - c.hipHw * 1.02f, c.hipY + 10f * s, cx - c.hipHw * 1.04f, c.hipY - 16f * s, cx - c.waistHw * 1.01f, bottomTopY)
            close()
        }
        drawPath(bottomPath, brush = suitBrush)
        // Waistband seam stitch line
        drawPath(
            Path().apply {
                moveTo(cx - c.waistHw * 1.00f, bottomTopY + 7f * s)
                quadraticTo(cx, bottomTopY + 12f * s, cx + c.waistHw * 1.00f, bottomTopY + 7f * s)
            },
            color = Color.White.copy(alpha = 0.24f),
            style = Stroke(1.1f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
        )
        drawPath(bottomPath, color = tone.garmentDark.copy(alpha = 0.30f), style = Stroke(1.0f))
    }

    drawPath(torsoPath, color = tone.skinDeep.copy(alpha = 0.24f), style = Stroke(width = 1.15f))

    // 7. Realistic Sculpted Head with Ears, Jawline, Soft Facial Light Planes & Layered Hair
    drawRealisticFrontHead(cx, c, isMale, tone)

    // 8. Tailor's Curved Measuring Tapes & Callouts
    if (showTapeGuides) {
        drawTapeLineAndBadge(cx, c.chestHw, c.chestY, 7f * s, "Göğüs", fmtCm(chestCm), true, Color(0xFF2F5D50), w)
        drawTapeLineAndBadge(cx, c.waistHw, c.waistY, 5f * s, "Bel", fmtCm(waistCm), false, Color(0xFFC46447), w)
        drawTapeLineAndBadge(cx, c.hipHw, c.hipY, 8f * s, "Kalça", fmtCm(hipCm), true, Color(0xFF8C4E69), w)

        val armLineY = c.chestY + 26f * s
        val armX = cx - c.shoulderHw - c.armW * 0.62f
        drawCalloutBadge(armX, armLineY, w * 0.03f, armLineY - 38f, "Kol ${fmtCm(armCm)}", Color(0xFF5F8D6A), true)

        val thighY = c.crotchY + (c.kneeY - c.crotchY) * 0.42f
        drawCalloutBadge(cx - c.hipHw * 0.90f, thighY, w * 0.03f, thighY, "Uyluk ${fmtCm(thighCm)}", Color(0xFF2B7A8B), true)

        val clampedRulerX = (cx + c.hipHw * 1.18f + 16f).coerceAtMost(w * 0.80f)
        val inseamAccent = Color(0xFF6B5344)
        drawLine(inseamAccent, Offset(clampedRulerX, c.crotchY), Offset(clampedRulerX, floorY - 4f), 2.2f)
        drawLine(inseamAccent, Offset(clampedRulerX - 6f, c.crotchY), Offset(clampedRulerX + 6f, c.crotchY), 2.2f)
        drawLine(inseamAccent, Offset(clampedRulerX - 6f, floorY - 4f), Offset(clampedRulerX + 6f, floorY - 4f), 2.2f)
        drawBadgePill("İç Bacak\n${fmtCm(inseamCm)}", (clampedRulerX + 10f).coerceAtMost(w - 148f), (c.crotchY + floorY) * 0.5f - 28f, inseamAccent, true)
    }
}

private fun DrawScope.drawRealisticFrontHead(
    cx: Float,
    c: BodyCoords,
    isMale: Boolean,
    tone: BodyTonePalette
) {
    val s = c.scale
    val hw = c.headW * 0.5f
    val top = c.headTopY
    val chin = c.chinY
    val eyeY = top + c.headH * 0.46f

    // Ears tucked cleanly behind jawline
    for (dir in listOf(-1f, 1f)) {
        drawOval(
            color = tone.skinShadow,
            topLeft = Offset(cx + dir * hw * 0.90f - 3.0f * s, eyeY - 2f * s),
            size = Size(6.0f * s, c.headH * 0.24f)
        )
        drawOval(
            color = tone.skinDeep.copy(alpha = 0.28f),
            topLeft = Offset(cx + dir * hw * 0.92f - 1.4f * s, eyeY + 1f * s),
            size = Size(2.8f * s, c.headH * 0.14f)
        )
    }

    // Sculpted anatomical cranium & jaw contour (angular for male, soft oval for female)
    val jawSpread = if (isMale) 0.72f else 0.62f
    val headPath = Path().apply {
        moveTo(cx, top)
        cubicTo(cx + hw * 0.92f, top, cx + hw * 1.06f, top + c.headH * 0.32f, cx + hw * 0.98f, top + c.headH * 0.56f)
        cubicTo(cx + hw * 0.92f, top + c.headH * 0.76f, cx + hw * jawSpread, chin - c.headH * 0.08f, cx, chin)
        cubicTo(cx - hw * jawSpread, chin - c.headH * 0.08f, cx - hw * 0.92f, top + c.headH * 0.76f, cx - hw * 0.98f, top + c.headH * 0.56f)
        cubicTo(cx - hw * 1.06f, top + c.headH * 0.32f, cx - hw * 0.92f, top, cx, top)
        close()
    }
    drawPath(
        headPath,
        brush = Brush.radialGradient(
            colors = listOf(tone.rimLight, tone.skinLight, tone.skinMid, tone.skinShadow),
            center = Offset(cx - hw * 0.22f, top + c.headH * 0.36f),
            radius = c.headH * 0.78f
        )
    )
    // Soft cheek/temple sculptural planes (mannequin studio lighting — serene & non-uncanny)
    for (dir in listOf(-1f, 1f)) {
        drawOval(
            color = tone.skinShadow.copy(alpha = 0.20f),
            topLeft = Offset(cx + dir * hw * 0.52f - 4f * s, top + c.headH * 0.44f),
            size = Size(8f * s, c.headH * 0.24f)
        )
        // Subtle brow shadow
        drawLine(
            color = tone.hairColor.copy(alpha = 0.38f),
            start = Offset(cx + dir * hw * 0.16f, eyeY - 3.6f * s),
            end = Offset(cx + dir * hw * 0.58f, eyeY - 2.6f * s),
            strokeWidth = (if (isMale) 2.2f else 1.5f) * s,
            cap = StrokeCap.Round
        )
        // Delicate serene closed-eye / upper-lid shading
        drawArc(
            color = tone.skinDeep.copy(alpha = 0.36f),
            startAngle = 10f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(cx + dir * hw * 0.36f - 4f * s, eyeY + 0.5f * s),
            size = Size(8f * s, 3.6f * s),
            style = Stroke(1.0f * s, cap = StrokeCap.Round)
        )
    }
    // Nose bridge highlight & subtle tip shadow
    drawLine(
        color = tone.rimLight.copy(alpha = 0.58f),
        start = Offset(cx, eyeY - 1f * s),
        end = Offset(cx, top + c.headH * 0.67f),
        strokeWidth = 2.0f * s,
        cap = StrokeCap.Round
    )
    drawOval(
        color = tone.skinShadow.copy(alpha = 0.34f),
        topLeft = Offset(cx - 3.2f * s, top + c.headH * 0.67f),
        size = Size(6.4f * s, 2.8f * s)
    )
    // Gentle sculptural lip tone plane
    drawOval(
        color = tone.skinDeep.copy(alpha = 0.28f),
        topLeft = Offset(cx - 5.2f * s, top + c.headH * 0.77f),
        size = Size(10.4f * s, 3.2f * s)
    )
    drawPath(headPath, color = tone.skinDeep.copy(alpha = 0.22f), style = Stroke(1.0f))

    // Layered editorial hair with subtle sheen highlight
    val hairPath = Path().apply {
        moveTo(cx - hw * 1.02f, top + c.headH * 0.38f)
        cubicTo(cx - hw * 1.12f, top + c.headH * 0.02f, cx, top - 6f * s, cx + hw * 1.12f, top + c.headH * 0.02f)
        cubicTo(cx + hw * 1.08f, top + c.headH * 0.38f, cx + hw * 0.96f, top + c.headH * 0.34f, cx + hw * 0.80f, top + c.headH * 0.24f)
        if (isMale) {
            quadraticTo(cx, top + c.headH * 0.14f, cx - hw * 0.80f, top + c.headH * 0.24f)
        } else {
            // Soft parted framing hairline
            quadraticTo(cx + hw * 0.25f, top + c.headH * 0.16f, cx - hw * 0.06f, top + c.headH * 0.18f)
            quadraticTo(cx - hw * 0.42f, top + c.headH * 0.16f, cx - hw * 0.80f, top + c.headH * 0.24f)
        }
        close()
    }
    drawPath(hairPath, color = tone.hairColor)
    // Glossy hair crown highlight band
    drawArc(
        color = Color.White.copy(alpha = 0.16f),
        startAngle = 205f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(cx - hw * 0.72f, top + 2f * s),
        size = Size(hw * 1.44f, c.headH * 0.28f),
        style = Stroke(2.4f * s, cap = StrokeCap.Round)
    )
}
