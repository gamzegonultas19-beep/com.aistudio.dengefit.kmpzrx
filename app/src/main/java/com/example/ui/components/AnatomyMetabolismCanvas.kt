package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.Gender
import com.example.domain.MetabolismTimePoint
import com.example.ui.viewmodel.BodyDraft
import kotlin.math.PI
import kotlin.math.sin

/**
 * Photorealistic BioDigital/Lumora-style 3D translucent glass anatomy simulator.
 * Layers a hyper-realistic 3D CGI medical-atlas base render (`R.drawable.img_anatomy_lumora`)
 * beneath synchronized real-time animated overlays:
 * - Double-beat lub-dub cardiac glow & EKG ripple synced to kcal/hr
 * - Breathing cyan oxygen aura over lungs
 * - Liver glycogen luminous energy reservoir
 * - Stomach active digestion warmth & bubbling enzymatic sparks
 * - Pancreas insulin secretion halo
 * - Animated bloodstream glucose/ketone/oxygen tracer particles along exact arterial/venous paths
 * - Waist/hip lipolysis micro-sparks during fat-burning windows
 * - Layer isolation spotlights & interactive tap-to-inspect organ reticles
 */
@Composable
fun AnatomyMetabolismCanvas(
    point: MetabolismTimePoint,
    measurements: BodyDraft = BodyDraft(),
    heightCm: Double = 166.0,
    gender: Gender = Gender.FEMALE,
    layerMode: AnatomyLayerMode = AnatomyLayerMode.ALL,
    selectedOrgan: AnatomyOrganId? = null,
    onSelectOrgan: (AnatomyOrganId?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "lumora_cgi_live")
    val heartMs = (880 - (point.kcalPerHour - 55).coerceIn(0, 340)).coerceAtLeast(420)
    val heartbeat by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(heartMs, easing = LinearEasing)),
        label = "lub_dub"
    )
    val hbPulse = (sin(heartbeat * PI).toFloat().coerceAtLeast(0f).let { it * it } +
        if (heartbeat in 0.20f..0.46f) 0.55f * sin((heartbeat - 0.20f) * PI * 3.8f).toFloat().coerceAtLeast(0f) else 0f)
        .coerceIn(0f, 1.15f)

    val breath by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath"
    )
    val flowPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2900, easing = LinearEasing)),
        label = "flow"
    )
    val shimmer by inf.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shimmer"
    )

    val digestion by animateFloatAsState(point.digestionLoadPct / 100f, spring(), label = "dig")
    val liverGlyc by animateFloatAsState(point.liverGlycogenPct / 100f, spring(), label = "liv")
    val muscleGlyc by animateFloatAsState(point.muscleGlycogenPct / 100f, spring(), label = "mus")
    val insulinFrac by animateFloatAsState(((point.insulinUiu - 4f) / 36f).coerceIn(0f, 1f), spring(), label = "ins")
    val fatBurnFrac by animateFloatAsState(point.fatBurnPct / 100f, spring(), label = "fat")
    val glucoseFrac by animateFloatAsState(((point.glucoseMgDl - 72f) / 90f).coerceIn(0f, 1f), spring(), label = "glu")
    val ketoneFrac by animateFloatAsState((point.ketonesMmol / 1.2f).coerceIn(0f, 1f), spring(), label = "ket")

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_anatomy_lumora)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF07100F))
    ) {
        // 1. Hyper-realistic 3D CGI Medical-Atlas Anatomy Base Render (3:4 exact match)
        AsyncImage(
            model = R.drawable.img_anatomy_lumora,
            contentDescription = "Gerçekçi 3D yarı saydam anatomik metabolizma simülasyonu",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Real-time Synchronized Biometric Lighting, Particle Flow, Reticle & Callouts
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val hit = findPhotorealOrganHit(offset, size.width.toFloat(), size.height.toFloat())
                        onSelectOrgan(if (hit == selectedOrgan) null else hit)
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            // Optional soft layer spotlight mask when isolating one system
            if (layerMode != AnatomyLayerMode.ALL) {
                val focusCenter = when (layerMode) {
                    AnatomyLayerMode.DIGESTIVE -> Offset(w * 0.50f, h * 0.39f)
                    AnatomyLayerMode.CIRCULATORY -> Offset(w * 0.50f, h * 0.34f)
                    AnatomyLayerMode.MUSCLE_ENERGY -> Offset(w * 0.50f, h * 0.52f)
                    AnatomyLayerMode.HORMONE -> Offset(w * 0.50f, h * 0.24f)
                    AnatomyLayerMode.ALL -> Offset(w * 0.50f, h * 0.45f)
                }
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0xFF050B0A).copy(alpha = 0.62f)),
                        center = focusCenter,
                        radius = w * 0.46f
                    )
                )
            }

            // A. Brain Circadian / Melatonin vs Cortisol Aura (0.50, 0.105)
            val brainPos = Offset(w * 0.50f, h * 0.104f)
            val circadianCol = if (point.melatoninPct >= point.cortisolPct) Color(0xFFA28CFF) else Color(0xFFFFC85E)
            if (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.HORMONE) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(circadianCol.copy(alpha = 0.45f * shimmer), Color.Transparent),
                        center = brainPos,
                        radius = w * 0.085f
                    ),
                    radius = w * 0.085f,
                    center = brainPos,
                    blendMode = BlendMode.Screen
                )
            }

            // B. Thyroid Metabolic Thermostat Glow (0.50, 0.188)
            val thyroidPos = Offset(w * 0.50f, h * 0.188f)
            val thyIntensity = ((point.kcalPerHour - 55f) / 140f).coerceIn(0.25f, 1f)
            if (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.HORMONE) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF5CE1FF).copy(alpha = 0.40f * thyIntensity * shimmer), Color.Transparent),
                        center = thyroidPos,
                        radius = w * 0.055f
                    ),
                    radius = w * 0.055f,
                    center = thyroidPos,
                    blendMode = BlendMode.Screen
                )
            }

            // C. Breathing Lungs Oxygen Shimmer
            if (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.CIRCULATORY) {
                val lungR = w * (0.085f + breath * 0.015f)
                for (lx in listOf(0.438f, 0.562f)) {
                    val lp = Offset(w * lx, h * 0.256f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF6FE4F5).copy(alpha = 0.20f + breath * 0.16f), Color.Transparent),
                            center = lp,
                            radius = lungR
                        ),
                        radius = lungR,
                        center = lp,
                        blendMode = BlendMode.Screen
                    )
                }
            }

            // D. Live Beating Heart Lub-Dub Glow & Expanding Pulse Ring (0.515, 0.268)
            val heartPos = Offset(w * 0.514f, h * 0.268f)
            if (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.CIRCULATORY) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF524C).copy(alpha = 0.58f * hbPulse.coerceIn(0.2f, 1f)), Color.Transparent),
                        center = heartPos,
                        radius = w * (0.068f + hbPulse * 0.025f)
                    ),
                    radius = w * (0.068f + hbPulse * 0.025f),
                    center = heartPos,
                    blendMode = BlendMode.Screen
                )
                // Crisp subtle expanding cardiac pulse ring
                val ringT = heartbeat
                drawCircle(
                    color = Color(0xFFFF887D).copy(alpha = (1f - ringT) * 0.52f),
                    radius = w * (0.028f + ringT * 0.062f),
                    center = heartPos,
                    style = Stroke(width = 1.6f)
                )
            }

            // E. Liver Glycogen Luminous Glow (0.456, 0.348)
            val liverPos = Offset(w * 0.456f, h * 0.348f)
            if (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.DIGESTIVE || layerMode == AnatomyLayerMode.MUSCLE_ENERGY) {
                val livCol = if (point.ketonesMmol >= 0.42f) Color(0xFF4FF5BE) else Color(0xFF5AE8A8)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(livCol.copy(alpha = (0.18f + liverGlyc * 0.44f) * shimmer), Color.Transparent),
                        center = liverPos,
                        radius = w * 0.088f
                    ),
                    radius = w * 0.088f,
                    center = liverPos,
                    blendMode = BlendMode.Screen
                )
            }

            // F. Stomach Active Digestion Glow & Rising Enzymatic Sparks (0.542, 0.365)
            val stomachPos = Offset(w * 0.542f, h * 0.365f)
            if (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.DIGESTIVE) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFA84E).copy(alpha = (0.16f + digestion * 0.52f) * shimmer), Color.Transparent),
                        center = stomachPos,
                        radius = w * 0.075f
                    ),
                    radius = w * 0.075f,
                    center = stomachPos,
                    blendMode = BlendMode.Screen
                )
                if (digestion > 0.22f) {
                    for (i in 0..3) {
                        val bt = (flowPhase * 1.15f + i * 0.26f) % 1f
                        val bx = stomachPos.x + (i - 1.5f) * w * 0.015f
                        val by = stomachPos.y + h * 0.022f - bt * h * 0.045f
                        drawCircle(
                            color = Color(0xFFFFD88F).copy(alpha = (1f - bt) * digestion * 0.85f),
                            radius = 2.6f,
                            center = Offset(bx, by)
                        )
                    }
                }
            }

            // G. Pancreas Insulin Secretion Halo (0.505, 0.390)
            val pancreasPos = Offset(w * 0.505f, h * 0.390f)
            if (insulinFrac > 0.08f && (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.DIGESTIVE || layerMode == AnatomyLayerMode.HORMONE)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFC94D).copy(alpha = 0.56f * insulinFrac * shimmer), Color.Transparent),
                        center = pancreasPos,
                        radius = w * 0.068f
                    ),
                    radius = w * 0.068f,
                    center = pancreasPos,
                    blendMode = BlendMode.Screen
                )
            }

            // H. Intestinal Absorption Peristaltic Pulse (0.500, 0.445)
            val gutPos = Offset(w * 0.500f, h * 0.445f)
            if (digestion > 0.16f && (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.DIGESTIVE)) {
                val waveX = gutPos.x + sin(flowPhase * 2f * PI).toFloat() * w * 0.042f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFB270).copy(alpha = digestion * 0.40f), Color.Transparent),
                        center = Offset(waveX, gutPos.y),
                        radius = w * 0.072f
                    ),
                    radius = w * 0.072f,
                    center = Offset(waveX, gutPos.y),
                    blendMode = BlendMode.Screen
                )
            }

            // I. Muscle Glycogen Shimmer & Fat-Burning Lipolysis Sparks
            if (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.MUSCLE_ENERGY) {
                for (mx in listOf(0.435f, 0.565f)) {
                    val legGlow = Offset(w * mx, h * 0.615f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF4BE8B5).copy(alpha = (0.10f + muscleGlyc * 0.24f) * shimmer), Color.Transparent),
                            center = legGlow,
                            radius = w * 0.095f
                        ),
                        radius = w * 0.095f,
                        center = legGlow,
                        blendMode = BlendMode.Screen
                    )
                }
                if (fatBurnFrac > 0.45f) {
                    val lipoA = ((fatBurnFrac - 0.40f) * 0.85f * shimmer).coerceIn(0.10f, 0.65f)
                    for (i in 0..9) {
                        val side = if (i % 2 == 0) -1f else 1f
                        val rt = (flowPhase * 0.8f + i * 0.11f) % 1f
                        val sx = w * (0.50f + side * (0.09f + (i % 3) * 0.022f))
                        val sy = h * 0.525f - rt * h * 0.08f
                        drawCircle(
                            color = Color(0xFF68F7C7).copy(alpha = (1f - rt) * lipoA),
                            radius = if (i % 2 == 0) 2.8f else 2.0f,
                            center = Offset(sx, sy)
                        )
                    }
                }
            }

            // J. Animated Bloodstream Glucose/Ketone/RBC Particles streaming through arteries & veins
            if (layerMode == AnatomyLayerMode.ALL || layerMode == AnatomyLayerMode.CIRCULATORY) {
                val pCol = when {
                    ketoneFrac >= 0.42f -> Color(0xFF5AF2BE)
                    glucoseFrac >= 0.45f -> Color(0xFFFFD066)
                    else -> Color(0xFFFF887D)
                }
                // Descending arterial flow to legs + rising venous flow
                for (i in 0..5) {
                    val t = (flowPhase + i / 6f) % 1f
                    val dir = if (i % 2 == 0) -1f else 1f
                    val ay = h * (0.28f + t * 0.56f)
                    val ax = if (ay < h * 0.48f) w * (0.50f + dir * 0.014f)
                    else {
                        val lt = ((ay - h * 0.48f) / (h * 0.36f)).coerceIn(0f, 1f)
                        w * (0.50f + dir * (0.048f + lt * 0.024f))
                    }
                    drawCircle(color = pCol.copy(alpha = 0.88f), radius = 3.0f, center = Offset(ax, ay))

                    // Ascending venous cyan-blue flow
                    val vy = h * (0.84f - t * 0.56f)
                    val vx = if (vy < h * 0.48f) w * (0.50f - dir * 0.018f)
                    else {
                        val lt = ((vy - h * 0.48f) / (h * 0.36f)).coerceIn(0f, 1f)
                        w * (0.50f - dir * (0.056f + lt * 0.018f))
                    }
                    drawCircle(color = Color(0xFF72D4FF).copy(alpha = 0.72f), radius = 2.4f, center = Offset(vx, vy))
                }
                // Arterial flow out along both arms
                for (side in listOf(-1f, 1f)) {
                    for (i in 0..2) {
                        val t = (flowPhase * 1.1f + i / 3f) % 1f
                        val ax = w * (0.50f + side * (0.11f + t * 0.12f))
                        val ay = h * (0.24f + t * 0.25f)
                        drawCircle(color = pCol.copy(alpha = (1f - t * 0.4f) * 0.82f), radius = 2.4f, center = Offset(ax, ay))
                    }
                }
            }

            // K. Interactive Selected Organ Target Reticle Ring
            selectedOrgan?.let { organ ->
                val anchor = photorealOrganAnchor(organ, w, h)
                val r = w * (0.052f + 0.012f * shimmer)
                drawCircle(color = organ.accent.copy(alpha = 0.92f), radius = r, center = anchor, style = Stroke(width = 2.2f))
                drawCircle(color = organ.accent.copy(alpha = 0.28f), radius = r * 1.3f, center = anchor, style = Stroke(width = 1.2f))
            }

            // L. Crisp Glass Telemetry Callouts Anchored Directly to the 3D CGI Organs
            drawPhotorealCallouts(w, h, point, layerMode, selectedOrgan)
        }
    }
}

