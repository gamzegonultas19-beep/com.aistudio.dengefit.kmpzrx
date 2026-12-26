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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Translucent X-ray skeletal architecture: cranium rim, cervical/thoracic/lumbar spine,
 * clavicles, sternum, 7 curved rib pairs, iliac pelvic crest, and long bone axes.
 */
fun DrawScope.drawSkeletalUnderlay(
    cx: Float,
    b: AnatomyBodyScale,
    alpha: Float
) {
    val boneBase = Color(0xFFD2EBE5).copy(alpha = alpha)
    val boneHighlight = Color(0xFFFFFFFF).copy(alpha = alpha * 0.72f)
    val torsoSpan = b.crotchY - b.shoulderY
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)

    // Spine column (subtle segmented vertebrae from neck to sacrum)
    val spineTop = b.chinY - 2f * s
    val spineBot = b.hipY + torsoSpan * 0.06f
    val vertebrae = 17
    for (i in 0 until vertebrae) {
        val t = i.toFloat() / (vertebrae - 1)
        val vy = spineTop + (spineBot - spineTop) * t
        val vw = (if (t < 0.25f) 9f else if (t < 0.65f) 11.5f else 13.5f) * s
        val vh = ((spineBot - spineTop) / vertebrae) * 0.60f
        drawRoundRect(
            color = boneBase.copy(alpha = alpha * (0.45f + 0.25f * t)),
            topLeft = Offset(cx - vw / 2f, vy - vh / 2f),
            size = Size(vw, vh),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * s, 3f * s)
        )
    }

    // Clavicles (collarbones) curving outward to acromion
    for (dir in listOf(-1f, 1f)) {
        val clav = Path().apply {
            moveTo(cx + dir * 4f * s, b.shoulderY + torsoSpan * 0.03f)
            cubicTo(
                cx + dir * b.shoulderHalfW * 0.32f, b.shoulderY - torsoSpan * 0.025f,
                cx + dir * b.shoulderHalfW * 0.64f, b.shoulderY + torsoSpan * 0.015f,
                cx + dir * b.shoulderHalfW * 0.80f, b.shoulderY + torsoSpan * 0.055f
            )
        }
        drawPath(clav, color = boneHighlight, style = Stroke(width = 3.2f * s, cap = StrokeCap.Round))
    }

    // Sternum manubrium & body
    val sternum = Path().apply {
        moveTo(cx - 5.5f * s, b.shoulderY + torsoSpan * 0.04f)
        lineTo(cx + 5.5f * s, b.shoulderY + torsoSpan * 0.04f)
        lineTo(cx + 4.2f * s, b.chestY + torsoSpan * 0.07f)
        lineTo(cx, b.chestY + torsoSpan * 0.12f)
        lineTo(cx - 4.2f * s, b.chestY + torsoSpan * 0.07f)
        close()
    }
    drawPath(sternum, color = boneBase.copy(alpha = alpha * 0.65f))
    drawPath(sternum, color = boneHighlight.copy(alpha = alpha * 0.5f), style = Stroke(1.0f * s))

    // 7 curved anatomical rib pairs wrapping the thorax
    val ribStartY = b.shoulderY + torsoSpan * 0.06f
    val ribEndY = b.underBustY + torsoSpan * 0.14f
    for (i in 0..6) {
        val t = i / 6f
        val ry = ribStartY + (ribEndY - ribStartY) * t
        val archW = b.chestHalfW * (0.70f + sin(t * PI.toFloat() * 0.85f) * 0.23f - t * 0.07f)
        val drop = (10f + t * 14f) * s
        for (dir in listOf(-1f, 1f)) {
            val rib = Path().apply {
                moveTo(cx + dir * 4.5f * s, ry - drop * 0.18f)
                cubicTo(
                    cx + dir * archW * 0.56f, ry - drop * 0.42f,
                    cx + dir * archW * 1.04f, ry + drop * 0.10f,
                    cx + dir * archW * 0.90f, ry + drop * 0.72f
                )
            }
            drawPath(
                rib,
                color = boneBase.copy(alpha = alpha * (0.52f - t * 0.05f)),
                style = Stroke(width = 2.6f * s, cap = StrokeCap.Round)
            )
            // Front costal cartilage link on upper 5 ribs
            if (i <= 4) {
                drawLine(
                    color = boneHighlight.copy(alpha = alpha * 0.28f),
                    start = Offset(cx + dir * 4.5f * s, ry + drop * 0.05f),
                    end = Offset(cx + dir * archW * 0.52f, ry + drop * 0.58f),
                    strokeWidth = 1.6f * s,
                    cap = StrokeCap.Round
                )
            }
        }
    }

    // Pelvic iliac wings & pubic arch
    val pelvisTop = b.hipY - torsoSpan * 0.10f
    val pelvisBot = b.crotchY - torsoSpan * 0.02f
    for (dir in listOf(-1f, 1f)) {
        val wing = Path().apply {
            moveTo(cx + dir * 5f * s, pelvisTop + 12f * s)
            cubicTo(
                cx + dir * b.hipHalfW * 0.62f, pelvisTop - 10f * s,
                cx + dir * b.hipHalfW * 0.80f, b.hipY - 4f * s,
                cx + dir * b.hipHalfW * 0.48f, pelvisBot
            )
            cubicTo(
                cx + dir * b.hipHalfW * 0.22f, pelvisBot + 6f * s,
                cx + dir * 6f * s, pelvisBot - 6f * s,
                cx + dir * 5f * s, pelvisTop + 12f * s
            )
            close()
        }
        drawPath(wing, color = boneBase.copy(alpha = alpha * 0.22f))
        drawPath(wing, color = boneBase.copy(alpha = alpha * 0.65f), style = Stroke(2.2f * s, join = StrokeJoin.Round))
    }

    // Subtle leg femur & tibia bone shafts + humerus shafts
    val legMidX = b.hipHalfW * 0.49f
    for (dir in listOf(-1f, 1f)) {
        val hipJoint = Offset(cx + dir * b.hipHalfW * 0.50f, b.hipY + torsoSpan * 0.03f)
        val kneeJoint = Offset(cx + dir * legMidX * 0.86f, b.kneeY)
        val ankleJoint = Offset(cx + dir * legMidX * 0.78f, b.ankleY)
        drawLine(
            color = boneBase.copy(alpha = alpha * 0.30f),
            start = hipJoint,
            end = kneeJoint,
            strokeWidth = 6.2f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = boneBase.copy(alpha = alpha * 0.24f),
            start = kneeJoint,
            end = ankleJoint,
            strokeWidth = 4.6f * s,
            cap = StrokeCap.Round
        )
        // Kneecap (patella)
        drawCircle(
            color = boneHighlight.copy(alpha = alpha * 0.32f),
            radius = 5.4f * s,
            center = kneeJoint
        )
        // Arm humerus & forearm bone axes
        val shJoint = Offset(cx + dir * (b.shoulderHalfW * 0.88f), b.shoulderY + torsoSpan * 0.08f)
        val elJoint = Offset(cx + dir * (b.shoulderHalfW * 1.07f), b.waistY - torsoSpan * 0.02f)
        val wrJoint = Offset(cx + dir * (b.hipHalfW * 1.24f), b.crotchY - torsoSpan * 0.02f)
        drawLine(
            color = boneBase.copy(alpha = alpha * 0.22f),
            start = shJoint,
            end = elJoint,
            strokeWidth = 4.2f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = boneBase.copy(alpha = alpha * 0.18f),
            start = elJoint,
            end = wrJoint,
            strokeWidth = 3.2f * s,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Brain cortex outline, pituitary/pineal circadian glow, and neck thyroid gland.
 */
fun DrawScope.drawBrainAndEndocrine(
    cx: Float,
    b: AnatomyBodyScale,
    cortisolPct: Int,
    melatoninPct: Int,
    kcalPerHour: Int,
    shimmer: Float,
    alpha: Float
) {
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)
    val brainCenterY = b.headTopY + b.headR * 0.82f
    val circadianColor = if (melatoninPct >= cortisolPct) Color(0xFFA792E8) else Color(0xFFF2BE5C)
    val brainPath = Path().apply {
        moveTo(cx, b.headTopY + b.headR * 0.24f)
        cubicTo(
            cx + b.headR * 0.72f, b.headTopY + b.headR * 0.22f,
            cx + b.headR * 0.80f, brainCenterY + b.headR * 0.18f,
            cx + b.headR * 0.42f, brainCenterY + b.headR * 0.36f
        )
        cubicTo(
            cx + b.headR * 0.22f, brainCenterY + b.headR * 0.44f,
            cx, brainCenterY + b.headR * 0.38f,
            cx, brainCenterY + b.headR * 0.38f
        )
        cubicTo(
            cx - b.headR * 0.22f, brainCenterY + b.headR * 0.44f,
            cx - b.headR * 0.42f, brainCenterY + b.headR * 0.36f,
            cx - b.headR * 0.80f, brainCenterY + b.headR * 0.18f
        )
        cubicTo(
            cx - b.headR * 0.72f, b.headTopY + b.headR * 0.22f,
            cx, b.headTopY + b.headR * 0.24f,
            cx, b.headTopY + b.headR * 0.24f
        )
        close()
    }
    // Soft endocrine aura inside cranium
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(circadianColor.copy(alpha = 0.48f * alpha * shimmer), Color.Transparent),
            center = Offset(cx, brainCenterY),
            radius = b.headR * 0.92f
        ),
        radius = b.headR * 0.92f,
        center = Offset(cx, brainCenterY)
    )
    drawPath(
        brainPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF9AC2CF).copy(alpha = 0.28f * alpha),
                circadianColor.copy(alpha = 0.22f * alpha)
            ),
            startY = b.headTopY + b.headR * 0.22f,
            endY = brainCenterY + b.headR * 0.42f
        )
    )
    drawPath(brainPath, color = Color(0xFFDCEEEB).copy(alpha = 0.48f * alpha), style = Stroke(1.3f * s))
    // Hemispheric fissure & subtle cortical gyri curves
    drawLine(
        color = Color(0xFFDCEEEB).copy(alpha = 0.34f * alpha),
        start = Offset(cx, b.headTopY + b.headR * 0.28f),
        end = Offset(cx, brainCenterY + b.headR * 0.32f),
        strokeWidth = 1.1f * s
    )
    for (dir in listOf(-1f, 1f)) {
        val gyrus1 = Path().apply {
            moveTo(cx + dir * b.headR * 0.14f, brainCenterY - b.headR * 0.26f)
            cubicTo(
                cx + dir * b.headR * 0.48f, brainCenterY - b.headR * 0.24f,
                cx + dir * b.headR * 0.56f, brainCenterY - b.headR * 0.04f,
                cx + dir * b.headR * 0.26f, brainCenterY + b.headR * 0.02f
            )
        }
        val gyrus2 = Path().apply {
            moveTo(cx + dir * b.headR * 0.18f, brainCenterY + b.headR * 0.10f)
            cubicTo(
                cx + dir * b.headR * 0.52f, brainCenterY + b.headR * 0.08f,
                cx + dir * b.headR * 0.54f, brainCenterY + b.headR * 0.24f,
                cx + dir * b.headR * 0.20f, brainCenterY + b.headR * 0.26f
            )
        }
        drawPath(gyrus1, color = circadianColor.copy(alpha = 0.48f * alpha), style = Stroke(1.2f * s, cap = StrokeCap.Round))
        drawPath(gyrus2, color = circadianColor.copy(alpha = 0.38f * alpha), style = Stroke(1.1f * s, cap = StrokeCap.Round))
    }
    // Pineal / Pituitary luminous node
    drawCircle(
        color = circadianColor.copy(alpha = 0.92f * alpha),
        radius = 3.2f * s,
        center = Offset(cx, brainCenterY + b.headR * 0.14f)
    )

    // Thyroid butterfly gland on lower neck
    val thyroidY = b.chinY + (b.shoulderY - b.chinY) * 0.58f
    val thyGlow = ((kcalPerHour - 55f) / 140f).coerceIn(0.2f, 1f)
    val thyColor = Color(0xFF5FC4E8)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(thyColor.copy(alpha = 0.42f * thyGlow * alpha * shimmer), Color.Transparent),
            center = Offset(cx, thyroidY),
            radius = 16f * s
        ),
        radius = 16f * s,
        center = Offset(cx, thyroidY)
    )
    for (dir in listOf(-1f, 1f)) {
        val lobe = Path().apply {
            moveTo(cx, thyroidY + 1f * s)
            cubicTo(
                cx + dir * 4f * s, thyroidY - 8f * s,
                cx + dir * 10.5f * s, thyroidY - 3f * s,
                cx + dir * 8.5f * s, thyroidY + 6.5f * s
            )
            cubicTo(
                cx + dir * 6f * s, thyroidY + 10f * s,
                cx + dir * 2f * s, thyroidY + 5f * s,
                cx, thyroidY + 3.5f * s
            )
            close()
        }
        drawPath(lobe, color = thyColor.copy(alpha = (0.35f + thyGlow * 0.45f) * alpha))
        drawPath(lobe, color = Color(0xFFBDF0FF).copy(alpha = 0.72f * alpha), style = Stroke(0.9f * s))
    }
}

