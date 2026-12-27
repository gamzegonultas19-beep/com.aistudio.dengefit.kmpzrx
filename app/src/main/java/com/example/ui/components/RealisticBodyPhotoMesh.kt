package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.ui.viewmodel.BodyDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

enum class BodyOutfitColor(
    val label: String,
    val swatch: Color,
    val targetR: Float,
    val targetG: Float,
    val targetB: Float
) {
    SAGE("Adaçayı", Color(0xFF7B8E7A), 0f, 0f, 0f),
    CHARCOAL("Siyah", Color(0xFF2D3136), 44f, 48f, 54f),
    NAVY("Lacivert", Color(0xFF2A4260), 42f, 68f, 102f),
    BURGUNDY("Bordo", Color(0xFF6F2B3B), 124f, 46f, 66f),
    TERRACOTTA("Kiremit", Color(0xFFB55D44), 192f, 98f, 72f),
    PLUM("Mürdüm", Color(0xFF684167), 114f, 68f, 112f)
}

enum class BodyTouchZone(val label: String) {
    CHEST("Göğüs"),
    WAIST("Bel"),
    HIP("Kalça"),
    THIGH("Uyluk")
}

/**
 * High-resolution (24x32) GPU/Skia mesh-warped photorealistic studio body renderer.
 * - Independent Gaussian deformation for chest, waist, hip, thigh, arm, and inseam.
 * - True asymmetric anterior/posterior morphing on the RIGHT-facing side profile photo.
 * - Smooth luminance-preserving fabric recoloring of the sage athletic wear.
 * - Direct horizontal touch-drag sculpting right on the body photo.
 * - Frame-accurate centering with letterbox-free warm studio backdrop matching.
 */
