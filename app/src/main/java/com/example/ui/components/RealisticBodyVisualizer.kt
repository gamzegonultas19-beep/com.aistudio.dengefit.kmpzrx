package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.domain.Gender
import com.example.ui.viewmodel.BodyDraft
import kotlin.math.roundToInt

enum class SilhouetteRenderStyle(val label: String) {
    MORPH_PHOTO("Fotoğraf (Esnek)"),
    SCULPT_3D("Dinamik 3D Model")
}

/**
 * Dual-mode interactive morphable body visualizer:
 * - MORPH_PHOTO: Real-time `drawBitmapMesh` warping of the photorealistic studio images
 *   (independent chest, waist, hip, thigh, arm & inseam deformation!) for female profiles.
 * - SCULPT_3D: Fully procedural 3D-lit anatomical model supporting both female & male,
 *   all 6 live measurement sliders, garment toggle, and exact profile geometry.
 */
@Composable
fun RealisticBodyVisualizer(
    measurements: BodyDraft,
    compareSnapshot: BodyDraft?,
    goalOverlay: BodyDraft?,
    gender: Gender,
    heightCm: Double,
    weightKg: Double = 64.0,
    tone: BodyTonePalette,
    outfitColor: BodyOutfitColor = BodyOutfitColor.SAGE,
    viewMode: BodyViewMode,
    renderStyle: SilhouetteRenderStyle = SilhouetteRenderStyle.MORPH_PHOTO,
    showTapeGuides: Boolean,
    showAthleticSuit: Boolean,
    onDragZoneDelta: ((BodyTouchZone, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sp = spring<Float>(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
    val chest by animateFloatAsState(measurements.chestCm.toFloat(), sp, label = "chest")
    val waist by animateFloatAsState(measurements.waistCm.toFloat(), sp, label = "waist")
    val hip by animateFloatAsState(measurements.hipCm.toFloat(), sp, label = "hip")
    val thigh by animateFloatAsState(measurements.thighCm.toFloat(), sp, label = "thigh")
    val arm by animateFloatAsState(measurements.armCm.toFloat(), sp, label = "arm")
    val inseam by animateFloatAsState(measurements.inseamCm.toFloat(), sp, label = "inseam")

    if (gender == Gender.FEMALE && renderStyle == SilhouetteRenderStyle.MORPH_PHOTO) {
        MorphableStudioPhotoCanvas(
            viewMode = viewMode,
            tone = tone,
            outfitColor = outfitColor,
            chestCm = chest,
            waistCm = waist,
            hipCm = hip,
            thighCm = thigh,
            armCm = arm,
            inseamCm = inseam,
            heightCm = heightCm.toFloat(),
            weightKg = weightKg.toFloat(),
            showTapeGuides = showTapeGuides,
            compareSnapshot = compareSnapshot,
            goalOverlay = goalOverlay,
            onDragZoneDelta = onDragZoneDelta,
            modifier = modifier
        )
        return
    }

    // Dynamic 3D Sculpted Anatomical Model (supports dramatic independent reshaping + Male/Female)
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val floorY = h * 0.895f
        drawStudioBackdropAndRuler(cx, w, h, floorY, heightCm.toFloat(), hip)
        if (viewMode == BodyViewMode.FRONT) {
            compareSnapshot?.let {
                drawFrontGhostOutline(cx, h, floorY, it.chestCm.toFloat(), it.waistCm.toFloat(), it.hipCm.toFloat(), it.thighCm.toFloat(), it.inseamCm.toFloat(), heightCm.toFloat(), gender, Color(0xFFC46447).copy(alpha = 0.72f), true)
            }
            goalOverlay?.let {
                drawFrontGhostOutline(cx, h, floorY, it.chestCm.toFloat(), it.waistCm.toFloat(), it.hipCm.toFloat(), it.thighCm.toFloat(), it.inseamCm.toFloat(), heightCm.toFloat(), gender, Color(0xFF2F5D50).copy(alpha = 0.76f), true)
            }
            drawRealisticFrontFigure(cx, w, h, floorY, chest, waist, hip, thigh, arm, inseam, heightCm.toFloat(), gender, tone, showAthleticSuit, showTapeGuides)
        } else {
            drawRealisticSideFigure(cx, w, h, floorY, chest, waist, hip, thigh, arm, inseam, heightCm.toFloat(), gender, tone, showAthleticSuit, showTapeGuides)
        }
    }
}

internal fun DrawScope.drawPhotoHeightRuler(w: Float, h: Float, heightCm: Float) {
    val topY = h * 0.128f
    val floorY = h * 0.940f
    val rulerX = w * 0.025f
    val cmMax = (heightCm.coerceIn(145f, 200f) / 10f).roundToInt() * 10
    val tickPaint = Paint().apply {
        color = android.graphics.Color.argb(135, 74, 82, 74)
        textSize = if (h > 320f) 16f else 12f
        isAntiAlias = true
    }
    for (i in 0..8) {
        val frac = i / 8f
        val y = topY + (floorY - topY) * frac
        val cmLabel = (cmMax * (1f - frac * 0.92f)).roundToInt()
        val tickW = if (i % 2 == 0) 14f else 7f
        drawLine(Color(0xFF4A524A).copy(alpha = 0.25f), Offset(rulerX, y), Offset(rulerX + tickW, y), 1.3f)
        if (i % 2 == 0 && i in 0..6) {
            drawContext.canvas.nativeCanvas.drawText("$cmLabel", rulerX + 18f, y + 5f, tickPaint)
        }
    }
}

internal fun DrawScope.drawPhotoGhostContourInRect(
    left: Float, top: Float, w: Float, h: Float,
    chestCm: Float, waistCm: Float, hipCm: Float,
    color: Color
) {
    val cx = left + w * 0.5f
    val cHw = w * 0.090f * (chestCm / 92f)
    val wHw = w * 0.080f * (waistCm / 70f)
    val hHw = w * 0.110f * (hipCm / 98f)
    val path = Path().apply {
        for (dir in listOf(-1f, 1f)) {
            moveTo(cx + dir * cHw, top + h * 0.348f)
            cubicTo(cx + dir * cHw * 0.98f, top + h * 0.388f, cx + dir * wHw * 1.02f, top + h * 0.412f, cx + dir * wHw, top + h * 0.428f)
            cubicTo(cx + dir * wHw * 1.02f, top + h * 0.470f, cx + dir * hHw * 1.02f, top + h * 0.504f, cx + dir * hHw, top + h * 0.532f)
            lineTo(cx + dir * hHw * 0.92f, top + h * 0.625f)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 3.2f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    )
}