/**
 * Paired translucent lungs with trachea cartilage rings, bronchial tree, and breathing cycle.
 */
fun DrawScope.drawRealisticLungsAndTrachea(
    cx: Float,
    b: AnatomyBodyScale,
    breathPhase: Float,
    alpha: Float
) {
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)
    val torsoSpan = b.crotchY - b.shoulderY
    val expand = 1f + breathPhase * 0.045f

    // Trachea tube from neck down to carina
    val trachTop = b.chinY + (b.shoulderY - b.chinY) * 0.35f
    val carinaY = b.shoulderY + torsoSpan * 0.145f
    drawLine(
        color = Color(0xFF9AC5CE).copy(alpha = 0.55f * alpha),
        start = Offset(cx, trachTop),
        end = Offset(cx, carinaY),
        strokeWidth = 6.2f * s,
        cap = StrokeCap.Round
    )
    val ringCount = 8
    for (i in 0 until ringCount) {
        val ry = trachTop + (carinaY - trachTop) * (i / ringCount.toFloat())
        drawLine(
            color = Color(0xFFE4F7F4).copy(alpha = 0.60f * alpha),
            start = Offset(cx - 3.6f * s, ry),
            end = Offset(cx + 3.6f * s, ry),
            strokeWidth = 1.4f * s,
            cap = StrokeCap.Round
        )
    }

    val lungTopY = b.shoulderY + torsoSpan * 0.065f
    val lungBotY = b.underBustY + torsoSpan * 0.025f
    val maxLungW = b.chestHalfW * 0.78f * expand

    // Viewer-left lung = Anatomical Right (3 lobes, slightly fuller/shorter)
    val rightLung = Path().apply {
        moveTo(cx - 8f * s, lungTopY + 4f * s)
        cubicTo(
            cx - maxLungW * 0.45f, lungTopY - 8f * s,
            cx - maxLungW * 0.96f, lungTopY + torsoSpan * 0.08f,
            cx - maxLungW * 0.92f, lungBotY - torsoSpan * 0.05f
        )
        cubicTo(
            cx - maxLungW * 0.88f, lungBotY + torsoSpan * 0.03f,
            cx - maxLungW * 0.25f, lungBotY - 2f * s,
            cx - 7f * s, lungBotY - torsoSpan * 0.04f
        )
        cubicTo(
            cx - 5f * s, (lungTopY + lungBotY) * 0.52f,
            cx - 6f * s, lungTopY + torsoSpan * 0.08f,
            cx - 8f * s, lungTopY + 4f * s
        )
        close()
    }
    // Viewer-right lung = Anatomical Left (cardiac notch carved around heart!)
    val leftLung = Path().apply {
        moveTo(cx + 8f * s, lungTopY + 4f * s)
        cubicTo(
            cx + maxLungW * 0.45f, lungTopY - 8f * s,
            cx + maxLungW * 0.96f, lungTopY + torsoSpan * 0.08f,
            cx + maxLungW * 0.92f, lungBotY - torsoSpan * 0.04f
        )
        cubicTo(
            cx + maxLungW * 0.88f, lungBotY + torsoSpan * 0.035f,
            cx + maxLungW * 0.36f, lungBotY + torsoSpan * 0.01f,
            cx + 22f * s, lungBotY - torsoSpan * 0.05f
        )
        // Cardiac notch curve hugging heart apex
        cubicTo(
            cx + 28f * s, b.chestY + torsoSpan * 0.05f,
            cx + 20f * s, b.chestY - torsoSpan * 0.03f,
            cx + 8f * s, lungTopY + torsoSpan * 0.09f
        )
        close()
    }

    val lungFill = Brush.radialGradient(
        colors = listOf(
            Color(0xFF77BBD1).copy(alpha = 0.36f * alpha),
            Color(0xFF3E6F82).copy(alpha = 0.24f * alpha),
            Color(0xFF23424E).copy(alpha = 0.14f * alpha)
        ),
        center = Offset(cx, (lungTopY + lungBotY) * 0.5f),
        radius = maxLungW * 1.1f
    )
    drawPath(rightLung, brush = lungFill)
    drawPath(leftLung, brush = lungFill)

    // Delicate bronchial tree branching inside lungs
    val bronchusColor = Color(0xFFB3E8F2).copy(alpha = 0.36f * alpha)
    for (dir in listOf(-1f, 1f)) {
        val bxEnd = cx + dir * maxLungW * 0.42f
        val byEnd = lungTopY + (lungBotY - lungTopY) * 0.54f
        drawLine(
            color = bronchusColor,
            start = Offset(cx, carinaY),
            end = Offset(bxEnd, byEnd),
            strokeWidth = 2.4f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = bronchusColor,
            start = Offset(cx + dir * maxLungW * 0.24f, carinaY + 12f * s),
            end = Offset(cx + dir * maxLungW * 0.62f, lungTopY + (lungBotY - lungTopY) * 0.35f),
            strokeWidth = 1.4f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = bronchusColor,
            start = Offset(bxEnd, byEnd),
            end = Offset(cx + dir * maxLungW * 0.66f, lungBotY - torsoSpan * 0.09f),
            strokeWidth = 1.4f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = bronchusColor,
            start = Offset(bxEnd, byEnd),
            end = Offset(cx + dir * maxLungW * 0.32f, lungBotY - torsoSpan * 0.08f),
            strokeWidth = 1.2f * s,
            cap = StrokeCap.Round
        )
    }

    // Subtle lobe fissure lines
    drawLine(
        color = Color(0xFFBCEAF5).copy(alpha = 0.25f * alpha),
        start = Offset(cx - maxLungW * 0.88f, lungTopY + (lungBotY - lungTopY) * 0.48f),
        end = Offset(cx - 10f * s, lungTopY + (lungBotY - lungTopY) * 0.62f),
        strokeWidth = 1.0f * s
    )
    drawPath(rightLung, color = Color(0xFF9BE1F0).copy(alpha = 0.52f * alpha), style = Stroke(1.3f * s))
    drawPath(leftLung, color = Color(0xFF9BE1F0).copy(alpha = 0.52f * alpha), style = Stroke(1.3f * s))
}

