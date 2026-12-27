package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.graphics.nativeCanvas
import com.example.domain.Gender
import com.example.domain.HealthCalculators
import kotlin.math.roundToInt

enum class BodyTonePalette(
    val label: String,
    val skinLight: Color,
    val skinMid: Color,
    val skinShadow: Color,
    val skinDeep: Color,
    val rimLight: Color,
    val hairColor: Color,
    val garmentLight: Color,
    val garmentMid: Color,
    val garmentDark: Color
) {
    WHEAT(
        label = "Buğday",
        skinLight = Color(0xFFF3D1B4),
        skinMid = Color(0xFFDFAD86),
        skinShadow = Color(0xFFBC845E),
        skinDeep = Color(0xFF8C5A3B),
        rimLight = Color(0xFFFFEFE0),
        hairColor = Color(0xFF3E2B20),
        garmentLight = Color(0xFF4F8273),
        garmentMid = Color(0xFF2F5D50),
        garmentDark = Color(0xFF1A382F)
    ),
    PORCELAIN(
        label = "Açık",
        skinLight = Color(0xFFFBE6DA),
        skinMid = Color(0xFFEAC7B3),
        skinShadow = Color(0xFFC89B84),
        skinDeep = Color(0xFF9C725D),
        rimLight = Color(0xFFFFFFFF),
        hairColor = Color(0xFF634532),
        garmentLight = Color(0xFFA56984),
        garmentMid = Color(0xFF7D455E),
        garmentDark = Color(0xFF4D2537)
    ),
    OLIVE(
        label = "Zeytin",
        skinLight = Color(0xFFE2BE96),
        skinMid = Color(0xFFC5966A),
        skinShadow = Color(0xFF9E6E47),
        skinDeep = Color(0xFF724A2C),
        rimLight = Color(0xFFF8E5CC),
        hairColor = Color(0xFF261D18),
        garmentLight = Color(0xFFD98769),
        garmentMid = Color(0xFFB55F42),
        garmentDark = Color(0xFF793A25)
    ),
    BRONZE(
        label = "Bronz",
        skinLight = Color(0xFFC98D64),
        skinMid = Color(0xFFA46A46),
        skinShadow = Color(0xFF7E4A2C),
        skinDeep = Color(0xFF532C17),
        rimLight = Color(0xFFECC09C),
        hairColor = Color(0xFF1B1411),
        garmentLight = Color(0xFFEAE2D6),
        garmentMid = Color(0xFFC8BBA5),
        garmentDark = Color(0xFF8C7E68)
    ),
    SCULPT(
        label = "Stüdyo Kil",
        skinLight = Color(0xFFE9E0D5),
        skinMid = Color(0xFFCCC0B1),
        skinShadow = Color(0xFFA09282),
        skinDeep = Color(0xFF726557),
        rimLight = Color(0xFFFFFCF7),
        hairColor = Color(0xFF7A6D60),
        garmentLight = Color(0xFF6E8E82),
        garmentMid = Color(0xFF47685C),
        garmentDark = Color(0xFF2B443B)
    )
}

enum class BodyViewMode(val label: String) {
    FRONT("Ön Görünüm"),
    SIDE("Yan Profil")
}

internal data class BodyCoords(
    val scale: Float,
    val figTop: Float,
    val figHeight: Float,
    val floorY: Float,
    val headTopY: Float,
    val headH: Float,
    val headW: Float,
    val chinY: Float,
    val neckBaseY: Float,
    val shoulderY: Float,
    val chestY: Float,
    val underBustY: Float,
    val waistY: Float,
    val hipY: Float,
    val crotchY: Float,
    val kneeY: Float,
    val calfY: Float,
    val ankleY: Float,
    val shoulderHw: Float,
    val chestHw: Float,
    val waistHw: Float,
    val hipHw: Float,
    val thighW: Float,
    val armW: Float,
    val neckHw: Float
)