private fun photorealOrganAnchor(organ: AnatomyOrganId, w: Float, h: Float): Offset = when (organ) {
    AnatomyOrganId.BRAIN -> Offset(w * 0.500f, h * 0.104f)
    AnatomyOrganId.THYROID -> Offset(w * 0.500f, h * 0.188f)
    AnatomyOrganId.LUNGS -> Offset(w * 0.438f, h * 0.256f)
    AnatomyOrganId.HEART -> Offset(w * 0.514f, h * 0.268f)
    AnatomyOrganId.LIVER -> Offset(w * 0.456f, h * 0.348f)
    AnatomyOrganId.STOMACH -> Offset(w * 0.542f, h * 0.365f)
    AnatomyOrganId.PANCREAS -> Offset(w * 0.505f, h * 0.390f)
    AnatomyOrganId.INTESTINES -> Offset(w * 0.500f, h * 0.445f)
    AnatomyOrganId.KIDNEYS -> Offset(w * 0.435f, h * 0.382f)
    AnatomyOrganId.MUSCLES -> Offset(w * 0.432f, h * 0.618f)
}

private fun findPhotorealOrganHit(tap: Offset, w: Float, h: Float): AnatomyOrganId? {
    val hits = listOf(
        AnatomyOrganId.BRAIN to w * 0.085f,
        AnatomyOrganId.THYROID to w * 0.060f,
        AnatomyOrganId.HEART to w * 0.062f,
        AnatomyOrganId.LIVER to w * 0.072f,
        AnatomyOrganId.STOMACH to w * 0.068f,
        AnatomyOrganId.PANCREAS to w * 0.058f,
        AnatomyOrganId.LUNGS to w * 0.092f,
        AnatomyOrganId.INTESTINES to w * 0.092f,
        AnatomyOrganId.KIDNEYS to w * 0.060f,
        AnatomyOrganId.MUSCLES to w * 0.115f
    )
    return hits
        .map { (org, rad) -> Triple(org, rad, (tap - photorealOrganAnchor(org, w, h)).getDistance()) }
        .filter { (_, rad, d) -> d <= rad }
        .minByOrNull { it.third }
        ?.first
}