/**
 * Full arterial (crimson) and venous (teal-blue) branching vascular tree plus
 * live flowing nutrient/glucose/ketone tracer particles synchronized to metabolism state.
 */
fun DrawScope.drawVascularSystem(
    cx: Float,
    b: AnatomyBodyScale,
    flowPhase: Float,
    glucoseRatio: Float,
    ketoneRatio: Float,
    digestionRatio: Float,
    alpha: Float
) {
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)
    val torsoSpan = b.crotchY - b.shoulderY
    val heartPos = Offset(cx + b.chestHalfW * 0.14f, b.chestY - torsoSpan * 0.015f)
    val aortaColor = Color(0xFFE9625D).copy(alpha = 0.54f * alpha)
    val veinColor = Color(0xFF4CA4D4).copy(alpha = 0.44f * alpha)
    val portalColor = Color(0xFF54C9A4).copy(alpha = (0.35f + digestionRatio * 0.50f) * alpha)

    // Venous: Superior & Inferior Vena Cava
    drawLine(veinColor, Offset(cx - 5f * s, b.chinY + 8f * s), Offset(cx - 5f * s, heartPos.y - 6f * s), strokeWidth = 3.2f * s, cap = StrokeCap.Round)
    drawLine(veinColor, Offset(cx - 4f * s, heartPos.y + 8f * s), Offset(cx - 4f * s, b.hipY - 4f * s), strokeWidth = 3.6f * s, cap = StrokeCap.Round)

    // Arterial: Descending Abdominal Aorta
    drawLine(aortaColor, Offset(cx + 3f * s, heartPos.y - 12f * s), Offset(cx + 3f * s, b.hipY - 4f * s), strokeWidth = 4.0f * s, cap = StrokeCap.Round)

    // Carotid arteries & jugular veins up into the brain
    for (dir in listOf(-1f, 1f)) {
        drawLine(
            if (dir > 0) aortaColor else veinColor,
            Offset(cx + dir * 6f * s, b.shoulderY + torsoSpan * 0.04f),
            Offset(cx + dir * 7f * s, b.headTopY + b.headR * 1.15f),
            strokeWidth = 2.0f * s,
            cap = StrokeCap.Round
        )
    }

    // Hepatic Portal Vein carrying absorbed nutrients from intestines directly to Liver!
    val portalPath = Path().apply {
        moveTo(cx + 4f * s, b.waistY + torsoSpan * 0.14f)
        cubicTo(
            cx - 4f * s, b.waistY + torsoSpan * 0.02f,
            cx - b.chestHalfW * 0.18f, b.underBustY + torsoSpan * 0.16f,
            cx - b.chestHalfW * 0.34f, b.underBustY + torsoSpan * 0.08f
        )
    }
    drawPath(portalPath, color = portalColor, style = Stroke(width = (2.4f + digestionRatio * 1.6f) * s, cap = StrokeCap.Round))

    // Renal vessels feeding both kidneys
    val kidneyY = b.waistY + torsoSpan * 0.01f
    for (dir in listOf(-1f, 1f)) {
        drawLine(
            aortaColor,
            Offset(cx + 2f * s, kidneyY + (if (dir < 0) 4f * s else 0f)),
            Offset(cx + dir * b.waistHalfW * 0.46f, kidneyY + (if (dir < 0) 5f * s else 0f)),
            strokeWidth = 2.0f * s,
            cap = StrokeCap.Round
        )
    }

    // Arms: Subclavian -> Brachial -> Radial arteries/veins
    for (dir in listOf(-1f, 1f)) {
        val shPt = Offset(cx + dir * (b.shoulderHalfW * 0.80f), b.shoulderY + torsoSpan * 0.07f)
        val elPt = Offset(cx + dir * (b.shoulderHalfW * 1.06f), b.waistY - torsoSpan * 0.01f)
        val wrPt = Offset(cx + dir * (b.hipHalfW * 1.24f), b.crotchY - torsoSpan * 0.02f)

        val armArtery = Path().apply {
            moveTo(cx + dir * 4f * s, b.shoulderY + torsoSpan * 0.05f)
            quadraticTo(cx + dir * b.shoulderHalfW * 0.48f, b.shoulderY + torsoSpan * 0.01f, shPt.x, shPt.y)
            lineTo(elPt.x, elPt.y)
            lineTo(wrPt.x, wrPt.y)
        }
        drawPath(armArtery, color = aortaColor.copy(alpha = 0.36f * alpha), style = Stroke(1.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(
            Path().apply {
                moveTo(cx + dir * 4f * s, b.shoulderY + torsoSpan * 0.06f)
                quadraticTo(cx + dir * b.shoulderHalfW * 0.46f, b.shoulderY + torsoSpan * 0.03f, shPt.x - dir * 3f * s, shPt.y + 2f * s)
                lineTo(elPt.x - dir * 2.5f * s, elPt.y + 2f * s)
                lineTo(wrPt.x - dir * 2f * s, wrPt.y)
            },
            color = veinColor.copy(alpha = 0.28f * alpha),
            style = Stroke(1.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Legs: Common Iliac -> Femoral -> Tibial arteries/veins
    val legMidX = b.hipHalfW * 0.49f
    for (dir in listOf(-1f, 1f)) {
        val femTop = Offset(cx + dir * b.hipHalfW * 0.44f, b.hipY + torsoSpan * 0.07f)
        val kneePt = Offset(cx + dir * legMidX * 0.84f, b.kneeY)
        val anklePt = Offset(cx + dir * legMidX * 0.76f, b.ankleY)
        val legArt = Path().apply {
            moveTo(cx + 3f * s, b.hipY - 4f * s)
            lineTo(femTop.x, femTop.y)
            lineTo(kneePt.x, kneePt.y)
            lineTo(anklePt.x, anklePt.y)
        }
        drawPath(legArt, color = aortaColor.copy(alpha = 0.38f * alpha), style = Stroke(2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val legVein = Path().apply {
            moveTo(cx - 4f * s, b.hipY - 4f * s)
            lineTo(femTop.x - dir * 4f * s, femTop.y + 2f * s)
            lineTo(kneePt.x - dir * 3.5f * s, kneePt.y)
            lineTo(anklePt.x - dir * 2.5f * s, anklePt.y)
        }
        drawPath(legVein, color = veinColor.copy(alpha = 0.28f * alpha), style = Stroke(1.7f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // Flowing Metabolic Bloodstream Tracer Particles (Amber Glucose / Emerald Ketones / Coral RBCs)
    val particleColor = when {
        ketoneRatio >= 0.42f -> Color(0xFF5AF0BE)
        glucoseRatio >= 0.45f -> Color(0xFFFFCF6E)
        else -> Color(0xFFFF8C80)
    }
    val tracerCount = 6
    for (i in 0 until tracerCount) {
        val t = (flowPhase + i.toFloat() / tracerCount) % 1f
        // Down aorta into legs
        val py = heartPos.y + (b.ankleY - heartPos.y) * t
        val px = if (py < b.hipY) {
            cx + 3f * s
        } else {
            val legT = (py - b.hipY) / (b.ankleY - b.hipY)
            val dir = if (i % 2 == 0) 1f else -1f
            cx + dir * (b.hipHalfW * 0.42f) * (1f - legT * 0.14f)
        }
        drawCircle(
            color = particleColor.copy(alpha = 0.85f * alpha),
            radius = 2.6f * s,
            center = Offset(px, py)
        )
        // Return venous pulse upward
        val vpY = b.ankleY - (b.ankleY - heartPos.y) * t
        val vpX = if (vpY < b.hipY) {
            cx - 4f * s
        } else {
            val legT = (vpY - b.hipY) / (b.ankleY - b.hipY)
            val dir = if (i % 2 == 0) -1f else 1f
            cx + dir * (b.hipHalfW * 0.36f) * (1f - legT * 0.14f)
        }
        drawCircle(
            color = Color(0xFF7AD2FF).copy(alpha = 0.58f * alpha),
            radius = 1.9f * s,
            center = Offset(vpX, vpY)
        )
    }
    // Portal vein nutrient sparkles when actively digesting
    if (digestionRatio > 0.12f) {
        for (i in 0..2) {
            val pt = (flowPhase * 1.4f + i / 3f) % 1f
            val sx = (cx + 4f * s) + (cx - b.chestHalfW * 0.34f - (cx + 4f * s)) * pt
            val sy = (b.waistY + torsoSpan * 0.14f) + (b.underBustY + torsoSpan * 0.08f - (b.waistY + torsoSpan * 0.14f)) * pt
            drawCircle(
                color = Color(0xFFFFC56B).copy(alpha = digestionRatio * 0.90f * alpha),
                radius = 2.8f * s,
                center = Offset(sx, sy)
            )
        }
    }
}

/**
 * Anatomically tilted dual-chamber beating heart with aortic arch, pulmonary trunk,
 * coronary surface vessels, specular highlight, and double-beat aura.
 */
fun DrawScope.drawRealisticHeart(
    cx: Float,
    b: AnatomyBodyScale,
    heartbeatScale: Float,
    alpha: Float
) {
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)
    val torsoSpan = b.crotchY - b.shoulderY
    val hc = Offset(cx + b.chestHalfW * 0.15f, b.chestY - torsoSpan * 0.01f)
    val r = 15.5f * s * heartbeatScale

    // Ambient cardiac pulse glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF6E61).copy(alpha = 0.58f * alpha), Color.Transparent),
            center = hc,
            radius = r * 2.5f
        ),
        radius = r * 2.5f,
        center = hc
    )

    // Aortic Arch loop above heart
    val arch = Path().apply {
        moveTo(hc.x - r * 0.10f, hc.y - r * 0.58f)
        cubicTo(
            hc.x - r * 0.12f, hc.y - r * 1.48f,
            hc.x + r * 0.52f, hc.y - r * 1.45f,
            hc.x + r * 0.36f, hc.y - r * 0.62f
        )
    }
    drawPath(arch, color = Color(0xFFDF524F).copy(alpha = 0.90f * alpha), style = Stroke(width = 4.6f * s, cap = StrokeCap.Round))

    // Pulmonary trunk crossing diagonally
    drawLine(
        color = Color(0xFF5386B5).copy(alpha = 0.78f * alpha),
        start = Offset(hc.x - r * 0.25f, hc.y - r * 0.22f),
        end = Offset(hc.x + r * 0.36f, hc.y - r * 0.85f),
        strokeWidth = 3.8f * s,
        cap = StrokeCap.Round
    )

    // Anatomical tilted heart mass (apex pointing slightly viewer-right = anatomical left!)
    val heartPath = Path().apply {
        moveTo(hc.x - r * 0.15f, hc.y - r * 0.72f)
        cubicTo(
            hc.x - r * 0.96f, hc.y - r * 0.68f,
            hc.x - r * 0.94f, hc.y + r * 0.26f,
            hc.x - r * 0.22f, hc.y + r * 0.78f
        )
        // Apex
        cubicTo(
            hc.x + r * 0.28f, hc.y + r * 1.08f,
            hc.x + r * 0.68f, hc.y + r * 1.12f,
            hc.x + r * 0.82f, hc.y + r * 0.72f
        )
        cubicTo(
            hc.x + r * 1.02f, hc.y + r * 0.14f,
            hc.x + r * 0.82f, hc.y - r * 0.64f,
            hc.x + r * 0.24f, hc.y - r * 0.68f
        )
        close()
    }
    drawPath(
        heartPath,
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFF8C7D).copy(alpha = 0.96f * alpha),
                Color(0xFFD93F3C).copy(alpha = 0.94f * alpha),
                Color(0xFF7D1B22).copy(alpha = 0.94f * alpha)
            ),
            center = Offset(hc.x - r * 0.22f, hc.y - r * 0.20f),
            radius = r * 1.55f
        )
    )
    // Coronary arteries running down ventricular groove
    val coronary = Path().apply {
        moveTo(hc.x + r * 0.05f, hc.y - r * 0.42f)
        cubicTo(
            hc.x + r * 0.12f, hc.y + r * 0.08f,
            hc.x + r * 0.34f, hc.y + r * 0.36f,
            hc.x + r * 0.54f, hc.y + r * 0.82f
        )
    }
    drawPath(coronary, color = Color(0xFFFFB2A8).copy(alpha = 0.65f * alpha), style = Stroke(1.3f * s, cap = StrokeCap.Round))
    drawLine(
        color = Color(0xFFFFB2A8).copy(alpha = 0.48f * alpha),
        start = Offset(hc.x + r * 0.16f, hc.y + r * 0.06f),
        end = Offset(hc.x - r * 0.38f, hc.y + r * 0.30f),
        strokeWidth = 1.1f * s,
        cap = StrokeCap.Round
    )
    // Wet specular highlight
    drawOval(
        color = Color.White.copy(alpha = 0.32f * alpha),
        topLeft = Offset(hc.x - r * 0.54f, hc.y - r * 0.46f),
        size = Size(r * 0.42f, r * 0.22f)
    )
    drawPath(heartPath, color = Color(0xFFFFB5AC).copy(alpha = 0.72f * alpha), style = Stroke(1.2f * s))
}

/**
 * Retroperitoneal bean-shaped paired kidneys with golden adrenal glands (cortisol glow).
 */
fun DrawScope.drawRealisticKidneys(
    cx: Float,
    b: AnatomyBodyScale,
    cortisolPct: Int,
    shimmer: Float,
    alpha: Float
) {
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)
    val torsoSpan = b.crotchY - b.shoulderY
    val baseY = b.waistY + torsoSpan * 0.01f
    val adrenGlow = (cortisolPct / 100f).coerceIn(0.15f, 1f)

    for (dir in listOf(-1f, 1f)) {
        // Right kidney (viewer-left) sits slightly lower under the liver!
        val ky = baseY + (if (dir < 0) 6f * s else 0f)
        val kx = cx + dir * b.waistHalfW * 0.48f
        val kw = 11.5f * s
        val kh = 18f * s

        val kidney = Path().apply {
            moveTo(kx - dir * kw * 0.35f, ky - kh * 0.45f)
            cubicTo(
                kx + dir * kw * 0.95f, ky - kh * 0.65f,
                kx + dir * kw * 1.12f, ky + kh * 0.62f,
                kx - dir * kw * 0.30f, ky + kh * 0.48f
            )
            // Hilum indentation facing spine
            cubicTo(
                kx - dir * kw * 0.85f, ky + kh * 0.16f,
                kx - dir * kw * 0.80f, ky - kh * 0.20f,
                kx - dir * kw * 0.35f, ky - kh * 0.45f
            )
            close()
        }
        drawPath(
            kidney,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFC26C56).copy(alpha = 0.72f * alpha), Color(0xFF6B2E26).copy(alpha = 0.72f * alpha)),
                center = Offset(kx + dir * 2f * s, ky - 2f * s),
                radius = kh * 0.9f
            )
        )
        drawPath(kidney, color = Color(0xFFEBA58C).copy(alpha = 0.55f * alpha), style = Stroke(1.1f * s))

        // Adrenal cap atop kidney glowing with Cortisol
        val adPos = Offset(kx - dir * 1f * s, ky - kh * 0.58f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF7C95C).copy(alpha = 0.55f * adrenGlow * shimmer * alpha), Color.Transparent),
                center = adPos,
                radius = 12f * s
            ),
            radius = 12f * s,
            center = adPos
        )
        drawOval(
            color = Color(0xFFF0BE52).copy(alpha = (0.45f + adrenGlow * 0.5f) * alpha),
            topLeft = Offset(adPos.x - 5.5f * s, adPos.y - 3.2f * s),
            size = Size(11f * s, 6.4f * s)
        )
    }
}

