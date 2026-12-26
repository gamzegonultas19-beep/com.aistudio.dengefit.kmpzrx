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
 * High-craft realistic side-profile human figure with true anatomical profile features:
 * sculpted forehead/brow/nose/lips/chin/jawline/ear, natural S-curve cervical-lumbar spine,
 * anatomical chest/ribcage/abdomen/glutes/quad/hamstring/calf/Achilles/arch foot silhouette,
 * articulated resting side arm & hand, layered hair/chignon, and tailored athletic wear.
 */
internal fun DrawScope.drawRealisticSideFigure(
    cx: Float, w: Float, h: Float, floorY: Float,
    chestCm: Float, waistCm: Float, hipCm: Float,
    thighCm: Float, armCm: Float, inseamCm: Float,
    heightCm: Float, gender: Gender,
    tone: BodyTonePalette, showSuit: Boolean, showTapeGuides: Boolean
) {
    val c = computeBodyMetrics(w, h, floorY, chestCm, waistCm, hipCm, thighCm, armCm, inseamCm, heightCm, gender)
    val s = c.scale
    val isMale = gender == Gender.MALE

    val skinBrush = Brush.horizontalGradient(
        0.0f to tone.skinDeep,
        0.22f to tone.skinShadow,
        0.58f to tone.skinMid,
        0.84f to tone.skinLight,
        1.0f to tone.rimLight,
        startX = cx - c.hipHw * 0.9f,
        endX = cx + c.hipHw * 0.9f
    )
    val suitBrush = Brush.horizontalGradient(
        0.0f to tone.garmentDark,
        0.50f to tone.garmentMid,
        1.0f to tone.garmentLight,
        startX = cx - c.hipHw * 0.85f,
        endX = cx + c.hipHw * 0.85f
    )

    // Side projections (facing RIGHT)
    val chestFront = cx + ((chestCm / 92f) * 24.5f * s).coerceIn(15f * s, 44f * s)
    val bellyFront = cx + ((waistCm / 70f) * 18.0f * s).coerceIn(10f * s, 42f * s)
    val hipFront = cx + ((hipCm / 98f) * 19.0f * s).coerceIn(12f * s, 38f * s)
    val backUpper = cx - 17f * s
    val backWaist = cx - 10.5f * s
    val gluteBack = cx - ((hipCm / 98f) * (if (isMale) 22.5f else 28.5f) * s).coerceIn(16f * s, 48f * s)
    val thighFront = cx + ((thighCm / 56f) * 18.0f * s).coerceIn(11f * s, 31f * s)
    val thighBack = cx - ((thighCm / 56f) * 18.5f * s).coerceIn(11f * s, 31f * s)

    // 1. Far slightly offset subtle shadow leg for realistic 3D depth separation
    val farLeg = Path().apply {
        moveTo(hipFront - 8f * s, c.crotchY - 6f * s)
        cubicTo(thighFront - 3f * s, c.crotchY + 24f * s, cx + 6f * s, c.kneeY - 22f * s, cx + 5f * s, c.kneeY)
        cubicTo(cx + 4f * s, c.calfY, cx + 3f * s, c.ankleY, cx + 3f * s, c.ankleY)
        lineTo(cx + 22f * s, floorY + 1f * s)
        lineTo(cx - 14f * s, floorY + 1f * s)
        cubicTo(cx - 14f * s, c.ankleY, cx - 19f * s, c.calfY + 8f * s, cx - 19f * s, c.calfY - 12f * s)
        cubicTo(cx - 12f * s, c.kneeY + 6f * s, thighBack - 6f * s, c.crotchY + 24f * s, gluteBack + 8f * s, c.crotchY - 4f * s)
        close()
    }
    drawPath(farLeg, color = tone.skinDeep.copy(alpha = 0.50f))

    // 2. Foreground Sculpted Side Leg (quad, patella, tibia, arch foot, Achilles, gastrocnemius, hamstring)
    val legPath = Path().apply {
        moveTo(hipFront - 3f * s, c.crotchY - 12f * s)
        cubicTo(thighFront + 4f * s, c.crotchY + 24f * s, cx + 11f * s, c.kneeY - 24f * s, cx + 10f * s, c.kneeY)
        cubicTo(cx + 8.5f * s, c.calfY, cx + 6.5f * s, c.ankleY - 6f * s, cx + 6.5f * s, c.ankleY)
        // Natural arch & dorsal foot sloping to toes
        cubicTo(cx + 20f * s, floorY - 10f * s, cx + 32f * s, floorY - 3f * s, cx + 30f * s, floorY + 2f * s)
        cubicTo(cx + 18f * s, floorY + 2f * s, cx + 10f * s, floorY - 1f * s, cx + 2f * s, floorY + 2f * s)
        lineTo(cx - 11f * s, floorY + 2f * s)
        // Heel pad & slender Achilles tendon -> gastrocnemius calf belly
        cubicTo(cx - 14f * s, floorY - 6f * s, cx - 9f * s, c.ankleY - 2f * s, cx - 10f * s, c.ankleY - 12f * s)
        cubicTo(cx - 18f * s, c.calfY + 12f * s, cx - 19f * s, c.calfY - 14f * s, cx - 9f * s, c.kneeY + 8f * s)
        cubicTo(thighBack - 4f * s, c.crotchY + 26f * s, gluteBack + 3f * s, c.crotchY - 2f * s, gluteBack + 2f * s, c.crotchY - 6f * s)
        close()
    }
    drawPath(legPath, brush = skinBrush)
    drawOval(
        color = Color(0xFF3E3125).copy(alpha = 0.28f),
        topLeft = Offset(cx - 14f * s, floorY - 1.5f * s),
        size = Size(48f * s, 5.5f * s)
    )
    clipPath(legPath) {
        drawLine(
            color = tone.rimLight.copy(alpha = 0.36f),
            start = Offset(thighFront - 2f * s, c.crotchY + 14f * s),
            end = Offset(cx + 8f * s, c.kneeY - 8f * s),
            strokeWidth = 5.5f * s,
            cap = StrokeCap.Round
        )
    }
    drawPath(legPath, color = tone.skinDeep.copy(alpha = 0.26f), style = Stroke(1.1f))

    // 3. Sculpted Cervical Neck & Natural S-Curve Spine Torso (no boxy rectangles!)
    val neckProfile = Path().apply {
        moveTo(cx + 7f * s, c.chinY - 4f * s)
        // Slight forward anatomical curve of throat
        cubicTo(cx + 6.5f * s, c.neckBaseY - 2f * s, cx + 9.5f * s, c.shoulderY - 2f * s, cx + 10f * s, c.shoulderY + 4f * s)
        lineTo(cx - 10f * s, c.shoulderY + 4f * s)
        // Nape curve from occiput to C7 trapezius
        cubicTo(cx - 11f * s, c.neckBaseY - 2f * s, cx - 9f * s, c.chinY + 2f * s, cx - 9f * s, c.chinY - 6f * s)
        close()
    }
    drawPath(neckProfile, brush = skinBrush)

    val torsoSide = Path().apply {
        moveTo(cx + 9f * s, c.shoulderY - 2f * s)
        cubicTo(
            chestFront + (if (isMale) 2f * s else 8f * s), c.chestY - 10f * s,
            chestFront + (if (isMale) 1f * s else 10f * s), c.chestY + 10f * s,
            chestFront - 8f * s, c.underBustY + 2f * s
        )
        cubicTo(bellyFront + 2f * s, c.waistY - 8f * s, bellyFront + 3.5f * s, c.waistY + 10f * s, hipFront, c.hipY)
        lineTo(hipFront - 3f * s, c.crotchY - 2f * s)
        lineTo(gluteBack + 2f * s, c.crotchY - 4f * s)
        // Anatomical gluteal curve
        cubicTo(gluteBack - 6f * s, c.hipY + 8f * s, gluteBack - 3.5f * s, c.hipY - 18f * s, backWaist, c.waistY + 2f * s)
        // Lumbar lordosis -> thoracic scapula curve
        cubicTo(backWaist - 1.5f * s, c.underBustY + 4f * s, backUpper - 4.5f * s, c.chestY, backUpper + 6f * s, c.shoulderY)
        close()
    }
    drawPath(torsoSide, brush = skinBrush)
    drawPath(torsoSide, color = tone.skinDeep.copy(alpha = 0.24f), style = Stroke(1.1f))

    // 4. Tailored Side Athletic Wear with stitching seams
    if (showSuit) {
        if (!isMale) {
            val topSide = Path().apply {
                moveTo(cx + 8f * s, c.shoulderY + 1f * s)
                cubicTo(chestFront + 9f * s, c.chestY - 8f * s, chestFront + 10.5f * s, c.chestY + 10f * s, chestFront - 8f * s, c.underBustY + 2f * s)
                lineTo(backWaist - 1f * s, c.underBustY + 2f * s)
                cubicTo(backUpper - 4f * s, c.chestY, backUpper + 6f * s, c.shoulderY + 1f * s, cx + 8f * s, c.shoulderY + 1f * s)
                close()
            }
            drawPath(topSide, brush = suitBrush)
            drawPath(topSide, color = tone.garmentDark.copy(alpha = 0.30f), style = Stroke(1.0f))
        }
        val bottomTopY = c.waistY + (if (isMale) 13f else 8f) * s
        val shortBottomY = c.crotchY + (if (isMale) 28f else 13f) * s
        val bottomSide = Path().apply {
            moveTo(bellyFront + 2.5f * s, bottomTopY)
            cubicTo(hipFront + 2f * s, c.hipY - 10f * s, hipFront, c.hipY + 12f * s, hipFront - 3f * s, shortBottomY)
            lineTo(gluteBack + 4f * s, shortBottomY + 2f * s)
            cubicTo(gluteBack - 5f * s, c.hipY + 8f * s, gluteBack - 2.5f * s, c.hipY - 16f * s, backWaist, bottomTopY)
            close()
        }
        drawPath(bottomSide, brush = suitBrush)
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(backWaist + 2f * s, bottomTopY + 7f * s),
            end = Offset(bellyFront, bottomTopY + 7f * s),
            strokeWidth = 1.1f * s,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
        )
        drawPath(bottomSide, color = tone.garmentDark.copy(alpha = 0.28f), style = Stroke(1.0f))
    }

    // 5. Realistic Articulated Resting Side Arm & Hand (no straight drawLine!)
    val armW = (armCm / 29f * 10.2f * s).coerceIn(6.8f * s, 16.5f * s)
    val shX = cx - 2f * s
    val shY = c.shoulderY + 8f * s
    val elX = cx - 5f * s
    val elY = c.waistY - 4f * s
    val wrX = cx + 5f * s
    val wrY = c.crotchY + 2f * s
    val sideArm = Path().apply {
        moveTo(shX + armW * 0.9f, shY)
        cubicTo(shX + armW * 1.15f, shY + 26f * s, elX + armW * 0.85f, elY - 12f * s, elX + armW * 0.72f, elY)
        cubicTo(elX + armW * 0.78f, elY + 20f * s, wrX + armW * 0.56f, wrY - 8f * s, wrX + armW * 0.45f, wrY)
        // Side profile relaxed hand
        cubicTo(wrX + armW * 0.78f, wrY + 14f * s, wrX + armW * 0.52f, wrY + 27f * s, wrX + armW * 0.05f, wrY + 28f * s)
        cubicTo(wrX - armW * 0.45f, wrY + 24f * s, wrX - armW * 0.52f, wrY + 8f * s, wrX - armW * 0.38f, wrY)
        cubicTo(elX - armW * 0.72f, elY + 22f * s, elX - armW * 0.85f, elY + 4f * s, elX - armW * 0.82f, elY - 4f * s)
        cubicTo(shX - armW * 1.05f, shY + 24f * s, shX - armW * 0.92f, shY - 6f * s, shX + armW * 0.1f, shY - 8f * s)
        close()
    }
    drawPath(
        sideArm,
        brush = Brush.horizontalGradient(
            colors = listOf(tone.skinShadow, tone.skinMid, tone.skinLight, tone.rimLight.copy(alpha = 0.82f)),
            startX = shX - armW * 1.1f,
            endX = shX + armW * 1.2f
        )
    )
    drawPath(sideArm, color = tone.skinDeep.copy(alpha = 0.28f), style = Stroke(1.0f, join = StrokeJoin.Round))

    // 6. Sculpted Anatomical Profile Head (forehead, brow ridge, nose, philtrum, lips, chin, jaw, ear)
    val hw = c.headW * 0.5f
    val top = c.headTopY
    val chin = c.chinY
    val profileHead = Path().apply {
        // Crown -> occiput (back of skull) -> nape
        moveTo(cx - hw * 0.08f, top)
        cubicTo(cx - hw * 0.96f, top, cx - hw * 1.14f, top + c.headH * 0.38f, cx - hw * 0.86f, top + c.headH * 0.70f)
        cubicTo(cx - hw * 0.70f, top + c.headH * 0.84f, cx - hw * 0.28f, chin - 4f * s, cx + hw * 0.30f, chin - 2f * s)
        // Chin tip -> gentle lower lip -> upper lip -> philtrum -> nose tip -> brow -> forehead!
        cubicTo(cx + hw * 0.72f, chin + 1f * s, cx + hw * 0.86f, chin - c.headH * 0.08f, cx + hw * 0.78f, top + c.headH * 0.82f)
        cubicTo(cx + hw * 0.92f, top + c.headH * 0.79f, cx + hw * 0.88f, top + c.headH * 0.73f, cx + hw * 0.82f, top + c.headH * 0.69f)
        // Nose base -> sculptural nose bridge -> glabella
        cubicTo(cx + hw * 1.14f, top + c.headH * 0.65f, cx + hw * 1.18f, top + c.headH * 0.58f, cx + hw * 0.88f, top + c.headH * 0.44f)
        cubicTo(cx + hw * 0.96f, top + c.headH * 0.30f, cx + hw * 0.82f, top + c.headH * 0.02f, cx - hw * 0.08f, top)
        close()
    }
    drawPath(
        profileHead,
        brush = Brush.radialGradient(
            colors = listOf(tone.rimLight, tone.skinLight, tone.skinMid, tone.skinShadow),
            center = Offset(cx + hw * 0.28f, top + c.headH * 0.40f),
            radius = c.headH * 0.74f
        )
    )
    drawPath(profileHead, color = tone.skinDeep.copy(alpha = 0.24f), style = Stroke(1.0f))

    // Delicate profile ear
    drawOval(
        color = tone.skinMid,
        topLeft = Offset(cx - hw * 0.32f, top + c.headH * 0.45f),
        size = Size(hw * 0.36f, c.headH * 0.22f)
    )
    drawOval(
        color = tone.skinShadow.copy(alpha = 0.45f),
        topLeft = Offset(cx - hw * 0.26f, top + c.headH * 0.49f),
        size = Size(hw * 0.18f, c.headH * 0.12f)
    )

    // Layered profile hair mass + glossy highlight + chignon bun for female
    val hairProfile = Path().apply {
        moveTo(cx + hw * 0.56f, top + c.headH * 0.16f)
        cubicTo(cx + hw * 0.26f, top - 6f * s, cx - hw * 1.14f, top - 4f * s, cx - hw * 1.18f, top + c.headH * 0.46f)
        cubicTo(cx - hw * 1.12f, top + c.headH * 0.72f, cx - hw * 0.72f, top + c.headH * 0.78f, cx - hw * 0.36f, top + c.headH * 0.66f)
        cubicTo(cx - hw * 0.24f, top + c.headH * 0.46f, cx - hw * 0.08f, top + c.headH * 0.30f, cx + hw * 0.56f, top + c.headH * 0.16f)
        close()
    }
    drawPath(hairProfile, color = tone.hairColor)
    if (!isMale) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(tone.hairColor, Color(0xFF1A120E).copy(alpha = 0.85f)),
                center = Offset(cx - hw * 1.24f, top + c.headH * 0.30f),
                radius = c.headW * 0.36f
            ),
            topLeft = Offset(cx - hw * 1.56f, top + c.headH * 0.12f),
            size = Size(c.headW * 0.58f, c.headW * 0.52f)
        )
    }
    drawArc(
        color = Color.White.copy(alpha = 0.16f),
        startAngle = 195f,
        sweepAngle = 95f,
        useCenter = false,
        topLeft = Offset(cx - hw * 0.96f, top + 2f * s),
        size = Size(hw * 1.32f, c.headH * 0.30f),
        style = Stroke(2.2f * s, cap = StrokeCap.Round)
    )

    // 7. Side Tape Guides
    if (showTapeGuides) {
        drawTapeLineAndBadge((chestFront + backUpper) / 2f, ((chestFront - backUpper) / 2f) + 6f * s, c.chestY, 3f * s, "Göğüs", fmtCm(chestCm), true, Color(0xFF2F5D50), w)
        drawTapeLineAndBadge((bellyFront + backWaist) / 2f, ((bellyFront - backWaist) / 2f) + 4f * s, c.waistY, 3f * s, "Bel", fmtCm(waistCm), false, Color(0xFFC46447), w)
        drawTapeLineAndBadge((hipFront + gluteBack) / 2f, ((hipFront - gluteBack) / 2f) + 5f * s, c.hipY, 4f * s, "Kalça", fmtCm(hipCm), true, Color(0xFF8C4E69), w)
    }
}