private fun DrawScope.drawPhotorealCallouts(
    w: Float,
    h: Float,
    p: MetabolismTimePoint,
    layerMode: AnatomyLayerMode,
    selectedOrgan: AnatomyOrganId?
) {
    val leftX = w * 0.025f
    val rightX = w * 0.695f

    data class Spec(val organ: AnatomyOrganId, val title: String, val value: String, val alignLeft: Boolean, val boxY: Float, val customAnchor: Offset? = null)

    val specs = when (layerMode) {
        AnatomyLayerMode.DIGESTIVE -> listOf(
            Spec(AnatomyOrganId.LIVER, "Karaciğer", "%${p.liverGlycogenPct}", true, h * 0.305f),
            Spec(AnatomyOrganId.STOMACH, "Sindirim Yükü", "%${p.digestionLoadPct}", false, h * 0.305f),
            Spec(AnatomyOrganId.PANCREAS, "İnsülin", "${p.insulinUiu} µIU", false, h * 0.410f),
            Spec(AnatomyOrganId.INTESTINES, "Tokluk", "%${p.leptinPct}", true, h * 0.425f)
        )
        AnatomyLayerMode.CIRCULATORY -> listOf(
            Spec(AnatomyOrganId.LUNGS, "O₂ / Yağ ATP", "%${p.atpFatPct}", true, h * 0.220f),
            Spec(AnatomyOrganId.HEART, "Kan Şekeri", "${p.glucoseMgDl}", false, h * 0.225f),
            Spec(AnatomyOrganId.LIVER, "Keton", "${p.ketonesMmol} mmol", true, h * 0.380f),
            Spec(AnatomyOrganId.MUSCLES, "Enerji Hızı", "${p.kcalPerHour} kcal/s", false, h * 0.595f, Offset(w * 0.568f, h * 0.618f))
        )
        AnatomyLayerMode.MUSCLE_ENERGY -> listOf(
            Spec(AnatomyOrganId.LIVER, "Karaciğer", "%${p.liverGlycogenPct}", true, h * 0.310f),
            Spec(AnatomyOrganId.HEART, "ATP Glikoz", "%${p.atpGlucosePct}", false, h * 0.245f),
            Spec(AnatomyOrganId.MUSCLES, "Kas Glikojen", "%${p.muscleGlycogenPct}", true, h * 0.595f),
            Spec(AnatomyOrganId.LIVER, "Yağ Yakımı", "%${p.fatBurnPct}", false, h * 0.505f, Offset(w * 0.580f, h * 0.515f))
        )
        AnatomyLayerMode.HORMONE -> listOf(
            Spec(AnatomyOrganId.BRAIN, "Melatonin", "%${p.melatoninPct}", true, h * 0.088f),
            Spec(AnatomyOrganId.THYROID, "Termogenez", "${p.kcalPerHour} kcal/s", false, h * 0.165f),
            Spec(AnatomyOrganId.KIDNEYS, "Kortizol", "%${p.cortisolPct}", true, h * 0.365f),
            Spec(AnatomyOrganId.PANCREAS, "İnsülin", "${p.insulinUiu} µIU", false, h * 0.405f)
        )
        AnatomyLayerMode.ALL -> listOf(
            Spec(AnatomyOrganId.LIVER, "Karaciğer", "%${p.liverGlycogenPct}", true, h * 0.300f),
            Spec(AnatomyOrganId.STOMACH, "Sindirim", "%${p.digestionLoadPct}", false, h * 0.300f),
            Spec(AnatomyOrganId.KIDNEYS, "Kortizol", "%${p.cortisolPct}", true, h * 0.415f),
            Spec(AnatomyOrganId.PANCREAS, "İnsülin", "${p.insulinUiu} µIU", false, h * 0.415f),
            Spec(AnatomyOrganId.MUSCLES, "Kas Glikojen", "%${p.muscleGlycogenPct}", true, h * 0.595f),
            Spec(AnatomyOrganId.LIVER, "Yağ Yakımı", "%${p.fatBurnPct}", false, h * 0.595f, Offset(w * 0.578f, h * 0.518f))
        )
    }

    specs.forEach { sp ->
        val anchor = sp.customAnchor ?: photorealOrganAnchor(sp.organ, w, h)
        drawGlassCalloutBadge(
            anchor = anchor,
            boxPos = Offset(if (sp.alignLeft) leftX else rightX, sp.boxY),
            title = sp.title,
            value = sp.value,
            accent = sp.organ.accent,
            alignLeft = sp.alignLeft,
            highlighted = selectedOrgan == sp.organ
        )
    }
}