internal fun computeBodyMetrics(
    w: Float,
    h: Float,
    floorY: Float,
    chestCm: Float,
    waistCm: Float,
    hipCm: Float,
    thighCm: Float,
    armCm: Float,
    inseamCm: Float,
    heightCm: Float,
    gender: Gender
): BodyCoords {
    val figTop = h * 0.068f
    val figHeight = (floorY - figTop).coerceAtLeast(180f)
    val scale = figHeight / 172f

    // 7.6-head realistic human anatomical canon driven by true inseam-to-height ratio
    val safeHeight = heightCm.coerceIn(140f, 206f)
    val inseamRatio = (inseamCm / safeHeight).coerceIn(0.40f, 0.525f)
    val crotchY = floorY - figHeight * inseamRatio
    val headTopY = figTop
    val headH = figHeight * 0.128f
    val headW = headH * (if (gender == Gender.MALE) 0.74f else 0.71f)
    val chinY = headTopY + headH
    val neckBaseY = chinY + figHeight * 0.044f
    val shoulderY = neckBaseY + figHeight * 0.025f

    val torsoLen = (crotchY - shoulderY).coerceAtLeast(figHeight * 0.25f)
    val chestY = shoulderY + torsoLen * 0.27f
    val underBustY = shoulderY + torsoLen * 0.39f
    val waistY = shoulderY + torsoLen * (if (gender == Gender.MALE) 0.61f else 0.57f)
    val hipY = shoulderY + torsoLen * 0.84f
    val kneeY = crotchY + (floorY - crotchY) * 0.50f
    val calfY = crotchY + (floorY - crotchY) * 0.68f
    val ankleY = floorY - figHeight * 0.036f

    // Front orthographic projection widths derived from circumferences via elliptical factor
    val maxCanvasHw = w * 0.24f
    val baseFactor = scale * 0.90f
    val chestRef = if (gender == Gender.MALE) 98f else 92f
    val waistRef = if (gender == Gender.MALE) 84f else 70f
    val hipRef = if (gender == Gender.MALE) 96f else 98f
    val thighRef = if (gender == Gender.MALE) 57f else 56f
    val armRef = if (gender == Gender.MALE) 33f else 28.5f

    val chestHw = ((chestCm / chestRef) * (if (gender == Gender.MALE) 35.5f else 32.0f) * baseFactor)
        .coerceIn(22f * scale, (maxCanvasHw * 0.94f).coerceAtLeast(22f * scale))
    val shoulderHw = if (gender == Gender.MALE) {
        (chestHw * 1.29f + 2f * scale).coerceIn(34f * scale, (maxCanvasHw * 1.06f).coerceAtLeast(34f * scale))
    } else {
        (chestHw * 1.18f + 3f * scale).coerceIn(31f * scale, (maxCanvasHw * 1.00f).coerceAtLeast(31f * scale))
    }
    val waistHw = ((waistCm / waistRef) * (if (gender == Gender.MALE) 28.0f else 24.0f) * baseFactor)
        .coerceIn(15.5f * scale, (maxCanvasHw * 0.90f).coerceAtLeast(15.5f * scale))
    val hipHw = ((hipCm / hipRef) * (if (gender == Gender.MALE) 31.5f else 35.5f) * baseFactor)
        .coerceIn(24f * scale, (maxCanvasHw * 1.00f).coerceAtLeast(24f * scale))
    val thighW = ((thighCm / thighRef) * 18.6f * baseFactor)
        .coerceIn(12f * scale, (hipHw * 0.56f).coerceAtLeast(12f * scale))
    val armW = ((armCm / armRef) * (if (gender == Gender.MALE) 12.2f else 10.2f) * baseFactor)
        .coerceIn(6.8f * scale, 18.5f * scale)
    val neckHw = (headW * (if (gender == Gender.MALE) 0.36f else 0.30f))

    return BodyCoords(
        scale, figTop, figHeight, floorY,
        headTopY, headH, headW, chinY, neckBaseY, shoulderY,
        chestY, underBustY, waistY, hipY, crotchY, kneeY, calfY, ankleY,
        shoulderHw, chestHw, waistHw, hipHw, thighW, armW, neckHw
    )
}