/**
 * Wedge-shaped two-lobed liver with gallbladder, falciform ligament, and
 * animated wavy liquid glycogen reservoir fill.
 */
fun DrawScope.drawRealisticLiver(
    cx: Float,
    b: AnatomyBodyScale,
    liverGlyc: Float,
    wavePhase: Float,
    alpha: Float
) {
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)
    val torsoSpan = b.crotchY - b.shoulderY
    val topY = b.underBustY - torsoSpan * 0.01f
    val botY = b.underBustY + torsoSpan * 0.165f
    val leftEdge = cx - b.chestHalfW * 0.79f
    val rightEdge = cx + b.chestHalfW * 0.24f

    val liverPath = Path().apply {
        // Right lobe dome under diaphragm
        moveTo(leftEdge, topY + torsoSpan * 0.07f)
        cubicTo(
            leftEdge - 2f * s, topY - torsoSpan * 0.015f,
            cx - b.chestHalfW * 0.25f, topY - torsoSpan * 0.02f,
            cx - 4f * s, topY + torsoSpan * 0.015f
        )
        // Tapered left lobe crossing midline over stomach edge
        cubicTo(
            cx + b.chestHalfW * 0.12f, topY + torsoSpan * 0.03f,
            rightEdge, topY + torsoSpan * 0.045f,
            rightEdge - 4f * s, topY + torsoSpan * 0.068f
        )
        // Sloping inferior border
        cubicTo(
            cx + b.chestHalfW * 0.02f, topY + torsoSpan * 0.095f,
            cx - b.chestHalfW * 0.24f, botY + torsoSpan * 0.015f,
            leftEdge + 4f * s, botY - torsoSpan * 0.01f
        )
        cubicTo(
            leftEdge - 3f * s, botY - torsoSpan * 0.03f,
            leftEdge - 2f * s, topY + torsoSpan * 0.11f,
            leftEdge, topY + torsoSpan * 0.07f
        )
        close()
    }

    // Deep organic parenchymal base
    drawPath(
        liverPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF3E292A).copy(alpha = 0.88f * alpha), Color(0xFF211A1D).copy(alpha = 0.90f * alpha)),
            startY = topY,
            endY = botY
        )
    )
    // Live wavy glycogen fluid level clipped cleanly inside lobes
    clipPath(liverPath) {
        val fillY = botY - (botY - topY) * liverGlyc.coerceIn(0.12f, 0.96f)
        val fluidPath = Path().apply {
            moveTo(leftEdge - 8f * s, botY + 8f * s)
            lineTo(leftEdge - 8f * s, fillY)
            val steps = 12
            val spanW = (rightEdge + 8f * s) - (leftEdge - 8f * s)
            for (i in 0..steps) {
                val fx = (leftEdge - 8f * s) + spanW * (i.toFloat() / steps)
                val fy = fillY + sin(wavePhase * 2f * PI + i * 0.85).toFloat() * 2.6f * s
                lineTo(fx, fy)
            }
            lineTo(rightEdge + 8f * s, botY + 8f * s)
            close()
        }
        drawPath(
            fluidPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF6EF5C2).copy(alpha = 0.86f * alpha),
                    Color(0xFF29A87D).copy(alpha = 0.82f * alpha),
                    Color(0xFF155E48).copy(alpha = 0.88f * alpha)
                ),
                startY = fillY,
                endY = botY
            )
        )
        // Liquid meniscus shimmer line
        drawLine(
            color = Color(0xFFD2FFED).copy(alpha = 0.72f * alpha),
            start = Offset(leftEdge, fillY),
            end = Offset(rightEdge, fillY),
            strokeWidth = 1.6f * s
        )
    }

    // Falciform ligament separating right & left lobes
    drawLine(
        color = Color(0xFFBDF5DF).copy(alpha = 0.55f * alpha),
        start = Offset(cx - 5f * s, topY + torsoSpan * 0.01f),
        end = Offset(cx - 9f * s, botY - torsoSpan * 0.045f),
        strokeWidth = 1.6f * s,
        cap = StrokeCap.Round
    )
    // Wet anatomical rim light
    drawPath(liverPath, color = Color(0xFF8EF0C8).copy(alpha = 0.78f * alpha), style = Stroke(1.5f * s))

    // Translucent emerald-olive gallbladder peeking beneath right lobe
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF9EEB7A).copy(alpha = 0.85f * alpha), Color(0xFF397036).copy(alpha = 0.85f * alpha)),
            center = Offset(cx - b.chestHalfW * 0.36f, botY - 2f * s),
            radius = 9f * s
        ),
        topLeft = Offset(cx - b.chestHalfW * 0.44f, botY - 5f * s),
        size = Size(13f * s, 10f * s)
    )
}

