package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.Gender
import com.example.ui.viewmodel.BodyDraft
import kotlin.math.roundToInt

/**
 * Photorealistic Studio Body Visualizer.
 * - For female profiles (default): layers the real studio 3D photographs
 *   (`img_body_front_female` / `img_body_side_female`) with smooth real-time elastic
 *   proportion scaling driven by all 6 body measurements, tone palette color grading,
 *   calibrated vertical height ruler, wrapping curved tailor tape callouts, dashed
 *   compare snapshot outlines, and dashed goal preview contours.
 * - For male profiles: renders the sculpted 3D-shaded anatomical male studio figure.
 */
@Composable
fun RealisticBodyVisualizer(
    measurements: BodyDraft,
    compareSnapshot: BodyDraft?,
    goalOverlay: BodyDraft?,
    gender: Gender,
    heightCm: Double,
    tone: BodyTonePalette,
    viewMode: BodyViewMode,
    showTapeGuides: Boolean,
    showAthleticSuit: Boolean,
    modifier: Modifier = Modifier
) {
    val sp = spring<Float>(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
    val chest by animateFloatAsState(measurements.chestCm.toFloat(), sp, label = "chest")
    val waist by animateFloatAsState(measurements.waistCm.toFloat(), sp, label = "waist")
    val hip by animateFloatAsState(measurements.hipCm.toFloat(), sp, label = "hip")
    val thigh by animateFloatAsState(measurements.thighCm.toFloat(), sp, label = "thigh")
    val arm by animateFloatAsState(measurements.armCm.toFloat(), sp, label = "arm")
    val inseam by animateFloatAsState(measurements.inseamCm.toFloat(), sp, label = "inseam")

    if (gender == Gender.MALE) {
        // Retain sculpted anatomical male renderer for male profiles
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
        return
    }

    // Photorealistic real-studio figure for female profiles (3:4 exact match!)
    val imgRes = if (viewMode == BodyViewMode.FRONT) R.drawable.img_body_front_female else R.drawable.img_body_side_female
    val previewPainter = if (LocalInspectionMode.current) painterResource(imgRes) else null

    // Real-time proportional scaling reflecting slider measurements relative to baseline (92/70/98 cm)
    val avgCircumRatio = ((chest / 92f) * 0.25f + (waist / 70f) * 0.40f + (hip / 98f) * 0.35f)
    val scaleX by animateFloatAsState(avgCircumRatio.coerceIn(0.84f, 1.24f), sp, label = "photo_sx")
    val inseamRatio = (inseam / heightCm.toFloat().coerceIn(142f, 200f)) / (78f / 166f)
    val scaleY by animateFloatAsState(((heightCm.toFloat() / 166f) * 0.55f + inseamRatio * 0.45f).coerceIn(0.92f, 1.07f), sp, label = "photo_sy")

    // Subtle photographic color grading matched to user-selected tone swatch
    val toneFilter = rememberToneColorFilter(tone)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF3ECE1))
    ) {
        AsyncImage(
            model = imgRes,
            contentDescription = if (viewMode == BodyViewMode.FRONT) "Gerçekçi ön vücut fotoğrafı" else "Gerçekçi yan profil vücut fotoğrafı",
            placeholder = previewPainter,
            error = previewPainter,
            colorFilter = toneFilter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.94f)
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                }
        )

        // Precision measurement overlay aligned pixel-exact to the 3:4 studio photographs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f

            // Subtle calibrated height scale ticks along far left margin
            drawPhotoHeightRuler(w, h, heightCm.toFloat())

            // Compare / Goal subtle ghost contour overlays relative to live photograph width
            if (viewMode == BodyViewMode.FRONT) {
                compareSnapshot?.let {
                    drawPhotoGhostContour(w, h, it.chestCm.toFloat(), it.waistCm.toFloat(), it.hipCm.toFloat(), Color(0xFFC46447).copy(alpha = 0.78f))
                }
                goalOverlay?.let {
                    drawPhotoGhostContour(w, h, it.chestCm.toFloat(), it.waistCm.toFloat(), it.hipCm.toFloat(), Color(0xFF2F5D50).copy(alpha = 0.82f))
                }
            }

            if (showTapeGuides) {
                if (viewMode == BodyViewMode.FRONT) {
                    val chestHw = (w * 0.088f * (chest / 92f)).coerceIn(w * 0.068f, w * 0.145f)
                    val waistHw = (w * 0.082f * (waist / 70f)).coerceIn(w * 0.060f, w * 0.145f)
                    val hipHw = (w * 0.108f * (hip / 98f)).coerceIn(w * 0.082f, w * 0.165f)

                    drawTapeLineAndBadge(cx, chestHw, h * 0.348f, 10f, "Göğüs", fmtCm(chest), true, Color(0xFF2F5D50), w)
                    drawTapeLineAndBadge(cx, waistHw, h * 0.432f, 8f, "Bel", fmtCm(waist), false, Color(0xFFC46447), w)
                    drawTapeLineAndBadge(cx, hipHw, h * 0.532f, 11f, "Kalça", fmtCm(hip), true, Color(0xFF8C4E69), w)

                    // Left upper arm callout
                    drawCalloutBadge(cx - w * 0.125f * scaleX, h * 0.402f, w * 0.03f, h * 0.365f, "Kol ${fmtCm(arm)}", Color(0xFF5F8D6A), true)
                    // Left thigh callout
                    drawCalloutBadge(cx - w * 0.095f * scaleX, h * 0.648f, w * 0.03f, h * 0.625f, "Uyluk ${fmtCm(thigh)}", Color(0xFF2B7A8B), true)

                    // Right vertical Inseam caliper ruler
                    val rx = (w * 0.695f).coerceAtMost(w * 0.78f)
                    val topY = h * 0.592f
                    val botY = h * 0.935f
                    val inseamAccent = Color(0xFF6B5344)
                    drawLine(inseamAccent, Offset(rx, topY), Offset(rx, botY), 2.4f)
                    drawLine(inseamAccent, Offset(rx - 7f, topY), Offset(rx + 7f, topY), 2.4f)
                    drawLine(inseamAccent, Offset(rx - 7f, botY), Offset(rx + 7f, botY), 2.4f)
                    drawBadgePill("İç Bacak\n${fmtCm(inseam)}", (rx + 10f).coerceAtMost(w - 148f), (topY + botY) * 0.5f - 28f, inseamAccent, true)
                } else {
                    val chestHw = (w * 0.084f * (chest / 92f)).coerceIn(w * 0.065f, w * 0.135f)
                    val waistHw = (w * 0.070f * (waist / 70f)).coerceIn(w * 0.052f, w * 0.125f)
                    val hipHw = (w * 0.088f * (hip / 98f)).coerceIn(w * 0.068f, w * 0.145f)

                    drawTapeLineAndBadge(cx + w * 0.006f, chestHw, h * 0.318f, 6f, "Göğüs", fmtCm(chest), true, Color(0xFF2F5D50), w)
                    drawTapeLineAndBadge(cx + w * 0.009f, waistHw, h * 0.395f, 5f, "Bel", fmtCm(waist), false, Color(0xFFC46447), w)
                    drawTapeLineAndBadge(cx - w * 0.002f, hipHw, h * 0.502f, 7f, "Kalça", fmtCm(hip), true, Color(0xFF8C4E69), w)
                }
            }
        }
    }
}