private fun DrawScope.drawGlassCalloutBadge(
    anchor: Offset,
    boxPos: Offset,
    title: String,
    value: String,
    accent: Color,
    alignLeft: Boolean,
    highlighted: Boolean
) {
    val boxW = (size.width * 0.28f).coerceIn(102f, 174f)
    val boxH = 50f
    val edgeX = if (alignLeft) boxPos.x + boxW else boxPos.x
    val midY = boxPos.y + boxH / 2f
    val elbowX = if (alignLeft) edgeX + 12f else edgeX - 12f

    drawPath(
        Path().apply {
            moveTo(anchor.x, anchor.y)
            lineTo(elbowX, midY)
            lineTo(edgeX, midY)
        },
        color = accent.copy(alpha = if (highlighted) 0.98f else 0.62f),
        style = Stroke(width = if (highlighted) 2.2f else 1.5f, join = StrokeJoin.Round)
    )
    drawCircle(color = accent, radius = if (highlighted) 5.0f else 3.8f, center = anchor)
    drawCircle(color = Color.White, radius = 1.8f, center = anchor)

    drawRoundRect(
        color = Color(0xFF0A1413).copy(alpha = if (highlighted) 0.94f else 0.80f),
        topLeft = boxPos,
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = accent.copy(alpha = if (highlighted) 0.95f else 0.48f),
        topLeft = boxPos,
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(if (highlighted) 2.0f else 1.2f)
    )
    val labelPaint = Paint().apply {
        color = android.graphics.Color.rgb(206, 222, 218)
        textSize = 17f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }
    val valPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 21.5f
        isAntiAlias = true
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    drawContext.canvas.nativeCanvas.drawText(title, boxPos.x + boxW / 2f, boxPos.y + 19f, labelPaint)
    drawContext.canvas.nativeCanvas.drawText(value, boxPos.x + boxW / 2f, boxPos.y + 42f, valPaint)
}