/**
 * Esophagus + realistic J-shaped stomach with fundus dome, greater/lesser curves,
 * gastric rugae folds, and animated bubbling chyme digestion fill.
 */
fun DrawScope.drawRealisticStomachAndEsophagus(
    cx: Float,
    b: AnatomyBodyScale,
    digestion: Float,
    wavePhase: Float,
    alpha: Float
) {
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)
    val torsoSpan = b.crotchY - b.shoulderY
    val stTop = b.underBustY + torsoSpan * 0.02f
    val stBot = b.waistY + torsoSpan * 0.045f
    val leftX = cx + b.chestHalfW * 0.05f
    val rightX = cx + b.chestHalfW * 0.74f

    // Muscular esophagus tube slightly behind trachea
    drawLine(
        color = Color(0xFFE09F83).copy(alpha = 0.42f * alpha),
        start = Offset(cx + 5f * s, b.chestY - torsoSpan * 0.05f),
        end = Offset(cx + b.chestHalfW * 0.22f, stTop + 6f * s),
        strokeWidth = 5.4f * s,
        cap = StrokeCap.Round
    )

    val stomachPath = Path().apply {
        // Cardia & high Fundus dome
        moveTo(cx + b.chestHalfW * 0.20f, stTop + 4f * s)
        cubicTo(
            cx + b.chestHalfW * 0.40f, stTop - 10f * s,
            rightX + 4f * s, stTop + torsoSpan * 0.02f,
            rightX - 1f * s, stTop + torsoSpan * 0.085f
        )
        // Greater curvature sweeping down and around
        cubicTo(
            rightX - 4f * s, stBot + 8f * s,
            cx + b.chestHalfW * 0.16f, stBot + 14f * s,
            leftX, stBot - 2f * s
        )
        // Pyloric taper upward to duodenum
        cubicTo(
            leftX - 3f * s, stBot - 16f * s,
            cx + b.chestHalfW * 0.28f, stBot - 18f * s,
            cx + b.chestHalfW * 0.26f, stTop + torsoSpan * 0.06f
        )
        close()
    }

    drawPath(
        stomachPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF422A22).copy(alpha = 0.88f * alpha), Color(0xFF281915).copy(alpha = 0.90f * alpha)),
            startY = stTop,
            endY = stBot
        )
    )

    clipPath(stomachPath) {
        val level = digestion.coerceIn(0.10f, 0.96f)
        val fillY = stBot + 10f * s - ((stBot - stTop) + 18f * s) * level
        val chyme = Path().apply {
            moveTo(leftX - 8f * s, stBot + 20f * s)
            lineTo(leftX - 8f * s, fillY)
            for (i in 0..10) {
                val fx = leftX - 8f * s + (rightX - leftX + 22f * s) * (i / 10f)
                val fy = fillY + sin(wavePhase * 3f * PI + i * 0.9).toFloat() * (2.2f + level * 2.2f) * s
                lineTo(fx, fy)
            }
            lineTo(rightX + 14f * s, stBot + 20f * s)
            close()
        }
        drawPath(
            chyme,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFCA82).copy(alpha = 0.88f * alpha),
                    Color(0xFFE87843).copy(alpha = 0.85f * alpha),
                    Color(0xFF9C3E22).copy(alpha = 0.90f * alpha)
                ),
                startY = fillY,
                endY = stBot + 12f * s
            )
        )
        // Subtle enzymatic digestion bubbles
        if (digestion > 0.2f) {
            for (i in 0..3) {
                val bt = (wavePhase * 1.1f + i * 0.27f) % 1f
                val bx = leftX + (rightX - leftX) * (0.25f + i * 0.16f)
                val by = stBot + 4f * s - ((stBot - fillY) * bt)
                drawCircle(
                    color = Color(0xFFFFE9BA).copy(alpha = 0.55f * (1f - bt) * alpha),
                    radius = (1.6f + (i % 2) * 0.9f) * s,
                    center = Offset(bx, by)
                )
            }
        }
        // Subtle gastric mucosal rugae folds
        for (rIdx in 0..2) {
            val ry = stTop + (stBot - stTop) * (0.28f + rIdx * 0.22f)
            drawLine(
                color = Color(0xFFFFC599).copy(alpha = 0.20f * alpha),
                start = Offset(cx + b.chestHalfW * 0.28f, ry - 3f * s),
                end = Offset(rightX - 6f * s, ry + 5f * s),
                strokeWidth = 1.4f * s,
                cap = StrokeCap.Round
            )
        }
    }
    drawPath(stomachPath, color = Color(0xFFFFC68C).copy(alpha = 0.80f * alpha), style = Stroke(1.5f * s))
}