private fun rememberToneColorFilter(tone: BodyTonePalette): ColorFilter? = when (tone) {
    BodyTonePalette.WHEAT -> null // Natural untouched photograph
    BodyTonePalette.PORCELAIN -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.04f, 0f, 0f, 0f, 12f,
                0f, 1.03f, 0f, 0f, 10f,
                0f, 0f, 1.05f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    BodyTonePalette.OLIVE -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.98f, 0f, 0f, 0f, -4f,
                0f, 0.96f, 0f, 0f, -8f,
                0f, 0f, 0.90f, 0f, -14f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    BodyTonePalette.BRONZE -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.94f, 0f, 0f, 0f, -12f,
                0f, 0.88f, 0f, 0f, -20f,
                0f, 0f, 0.80f, 0f, -28f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    BodyTonePalette.SCULPT -> ColorFilter.colorMatrix(
        ColorMatrix().apply { setToSaturation(0.18f) }
    )
}

private fun DrawScope.drawPhotoHeightRuler(w: Float, h: Float, heightCm: Float) {
    val topY = h * 0.128f
    val floorY = h * 0.940f
    val rulerX = w * 0.025f
    val cmMax = (heightCm.coerceIn(145f, 200f) / 10f).roundToInt() * 10
    val tickPaint = Paint().apply {
        color = android.graphics.Color.argb(135, 74, 82, 74)
        textSize = 16f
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

private fun DrawScope.drawPhotoGhostContour(
    w: Float, h: Float,
    chestCm: Float, waistCm: Float, hipCm: Float,
    color: Color
) {
    val cx = w * 0.5f
    val cHw = w * 0.088f * (chestCm / 92f)
    val wHw = w * 0.082f * (waistCm / 70f)
    val hHw = w * 0.108f * (hipCm / 98f)
    val path = Path().apply {
        for (dir in listOf(-1f, 1f)) {
            moveTo(cx + dir * cHw, h * 0.348f)
            cubicTo(cx + dir * cHw * 0.98f, h * 0.39f, cx + dir * wHw * 1.02f, h * 0.415f, cx + dir * wHw, h * 0.432f)
            cubicTo(cx + dir * wHw * 1.02f, h * 0.47f, cx + dir * hHw * 1.02f, h * 0.505f, cx + dir * hHw, h * 0.532f)
            lineTo(cx + dir * hHw * 0.92f, h * 0.62f)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 3.0f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    )
}