@Composable
fun MorphableStudioPhotoCanvas(
    viewMode: BodyViewMode,
    tone: BodyTonePalette,
    outfitColor: BodyOutfitColor,
    chestCm: Float,
    waistCm: Float,
    hipCm: Float,
    thighCm: Float,
    armCm: Float,
    inseamCm: Float,
    heightCm: Float,
    weightKg: Float,
    showTapeGuides: Boolean,
    compareSnapshot: BodyDraft?,
    goalOverlay: BodyDraft?,
    onDragZoneDelta: ((BodyTouchZone, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resId = if (viewMode == BodyViewMode.FRONT) R.drawable.img_body_front_female else R.drawable.img_body_side_female
    var activeZone by remember { mutableStateOf<BodyTouchZone?>(null) }

    // Decode & downscale once per image for silky-smooth 60fps mesh warping on all devices
    val baseBitmap by produceState<Bitmap?>(initialValue = null, key1 = resId) {
        value = withContext(Dispatchers.Default) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            val targetMaxH = 1024
            var sample = 1
            while (bounds.outHeight / sample > targetMaxH * 1.4f) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        }
    }

    // Selective luminance-preserving outfit recolor (only affects the sage-green garment region!)
    val displayBitmap by produceState<Bitmap?>(initialValue = null, key1 = baseBitmap, key2 = outfitColor, key3 = viewMode) {
        val src = baseBitmap
        if (src == null) {
            value = null
            return@produceState
        }
        if (outfitColor == BodyOutfitColor.SAGE) {
            value = src
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            recolorSageOutfit(src, outfitColor, viewMode)
        }
    }

    val paint = remember(tone) {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = when (tone) {
                BodyTonePalette.WHEAT -> null
                BodyTonePalette.PORCELAIN -> ColorMatrixColorFilter(
                    AndroidColorMatrix(
                        floatArrayOf(
                            1.04f, 0f, 0f, 0f, 12f,
                            0f, 1.03f, 0f, 0f, 10f,
                            0f, 0f, 1.05f, 0f, 14f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                BodyTonePalette.OLIVE -> ColorMatrixColorFilter(
                    AndroidColorMatrix(
                        floatArrayOf(
                            0.98f, 0f, 0f, 0f, -4f,
                            0f, 0.96f, 0f, 0f, -8f,
                            0f, 0f, 0.90f, 0f, -14f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                BodyTonePalette.BRONZE -> ColorMatrixColorFilter(
                    AndroidColorMatrix(
                        floatArrayOf(
                            0.94f, 0f, 0f, 0f, -12f,
                            0f, 0.88f, 0f, 0f, -20f,
                            0f, 0f, 0.80f, 0f, -28f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                BodyTonePalette.SCULPT -> ColorMatrixColorFilter(
                    AndroidColorMatrix().apply { setSaturation(0.18f) }
                )
            }
        }
    }

    val chestY = if (viewMode == BodyViewMode.FRONT) 0.348f else 0.318f
    val waistY = if (viewMode == BodyViewMode.FRONT) 0.428f else 0.402f
    val hipY = if (viewMode == BodyViewMode.FRONT) 0.532f else 0.502f
    val thighY = if (viewMode == BodyViewMode.FRONT) 0.655f else 0.638f
    val armY = 0.402f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF3ECE1))
            .then(
                if (onDragZoneDelta != null) {
                    Modifier.pointerInput(viewMode, onDragZoneDelta) {
                        var currentZone = BodyTouchZone.WAIST
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val v = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                currentZone = when {
                                    v < 0.39f -> BodyTouchZone.CHEST
                                    v < 0.485f -> BodyTouchZone.WAIST
                                    v < 0.595f -> BodyTouchZone.HIP
                                    else -> BodyTouchZone.THIGH
                                }
                                activeZone = currentZone
                            },
                            onDragEnd = { activeZone = null },
                            onDragCancel = { activeZone = null },
                            onHorizontalDrag = { _, dragAmount ->
                                val deltaCm = (dragAmount / size.width.coerceAtLeast(1)) * 42f
                                if (abs(deltaCm) > 0.02f) {
                                    onDragZoneDelta(currentZone, deltaCm)
                                }
                            }
                        )
                    }
                } else Modifier
            )
    ) {
        val canvasW = size.width
        val canvasH = size.height
        if (canvasW <= 1f || canvasH <= 1f) return@Canvas

        // Fit 3:4 photo cleanly inside any viewport height (including pinned compact top pane!)
        val targetAspect = 3f / 4f
        val baseRectW: Float
        val baseRectH: Float
        if (canvasW / canvasH > targetAspect) {
            baseRectH = canvasH
            baseRectW = baseRectH * targetAspect
        } else {
            baseRectW = canvasW
            baseRectH = baseRectW / targetAspect
        }
        // Subtle live height scaling relative to 166 cm baseline (feet stay planted on the floor!)
        val heightScale = (heightCm.coerceIn(145f, 195f) / 166f).let { 1f + (it - 1f) * 0.42f }.coerceIn(0.92f, 1.09f)
        val drawW = baseRectW * (0.98f + (weightKg.coerceIn(42f, 130f) - 64f) / 640f).coerceIn(0.93f, 1.08f)
        val drawH = baseRectH * heightScale
        val left = (canvasW - drawW) * 0.5f
        val floorTarget = canvasH * 0.96f
        val minTop = minOf(canvasH - drawH, 0f)
        val maxTop = maxOf(canvasH - drawH, 0f)
        val top = (floorTarget - drawH * 0.96f).coerceIn(minTop, maxTop)
        val cx = left + drawW * 0.5f

        val cols = 24
        val rows = 32
        val verts = FloatArray((cols + 1) * (rows + 1) * 2)

        // Pronounced, visually immediate independent deltas for every slider
        val weightBias = ((weightKg - 64f) / 64f).coerceIn(-0.22f, 0.35f) * 0.25f
        val chestDelta = ((chestCm - 92f) / 92f + weightBias).coerceIn(-0.34f, 0.58f)
        val waistDelta = ((waistCm - 70f) / 70f + weightBias).coerceIn(-0.34f, 0.80f)
        val hipDelta = ((hipCm - 98f) / 98f + weightBias).coerceIn(-0.30f, 0.60f)
        val thighDelta = ((thighCm - 56f) / 56f + weightBias).coerceIn(-0.30f, 0.62f)
        val armDelta = ((armCm - 28.5f) / 28.5f).coerceIn(-0.28f, 0.62f)
        val inseamNorm = ((inseamCm / heightCm.coerceIn(142f, 200f)) - (78f / 166f)).coerceIn(-0.08f, 0.08f)

        var idx = 0
        for (row in 0..rows) {
            val v = row.toFloat() / rows
            // Vertical crotch/leg ratio shift (head and feet stay smoothly anchored)
            val crotchShift = inseamNorm * 0.52f * gaussian1D(v, 0.585f, 0.21f)
            val vy = top + (v - crotchShift).coerceIn(0f, 1f) * drawH

            val gChest = gaussian1D(v, chestY, 0.056f)
            val gWaist = gaussian1D(v, waistY, 0.052f)
            val gHip = gaussian1D(v, hipY, 0.070f)
            val gThigh = gaussian1D(v, thighY, 0.098f)
            val gCalf = gaussian1D(v, 0.80f, 0.09f)
            val gArm = if (viewMode == BodyViewMode.FRONT) gaussian1D(v, armY, 0.085f) else 0f

            for (col in 0..cols) {
                val u = col.toFloat() / cols
                val dx = u - 0.5f
                val absDx = abs(dx)

                // Smooth non-folding horizontal edge pin so studio frame borders stay locked
                val pinT = ((absDx - 0.19f) / 0.29f).coerceIn(0f, 1f)
                val edgePin = 1f - pinT * pinT * (3f - 2f * pinT) // smoothstep

                val displacedU: Float = if (viewMode == BodyViewMode.FRONT) {
                    val torsoScale = (
                        chestDelta * gChest +
                            waistDelta * gWaist +
                            hipDelta * gHip +
                            thighDelta * gThigh +
                            (thighDelta * 0.30f) * gCalf
                        ).coerceIn(-0.34f, 0.68f)

                    // Independent arm thickening/slimming targeted to left & right arm corridors
                    val armMask = exp(-0.5f * ((absDx - 0.135f) / 0.055f).let { it * it })
                    val armShift = if (dx >= 0f) 1f else -1f
                    val armDisp = armShift * armDelta * gArm * armMask * 0.042f

                    val scaleFactor = (1f + torsoScale * 1.48f * edgePin).coerceIn(0.62f, 1.85f)
                    (0.5f + dx * scaleFactor + armDisp * edgePin).coerceIn(0f, 1f)
                } else {
                    // SIDE profile (woman faces RIGHT): asymmetric anterior/posterior sculpting!
                    val isFrontSide = dx >= 0f
                    val frontPush = (
                        chestDelta * gChest * 0.070f +
                            waistDelta * gWaist * 0.088f +
                            hipDelta * gHip * 0.028f +
                            thighDelta * gThigh * 0.046f
                        )
                    val backPush = (
                        waistDelta * gWaist * 0.024f +
                            hipDelta * gHip * 0.082f +
                            thighDelta * gThigh * 0.044f +
                            chestDelta * gChest * 0.018f
                        )
                    val bodyMask = exp(-0.5f * (dx / 0.16f).let { it * it })
                    val sideShift = if (isFrontSide) frontPush * bodyMask else -backPush * bodyMask
                    (u + sideShift * edgePin).coerceIn(0f, 1f)
                }

                // Guarantee strict left-to-right vertex ordering within the row to avoid Skia fold-over
                val minX = if (col == 0) left else verts[idx - 2] + 0.5f
                val maxX = left + drawW
                verts[idx++] = (left + displacedU * drawW).coerceIn(minX.coerceAtMost(maxX), maxX)
                verts[idx++] = vy
            }
        }

        val bmp = displayBitmap ?: baseBitmap
        if (bmp != null && !bmp.isRecycled) {
            drawContext.canvas.nativeCanvas.drawBitmapMesh(
                bmp,
                cols,
                rows,
                verts,
                0,
                null,
                0,
                paint
            )
        }

        // Highlight active touch-drag zone smoothly while sculpting directly on photo
        activeZone?.let { zone ->
            val zy = when (zone) {
                BodyTouchZone.CHEST -> top + drawH * chestY
                BodyTouchZone.WAIST -> top + drawH * waistY
                BodyTouchZone.HIP -> top + drawH * hipY
                BodyTouchZone.THIGH -> top + drawH * thighY
            }
            drawRect(
                color = Color(0xFF2F5D50).copy(alpha = 0.12f),
                topLeft = Offset(left + drawW * 0.22f, zy - drawH * 0.036f),
                size = Size(drawW * 0.56f, drawH * 0.072f)
            )
            drawLine(
                color = Color(0xFF2F5D50).copy(alpha = 0.7f),
                start = Offset(left + drawW * 0.18f, zy),
                end = Offset(left + drawW * 0.82f, zy),
                strokeWidth = 2.5f
            )
        }

        // Height ruler aligned to actual fitted photo
        drawPhotoHeightRuler(canvasW, canvasH, heightCm)

        // Ghost comparison / goal outlines mapped accurately to fitted photo box
        if (viewMode == BodyViewMode.FRONT) {
            compareSnapshot?.let {
                drawPhotoGhostContourInRect(left, top, drawW, drawH, it.chestCm.toFloat(), it.waistCm.toFloat(), it.hipCm.toFloat(), Color(0xFFC46447).copy(alpha = 0.82f))
            }
            goalOverlay?.let {
                drawPhotoGhostContourInRect(left, top, drawW, drawH, it.chestCm.toFloat(), it.waistCm.toFloat(), it.hipCm.toFloat(), Color(0xFF2F5D50).copy(alpha = 0.88f))
            }
        }

        // Wrapping tailor tape guides & live cm badges scaled to actual deformed body edges
        if (showTapeGuides && canvasH > 180f) {
            if (viewMode == BodyViewMode.FRONT) {
                val chestHw = (drawW * 0.090f * (1f + chestDelta * 1.1f)).coerceIn(drawW * 0.064f, drawW * 0.18f)
                val waistHw = (drawW * 0.080f * (1f + waistDelta * 1.1f)).coerceIn(drawW * 0.056f, drawW * 0.19f)
                val hipHw = (drawW * 0.110f * (1f + hipDelta * 1.1f)).coerceIn(drawW * 0.078f, drawW * 0.21f)

                drawTapeLineAndBadge(cx, chestHw, top + drawH * chestY, 8f, "Göğüs", fmtCm(chestCm), true, Color(0xFF2F5D50), canvasW)
                drawTapeLineAndBadge(cx, waistHw, top + drawH * waistY, 6f, "Bel", fmtCm(waistCm), false, Color(0xFFC46447), canvasW)
                drawTapeLineAndBadge(cx, hipHw, top + drawH * hipY, 9f, "Kalça", fmtCm(hipCm), true, Color(0xFF8C4E69), canvasW)

                if (canvasH > 260f) {
                    drawCalloutBadge(cx - chestHw - drawW * 0.06f, top + drawH * 0.402f, max(6f, left - 2f), top + drawH * 0.365f, "Kol ${fmtCm(armCm)}", Color(0xFF5F8D6A), true)
                    drawCalloutBadge(cx - hipHw * 0.90f, top + drawH * 0.655f, max(6f, left - 2f), top + drawH * 0.630f, "Uyluk ${fmtCm(thighCm)}", Color(0xFF2B7A8B), true)

                    val rx = (left + drawW * 0.72f).coerceAtMost(canvasW - 92f)
                    val topY = top + drawH * (0.585f - inseamNorm * 0.52f)
                    val botY = top + drawH * 0.935f
                    val inseamAccent = Color(0xFF6B5344)
                    drawLine(inseamAccent, Offset(rx, topY), Offset(rx, botY), 2.2f)
                    drawLine(inseamAccent, Offset(rx - 6f, topY), Offset(rx + 6f, topY), 2.2f)
                    drawLine(inseamAccent, Offset(rx - 6f, botY), Offset(rx + 6f, botY), 2.2f)
                    drawBadgePill("İç Bacak\n${fmtCm(inseamCm)}", (rx + 8f).coerceAtMost(canvasW - 128f), (topY + botY) * 0.5f - 26f, inseamAccent, true)
                }
            } else {
                val chestHw = (drawW * 0.082f * (1f + chestDelta * 0.75f)).coerceIn(drawW * 0.06f, drawW * 0.16f)
                val waistHw = (drawW * 0.068f * (1f + waistDelta * 0.85f)).coerceIn(drawW * 0.048f, drawW * 0.16f)
                val hipHw = (drawW * 0.088f * (1f + hipDelta * 0.80f)).coerceIn(drawW * 0.065f, drawW * 0.18f)
                drawTapeLineAndBadge(cx + drawW * 0.015f, chestHw, top + drawH * chestY, 5f, "Göğüs", fmtCm(chestCm), true, Color(0xFF2F5D50), canvasW)
                drawTapeLineAndBadge(cx + drawW * 0.018f, waistHw, top + drawH * waistY, 4f, "Bel", fmtCm(waistCm), false, Color(0xFFC46447), canvasW)
                drawTapeLineAndBadge(cx - drawW * 0.008f, hipHw, top + drawH * hipY, 6f, "Kalça", fmtCm(hipCm), true, Color(0xFF8C4E69), canvasW)
            }
        }
    }
}

private fun recolorSageOutfit(
    source: Bitmap,
    target: BodyOutfitColor,
    viewMode: BodyViewMode
): Bitmap {
    val w = source.width
    val h = source.height
    if (w <= 0 || h <= 0 || source.isRecycled) return source
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)

    val xStart = (w * 0.34f).roundToInt().coerceIn(0, w)
    val xEnd = (w * 0.66f).roundToInt().coerceIn(0, w)
    val yStart = (h * (if (viewMode == BodyViewMode.FRONT) 0.23f else 0.21f)).roundToInt().coerceIn(0, h)
    val yEnd = (h * (if (viewMode == BodyViewMode.FRONT) 0.625f else 0.61f)).roundToInt().coerceIn(0, h)

    val tLum = (0.299f * target.targetR + 0.587f * target.targetG + 0.114f * target.targetB).coerceAtLeast(1f)
    val rRatio = target.targetR / tLum
    val gRatio = target.targetG / tLum
    val bRatio = target.targetB / tLum

    for (y in yStart until yEnd) {
        val rowOffset = y * w
        for (x in xStart until xEnd) {
            val c = pixels[rowOffset + x]
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF

            // Sage green sports bra/shorts uniquely satisfy g > r and g > b vs warm beige wall & skin
            val greenDominance = g - max(r, b)
            val wallDiff = g - r
            if (greenDominance > -1 && wallDiff > 1 && g in 55..215) {
                val blend = ((greenDominance + 2f) / 10f).coerceIn(0f, 1f)
                val lum = (0.299f * r + 0.587f * g + 0.114f * b)
                // Keep natural fabric highlight/shadow depth matched to target color brightness
                val targetScale = (tLum / 138f).coerceIn(0.32f, 1.15f)
                val outLum = lum * (0.68f + 0.32f * targetScale)
                val nr = (outLum * rRatio).roundToInt().coerceIn(0, 255)
                val ng = (outLum * gRatio).roundToInt().coerceIn(0, 255)
                val nb = (outLum * bRatio).roundToInt().coerceIn(0, 255)

                val fr = (r + (nr - r) * blend).roundToInt().coerceIn(0, 255)
                val fg = (g + (ng - g) * blend).roundToInt().coerceIn(0, 255)
                val fb = (b + (nb - b) * blend).roundToInt().coerceIn(0, 255)
                pixels[rowOffset + x] = (a shl 24) or (fr shl 16) or (fg shl 8) or fb
            }
        }
    }

    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

private fun gaussian1D(x: Float, center: Float, sigma: Float): Float {
    val z = (x - center) / sigma
    return exp(-0.5f * z * z)
}