/**
 * Lobular tadpole-shaped pancreas nestled behind stomach with glowing Islets of Langerhans.
 */
fun DrawScope.drawRealisticPancreas(
    cx: Float,
    b: AnatomyBodyScale,
    insulinFrac: Float,
    shimmer: Float,
    alpha: Float
) {
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)
    val torsoSpan = b.crotchY - b.shoulderY
    val py = b.waistY - torsoSpan * 0.02f
    val headX = cx - b.waistHalfW * 0.18f
    val tailX = cx + b.waistHalfW * 0.62f

    if (insulinFrac > 0.06f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF2BC4E).copy(alpha = 0.58f * insulinFrac * shimmer * alpha), Color.Transparent),
                center = Offset(cx + 6f * s, py),
                radius = 38f * s
            ),
            radius = 38f * s,
            center = Offset(cx + 6f * s, py)
        )
    }

    val pancreas = Path().apply {
        moveTo(headX - 8f * s, py + 7f * s)
        cubicTo(
            headX - 10f * s, py - 8f * s,
            cx + 4f * s, py - 7f * s,
            tailX, py - 4f * s
        )
        cubicTo(
            tailX + 5f * s, py - 1f * s,
            tailX + 2f * s, py + 5f * s,
            cx + 4f * s, py + 7f * s
        )
        cubicTo(
            headX - 2f * s, py + 11f * s,
            headX - 8f * s, py + 10f * s,
            headX - 8f * s, py + 7f * s
        )
        close()
    }
    drawPath(
        pancreas,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFEBC065).copy(alpha = (0.50f + insulinFrac * 0.45f) * alpha),
                Color(0xFFC48B37).copy(alpha = (0.48f + insulinFrac * 0.40f) * alpha)
            ),
            startX = headX - 8f * s,
            endX = tailX
        )
    )
    // Islets of Langerhans glowing secretory dots
    for (i in 0..4) {
        val ix = headX + (tailX - headX) * (0.14f + i * 0.18f)
        val iy = py + sin(i * 1.9).toFloat() * 2.2f * s
        drawCircle(
            color = Color(0xFFFFEBA8).copy(alpha = (0.35f + insulinFrac * 0.65f * shimmer) * alpha),
            radius = (1.6f + insulinFrac * 1.4f) * s,
            center = Offset(ix, iy)
        )
    }
    drawPath(pancreas, color = Color(0xFFFFDE92).copy(alpha = 0.72f * alpha), style = Stroke(1.2f * s))
}

