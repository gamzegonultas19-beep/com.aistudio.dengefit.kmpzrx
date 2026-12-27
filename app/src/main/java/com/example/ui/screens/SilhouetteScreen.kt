package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.domain.Gender
import com.example.domain.HealthCalculators
import com.example.ui.components.BodyOutfitColor
import com.example.ui.components.BodyTonePalette
import com.example.ui.components.BodyTouchZone
import com.example.ui.components.BodyViewMode
import com.example.ui.components.RealisticBodyVisualizer
import com.example.ui.components.SilhouetteRenderStyle
import com.example.ui.viewmodel.BodyDraft
import com.example.ui.viewmodel.DengeUiState
import kotlin.math.abs
import kotlin.math.roundToInt

private val silhouettePresets = listOf(
    "İnce Fit" to BodyDraft(85.0, 61.0, 91.0, 49.0, 25.0, 81.0),
    "Dengeli" to BodyDraft(92.0, 70.0, 98.0, 56.0, 28.5, 78.0),
    "Kum Saati" to BodyDraft(97.0, 64.0, 105.0, 59.0, 27.5, 78.0),
    "Armut" to BodyDraft(88.0, 68.0, 110.0, 63.0, 27.0, 77.0),
    "Atletik" to BodyDraft(96.0, 74.0, 95.0, 58.0, 32.0, 79.0),
    "Kıvrımlı" to BodyDraft(105.0, 86.0, 115.0, 66.0, 33.5, 76.0)
)