internal fun DrawScope.drawStudioBackdropAndRuler(
    cx: Float,
    w: Float,
    h: Float,
    floorY: Float,
    heightCm: Float,
    hipCm: Float
) {
    val figTop = h * 0.068f
    // Warm editorial studio cyclorama gradient
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to Color(0xFFF6F1E9),
            0.48f to Color(0xFFEEE6DA),
            0.84f to Color(0xFFE0D5C5),
            1.0f to Color(0xFFD6C8B6)
        )
    )
    // Soft diffused photographic key light off-center left-top
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.80f), Color.White.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(cx - w * 0.22f, h * 0.24f),
            radius = w * 0.78f
        ),
        radius = w * 0.78f,
        center = Offset(cx - w * 0.22f, h * 0.24f)
    )
    // Subtle cool studio fill haze on right side for color separation
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFDCE8E4).copy(alpha = 0.45f), Color.Transparent),
            center = Offset(cx + w * 0.35f, h * 0.46f),
            radius = w * 0.62f
        ),
        radius = w * 0.62f,
        center = Offset(cx + w * 0.35f, h * 0.46f)
    )

    // Seamless cyclorama floor plane with subtle horizon shadow
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFD5C8B7), Color(0xFFCBBBA7), Color(0xFFC1B09A)),
            startY = floorY,
            endY = h
        ),
        topLeft = Offset(0f, floorY),
        size = Size(w, h - floorY)
    )
    drawLine(
        color = Color(0xFFB3A18B).copy(alpha = 0.48f),
        start = Offset(0f, floorY),
        end = Offset(w, floorY),
        strokeWidth = 1.4f
    )

    // Subtle plumb line behind figure
    drawLine(
        color = Color(0xFF2F5D50).copy(alpha = 0.08f),
        start = Offset(cx, h * 0.04f),
        end = Offset(cx, floorY + 14f),
        strokeWidth = 1.2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
    )

    // Subtle vertical studio height scale ticks along far-left margin (calibrated to heightCm!)
    val rulerX = w * 0.03f
    val cmMax = (heightCm.coerceIn(145f, 200f) / 10f).roundToInt() * 10
    val tickPaint = Paint().apply {
        color = android.graphics.Color.argb(120, 74, 82, 74)
        textSize = 16f
        isAntiAlias = true
    }
    for (i in 0..8) {
        val frac = i / 8f
        val y = figTop + (floorY - figTop) * frac
        val cmLabel = (cmMax * (1f - frac * 0.92f)).roundToInt()
        val tickW = if (i % 2 == 0) 14f else 7f
        drawLine(
            color = Color(0xFF4A524A).copy(alpha = 0.24f),
            start = Offset(rulerX, y),
            end = Offset(rulerX + tickW, y),
            strokeWidth = 1.2f
        )
        if (i % 2 == 0 && i in 0..6) {
            drawContext.canvas.nativeCanvas.drawText("$cmLabel", rulerX + 18f, y + 5f, tickPaint)
        }
    }

    // Soft multi-layer ambient studio floor shadow under feet (slightly cast right from left key light)
    val shadowWidth = (w * 0.34f * (hipCm / 98f)).coerceIn(w * 0.22f, w * 0.44f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF473A2C).copy(alpha = 0.26f), Color(0xFF473A2C).copy(alpha = 0.08f), Color.Transparent),
            center = Offset(cx + 12f, floorY + 7f),
            radius = shadowWidth * 0.78f
        ),
        topLeft = Offset(cx - shadowWidth * 0.65f + 12f, floorY - 12f),
        size = Size(shadowWidth * 1.40f, 36f)
    )
}

internal fun DrawScope.drawFrontGhostOutline(
    cx: Float, h: Float, floorY: Float,
    chestCm: Float, waistCm: Float, hipCm: Float,
    thighCm: Float, inseamCm: Float, heightCm: Float,
    gender: Gender, color: Color, dashed: Boolean
) {
    val c = computeBodyMetrics(size.width, h, floorY, chestCm, waistCm, hipCm, thighCm, 28f, inseamCm, heightCm, gender)
    val path = Path().apply {
        for (dir in listOf(-1f, 1f)) {
            moveTo(cx + dir * c.shoulderHw, c.shoulderY)
            cubicTo(cx + dir * c.chestHw * 1.04f, c.chestY, cx + dir * c.waistHw * 1.05f, c.waistY - 6f, cx + dir * c.waistHw, c.waistY)
            cubicTo(cx + dir * c.waistHw * 1.06f, c.waistY + 18f, cx + dir * c.hipHw * 1.04f, c.hipY - 12f, cx + dir * c.hipHw, c.hipY)
            cubicTo(cx + dir * c.hipHw * 0.99f, c.crotchY + 16f, cx + dir * c.thighW * 1.38f, c.kneeY - 26f, cx + dir * c.thighW * 0.85f, c.kneeY)
            lineTo(cx + dir * c.thighW * 0.65f, c.ankleY)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = 3f,
            cap = StrokeCap.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
        )
    )
}