/**
 * Haustrated large intestine (colon frame) enclosing densely coiled small intestine loops
 * with peristaltic nutrient-absorption wave shimmer.
 */
fun DrawScope.drawRealisticIntestines(
    cx: Float,
    b: AnatomyBodyScale,
    digestion: Float,
    wavePhase: Float,
    alpha: Float
) {
    val s = (b.headR / 26f).coerceIn(0.6f, 1.8f)
    val torsoSpan = b.crotchY - b.shoulderY
    val topY = b.waistY + torsoSpan * 0.055f
    val botY = b.hipY + torsoSpan * 0.04f
    val halfW = b.waistHalfW * 0.78f

    // 1. Large Intestine (Colon frame: ascending -> transverse -> descending -> sigmoid)
    val colonPath = Path().apply {
        moveTo(cx - halfW * 0.88f, botY - 8f * s)
        lineTo(cx - halfW * 0.92f, topY + 10f * s)
        quadraticTo(cx - halfW * 0.90f, topY - 4f * s, cx - halfW * 0.62f, topY)
        quadraticTo(cx, topY + 12f * s, cx + halfW * 0.62f, topY - 2f * s)
        quadraticTo(cx + halfW * 0.92f, topY - 4f * s, cx + halfW * 0.90f, topY + 12f * s)
        lineTo(cx + halfW * 0.86f, botY - 10f * s)
        quadraticTo(cx + halfW * 0.78f, botY + 6f * s, cx + halfW * 0.25f, botY + 2f * s)
        quadraticTo(cx, botY + 1f * s, cx, botY + 18f * s)
    }
    drawPath(
        colonPath,
        color = Color(0xFF9E5A4C).copy(alpha = (0.45f + digestion * 0.30f) * alpha),
        style = Stroke(width = 13.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        colonPath,
        color = Color(0xFFEBA58F).copy(alpha = (0.28f + digestion * 0.25f) * alpha),
        style = Stroke(
            width = 11.5f * s,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * s, 6f * s), phase = 0f)
        )
    )

    // 2. Small Intestine Coils (smooth sinusoidal jejunum/ileum loops)
    val coilHalfW = halfW * 0.56f
    val coilPath = Path().apply {
        val rows = 5
        val dy = (botY - topY - 22f * s) / rows
        var y = topY + 15f * s
        moveTo(cx - coilHalfW * 0.6f, y)
        for (r in 0 until rows) {
            val dir = if (r % 2 == 0) 1f else -1f
            cubicTo(
                cx + dir * coilHalfW * 0.4f, y - 4f * s,
                cx + dir * coilHalfW * 1.08f, y + dy * 0.45f,
                cx + dir * coilHalfW * 0.82f, y + dy
            )
            y += dy
        }
    }
    val smallGutColor = Color(0xFFEB8965).copy(alpha = (0.38f + digestion * 0.50f) * alpha)
    drawPath(coilPath, color = smallGutColor, style = Stroke(width = 8.4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(coilPath, color = Color(0xFFFFD0B3).copy(alpha = (0.22f + digestion * 0.35f) * alpha), style = Stroke(width = 2.6f * s, cap = StrokeCap.Round))

    // Animated peristaltic nutrient-absorption wave pulse
    if (digestion > 0.14f) {
        val pulseT = (wavePhase * 0.9f) % 1f
        val py = (topY + 16f * s) + (botY - topY - 30f * s) * pulseT
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFCE78).copy(alpha = digestion * 0.65f * alpha), Color.Transparent),
                center = Offset(cx + sin(pulseT * 10f).toFloat() * coilHalfW * 0.5f, py),
                radius = 18f * s
            ),
            radius = 18f * s,
            center = Offset(cx + sin(pulseT * 10f).toFloat() * coilHalfW * 0.5f, py)
        )
    }
}