@Composable
fun SilhouetteScreen(
    state: DengeUiState,
    draft: BodyDraft,
    onUpdateDraft: ((BodyDraft) -> BodyDraft) -> Unit,
    onSaveSnapshot: (String) -> Unit,
    onDeleteSnapshot: (Long) -> Unit,
    onUpdateProfile: (UserProfile) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var tone by remember { mutableStateOf(BodyTonePalette.WHEAT) }
    var outfitColor by remember { mutableStateOf(BodyOutfitColor.SAGE) }
    var viewMode by remember { mutableStateOf(BodyViewMode.FRONT) }
    var renderStyle by remember { mutableStateOf(SilhouetteRenderStyle.MORPH_PHOTO) }
    var showTapeGuides by remember { mutableStateOf(true) }
    var showAthleticSuit by remember { mutableStateOf(true) }
    var showCompare by remember { mutableStateOf(false) }
    var showGoalPreview by remember { mutableStateOf(false) }
    var snapshotLabel by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Ölçüler, 1=Görünüm, 2=Geçmiş

    val gender = if (state.profile.gender.equals("MALE", ignoreCase = true)) Gender.MALE else Gender.FEMALE
    val analysis = remember(draft, state.profile.heightCm, gender) {
        HealthCalculators.analyzeBody(
            chestCm = draft.chestCm,
            waistCm = draft.waistCm,
            hipCm = draft.hipCm,
            heightCm = state.profile.heightCm,
            gender = gender
        )
    }

    val compareDraft = remember(showCompare, state.measurements) {
        if (showCompare && state.measurements.size >= 2) {
            val prev = state.measurements.last()
            BodyDraft(prev.chestCm, prev.waistCm, prev.hipCm, prev.thighCm, prev.armCm, prev.inseamCm)
        } else if (showCompare && state.measurements.isNotEmpty()) {
            val prev = state.measurements.first()
            BodyDraft(prev.chestCm, prev.waistCm, prev.hipCm, prev.thighCm, prev.armCm, prev.inseamCm)
        } else null
    }

    val goalDraft = remember(showGoalPreview, draft) {
        if (showGoalPreview) {
            draft.copy(
                chestCm = (draft.chestCm - 3.0).coerceAtLeast(72.0),
                waistCm = (draft.waistCm - 6.0).coerceAtLeast(56.0),
                hipCm = (draft.hipCm - 4.5).coerceAtLeast(80.0),
                thighCm = (draft.thighCm - 3.0).coerceAtLeast(42.0),
                armCm = (draft.armCm - 1.5).coerceAtLeast(22.0)
            )
        } else null
    }

    val handleZoneDrag: (BodyTouchZone, Float) -> Unit = { zone, deltaCm ->
        onUpdateDraft { cur ->
            when (zone) {
                BodyTouchZone.CHEST -> cur.copy(chestCm = (cur.chestCm + deltaCm).coerceIn(70.0, 130.0))
                BodyTouchZone.WAIST -> cur.copy(waistCm = (cur.waistCm + deltaCm).coerceIn(52.0, 120.0))
                BodyTouchZone.HIP -> cur.copy(hipCm = (cur.hipCm + deltaCm).coerceIn(76.0, 140.0))
                BodyTouchZone.THIGH -> cur.copy(thighCm = (cur.thighCm + deltaCm).coerceIn(40.0, 82.0))
            }
        }
    }

    val studioViewport: @Composable (Modifier) -> Unit = { vpMod ->
        Box(
            modifier = vpMod
                .background(Color(0xFFF3ECE1))
        ) {
            RealisticBodyVisualizer(
                measurements = draft,
                compareSnapshot = compareDraft,
                goalOverlay = goalDraft,
                gender = gender,
                heightCm = state.profile.heightCm,
                weightKg = state.profile.weightKg,
                tone = tone,
                outfitColor = outfitColor,
                viewMode = viewMode,
                renderStyle = renderStyle,
                showTapeGuides = showTapeGuides,
                showAthleticSuit = showAthleticSuit,
                onDragZoneDelta = if (gender == Gender.FEMALE && renderStyle == SilhouetteRenderStyle.MORPH_PHOTO) handleZoneDrag else null
            )

            // Body Shape floating pill top-left
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.90f),
                shadowElevation = 1.dp,
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
            ) {
                Text(
                    text = "${analysis.bodyShape} • ${HealthCalculators.formatDecimal(state.profile.weightKg)} kg",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Quick Front / Side flip pill top-right (always reachable!)
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        viewMode = if (viewMode == BodyViewMode.FRONT) BodyViewMode.SIDE else BodyViewMode.FRONT
                    }
                    .testTag("toggle_silhouette_view_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.FlipCameraAndroid, contentDescription = "Önden / Yandan değiştir", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (viewMode == BodyViewMode.FRONT) "Yandan" else "Önden",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Interactive touch hint bottom-left
            if (gender == Gender.FEMALE && renderStyle == SilhouetteRenderStyle.MORPH_PHOTO && !showCompare && !showGoalPreview) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Swipe, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Text(
                            "Fotoğraf üzerinde yatay sürükleyerek şekillendir",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            // Legend for Compare / Goal
            if (showCompare || showGoalPreview) {
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showCompare) {
                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.92f)) {
                            Text(
                                "--- Önceki Kayıt",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (showGoalPreview) {
                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.92f)) {
                            Text(
                                "--- Hedef Form",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val controlsPanel: @Composable (Modifier) -> Unit = { panelMod ->
        Surface(
            modifier = panelMod,
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                PrimaryTabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Ölçüler") },
                        modifier = Modifier.testTag("silhouette_tab_measures")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Görünüm") },
                        modifier = Modifier.testTag("silhouette_tab_appearance")
                    )
                    Tab(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        text = { Text("Geçmiş") },
                        modifier = Modifier.testTag("silhouette_tab_history")
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            // Active Highlighted Quick Form Presets
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Hızlı Form Profilleri", style = MaterialTheme.typography.titleSmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    silhouettePresets.forEach { (label, preset) ->
                                        val isMatched =
                                            abs(draft.chestCm - preset.chestCm) < 1.2 &&
                                                abs(draft.waistCm - preset.waistCm) < 1.2 &&
                                                abs(draft.hipCm - preset.hipCm) < 1.2
                                        FilterChip(
                                            selected = isMatched,
                                            onClick = { onUpdateDraft { preset } },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("preset_chip_${label.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // 6 Live Measurement Sliders (with +/- precision steppers!)
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MeasurementSlider("Göğüs Çevresi", draft.chestCm, 70f..130f) { v -> onUpdateDraft { it.copy(chestCm = v) } }
                                    MeasurementSlider("Bel Çevresi", draft.waistCm, 52f..120f) { v -> onUpdateDraft { it.copy(waistCm = v) } }
                                    MeasurementSlider("Kalça Çevresi", draft.hipCm, 76f..140f) { v -> onUpdateDraft { it.copy(hipCm = v) } }
                                    MeasurementSlider("Uyluk Çevresi", draft.thighCm, 40f..82f) { v -> onUpdateDraft { it.copy(thighCm = v) } }
                                    MeasurementSlider("Kol Çevresi", draft.armCm, 20f..48f) { v -> onUpdateDraft { it.copy(armCm = v) } }
                                    MeasurementSlider("İç Bacak Uzunluğu", draft.inseamCm, 60f..98f) { v -> onUpdateDraft { it.copy(inseamCm = v) } }
                                }
                            }

                            OutlinedTextField(
                                value = snapshotLabel,
                                onValueChange = { snapshotLabel = it },
                                label = { Text("Kayıt Notu (isteğe bağlı)") },
                                placeholder = { Text("Örn. 4. Hafta Kontrolü") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            Button(
                                onClick = {
                                    onSaveSnapshot(snapshotLabel.ifBlank { "Ölçüm Kaydı" })
                                    snapshotLabel = ""
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_measurement_button")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Bu Ölçümleri Kaydet")
                            }
                        }

                        1 -> {
                            // Model Mode & Gender
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Model Tipi & Cinsiyet", style = MaterialTheme.typography.titleSmall)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Gender.entries.forEach { g ->
                                            FilterChip(
                                                selected = gender == g,
                                                onClick = { onUpdateProfile(state.profile.copy(gender = g.name)) },
                                                label = { Text(g.label) },
                                                modifier = Modifier.testTag("silhouette_gender_${g.name.lowercase()}")
                                            )
                                        }
                                        if (gender == Gender.FEMALE) {
                                            SilhouetteRenderStyle.entries.forEach { st ->
                                                FilterChip(
                                                    selected = renderStyle == st,
                                                    onClick = { renderStyle = st },
                                                    label = { Text(st.label) },
                                                    modifier = Modifier.testTag("render_style_${st.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BodyViewMode.entries.forEach { m ->
                                            FilterChip(
                                                selected = viewMode == m,
                                                onClick = { viewMode = m },
                                                label = { Text(m.label) }
                                            )
                                        }
                                        if (gender == Gender.MALE || renderStyle == SilhouetteRenderStyle.SCULPT_3D) {
                                            FilterChip(
                                                selected = showAthleticSuit,
                                                onClick = { showAthleticSuit = !showAthleticSuit },
                                                label = { Text(if (showAthleticSuit) "Atletik Form" else "Stüdyo Model") }
                                            )
                                        }
                                    }
                                }
                            }

                            // Outfit Color Picker (works directly on the real studio photo!)
                            if (gender == Gender.FEMALE && renderStyle == SilhouetteRenderStyle.MORPH_PHOTO) {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Kıyafet Rengi", style = MaterialTheme.typography.titleSmall)
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            BodyOutfitColor.entries.forEach { c ->
                                                val sel = outfitColor == c
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clickable { outfitColor = c }
                                                        .testTag("outfit_color_${c.name.lowercase()}")
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .background(c.swatch)
                                                            .border(
                                                                width = if (sel) 3.dp else 1.dp,
                                                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                                shape = CircleShape
                                                            )
                                                    )
                                                    Spacer(Modifier.height(3.dp))
                                                    Text(
                                                        c.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Skin / Lighting Tone Picker
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Ten / Stüdyo Tonu", style = MaterialTheme.typography.titleSmall)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        BodyTonePalette.entries.forEach { p ->
                                            val selected = tone == p
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(p.skinMid)
                                                    .border(
                                                        width = if (selected) 3.dp else 1.dp,
                                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { tone = p }
                                            )
                                        }
                                    }
                                }
                            }

                            // Height & Weight Live Scaling
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Boy & Kilo (Profille Senkron)", style = MaterialTheme.typography.titleSmall)
                                    MeasurementSlider("Boy Uzunluğu", state.profile.heightCm, 145f..200f) { v ->
                                        onUpdateProfile(state.profile.copy(heightCm = v))
                                    }
                                    MeasurementSlider("Mevcut Kilo", state.profile.weightKg, 42f..130f, unit = "kg") { v ->
                                        onUpdateProfile(state.profile.copy(weightKg = v))
                                    }
                                }
                            }

                            // Overlays
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = showTapeGuides,
                                    onClick = { showTapeGuides = !showTapeGuides },
                                    leadingIcon = { Icon(Icons.Rounded.Straighten, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Ölçü Şeritleri") }
                                )
                                FilterChip(
                                    selected = showCompare,
                                    onClick = { showCompare = !showCompare },
                                    leadingIcon = { Icon(Icons.Rounded.CompareArrows, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Karşılaştır") }
                                )
                                FilterChip(
                                    selected = showGoalPreview,
                                    onClick = { showGoalPreview = !showGoalPreview },
                                    leadingIcon = { Icon(Icons.Rounded.TrackChanges, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Hedef Form") }
                                )
                            }
                        }

                        else -> {
                            // Health Ratios Card
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                    Text(analysis.bodyShape, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(analysis.shapeDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(12.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        RatioMetricTile("Bel / Kalça", "${analysis.waistToHipRatio}", analysis.whrStatus, Modifier.weight(1f))
                                        RatioMetricTile("Bel / Boy", "${analysis.waistToHeightRatio}", analysis.idealWaistHint, Modifier.weight(1f))
                                        RatioMetricTile("Tahmini Yağ", "%${analysis.estimatedBodyFatPct}", "Navy formülü", Modifier.weight(1f))
                                    }
                                }
                            }

                            Text("Kayıtlı Ölçüm Geçmişi", style = MaterialTheme.typography.titleMedium)
                            state.measurements.forEach { snap ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(snap.label, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    snap.dateKey,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateDraft {
                                                        BodyDraft(
                                                            chestCm = snap.chestCm,
                                                            waistCm = snap.waistCm,
                                                            hipCm = snap.hipCm,
                                                            thighCm = snap.thighCm,
                                                            armCm = snap.armCm,
                                                            inseamCm = snap.inseamCm
                                                        )
                                                    }
                                                }
                                            ) {
                                                Text("Yükle")
                                            }
                                            IconButton(onClick = { onDeleteSnapshot(snap.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Ölçümü sil")
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Göğüs ${HealthCalculators.formatDecimal(snap.chestCm)} · Bel ${HealthCalculators.formatDecimal(snap.waistCm)} · Kalça ${HealthCalculators.formatDecimal(snap.hipCm)} · Uyluk ${HealthCalculators.formatDecimal(snap.thighCm)} · Kol ${HealthCalculators.formatDecimal(snap.armCm)} · İç Bacak ${HealthCalculators.formatDecimal(snap.inseamCm)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth >= 600.dp) {
            // Canonical side-by-side layout on tablets / foldables / landscape
            Row(modifier = Modifier.fillMaxSize()) {
                studioViewport(Modifier.weight(0.52f).fillMaxHeight())
                controlsPanel(Modifier.weight(0.48f).fillMaxHeight())
            }
        } else {
            // Pinned top viewport on phones so the realistic silhouette stays LIVE while dragging sliders!
            Column(modifier = Modifier.fillMaxSize()) {
                studioViewport(Modifier.fillMaxWidth().weight(0.46f))
                controlsPanel(Modifier.fillMaxWidth().weight(0.54f))
            }
        }
    }
}

@Composable
private fun RatioMetricTile(label: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun MeasurementSlider(
    label: String,
    valueCm: Double,
    range: ClosedFloatingPointRange<Float>,
    unit: String = "cm",
    onChange: (Double) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onChange((valueCm - 0.5).coerceAtLeast(range.start.toDouble())) }
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "$label azalt", modifier = Modifier.size(18.dp))
                }
                Text(
                    "${HealthCalculators.formatDecimal(valueCm)} $unit",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { onChange((valueCm + 0.5).coerceAtMost(range.endInclusive.toDouble())) }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "$label artır", modifier = Modifier.size(18.dp))
                }
            }
        }
        Slider(
            value = valueCm.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { onChange((it * 2f).roundToInt() / 2.0) },
            valueRange = range
        )
    }
}