internal fun DrawScope.drawTapeLineAndBadge(
    cx: Float,
    halfSpan: Float,
    y: Float,
    curveDrop: Float,
    label: String,
    value: String,
    alignRight: Boolean,
    accent: Color,
    canvasWidth: Float
) {
    val tapePath = Path().apply {
        moveTo(cx - halfSpan, y)
        quadraticTo(cx, y + curveDrop, cx + halfSpan, y)
    }
    // Soft highlight backing under tape for photorealistic wrap
    drawPath(
        tapePath,
        color = Color.White.copy(alpha = 0.55f),
        style = Stroke(width = 4.6f, cap = StrokeCap.Round)
    )
    drawPath(
        tapePath,
        color = accent,
        style = Stroke(width = 2.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f)))
    )
    drawCircle(color = Color.White, radius = 5.4f, center = Offset(cx - halfSpan, y))
    drawCircle(color = accent, radius = 3.8f, center = Offset(cx - halfSpan, y))
    drawCircle(color = Color.White, radius = 5.4f, center = Offset(cx + halfSpan, y))
    drawCircle(color = accent, radius = 3.8f, center = Offset(cx + halfSpan, y))

    val anchorX = if (alignRight) cx + halfSpan else cx - halfSpan
    val badgeX = if (alignRight) (canvasWidth * 0.72f).coerceAtMost(canvasWidth - 148f) else canvasWidth * 0.03f
    drawCalloutBadge(
        anchorX = anchorX,
        anchorY = y,
        badgeX = badgeX,
        badgeY = y - 18f,
        text = "$label $value",
        accent = accent,
        alignLeft = !alignRight
    )
}

internal fun DrawScope.drawCalloutBadge(
    anchorX: Float,
    anchorY: Float,
    badgeX: Float,
    badgeY: Float,
    text: String,
    accent: Color,
    alignLeft: Boolean
) {
    val pillW = 136f
    val edgeX = if (alignLeft) badgeX + pillW else badgeX
    val midY = badgeY + 18f
    val elbowX = if (alignLeft) edgeX + 10f else edgeX - 10f
    drawPath(
        Path().apply {
            moveTo(anchorX, anchorY)
            lineTo(elbowX, midY)
            lineTo(edgeX, midY)
        },
        color = accent.copy(alpha = 0.70f),
        style = Stroke(width = 1.6f, join = StrokeJoin.Round)
    )
    drawBadgePill(text = text, x = badgeX, y = badgeY, accent = accent, multiLine = false)
}

internal fun DrawScope.drawBadgePill(
    text: String,
    x: Float,
    y: Float,
    accent: Color,
    multiLine: Boolean
) {
    val pillW = 136f
    val pillH = if (multiLine) 54f else 36f
    // Subtle grounded badge drop shadow
    drawRoundRect(
        color = Color(0xFF2D251D).copy(alpha = 0.09f),
        topLeft = Offset(x, y + 3f),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.94f),
        topLeft = Offset(x, y),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.45f),
        topLeft = Offset(x, y),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 1.3f)
    )
    // Left accent indicator dot/bar
    drawRoundRect(
        color = accent,
        topLeft = Offset(x + 6f, y + (pillH - 16f) / 2f),
        size = Size(3.5f, 16f),
        cornerRadius = CornerRadius(2f, 2f)
    )

    val paint = Paint().apply {
        color = android.graphics.Color.rgb(31, 35, 30)
        textSize = 21.5f
        isAntiAlias = true
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val tx = x + pillW / 2f + 2f
    if (multiLine) {
        val lines = text.split("\n")
        drawContext.canvas.nativeCanvas.drawText(
            lines.getOrElse(0) { "" }, tx, y + 22f,
            paint.apply { textSize = 18f; typeface = Typeface.DEFAULT }
        )
        drawContext.canvas.nativeCanvas.drawText(
            lines.getOrElse(1) { "" }, tx, y + 43f,
            paint.apply { textSize = 21.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        )
    } else {
        drawContext.canvas.nativeCanvas.drawText(text, tx, y + 24f, paint)
    }
}

internal fun fmtCm(v: Float): String = "${HealthCalculators.formatDecimal(v.toDouble())} cm"
