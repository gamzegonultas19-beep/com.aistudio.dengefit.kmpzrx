package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.domain.Gender
import com.example.domain.HealthCalculators
import com.example.ui.components.BodyTonePalette
import com.example.ui.components.BodyViewMode
import com.example.ui.components.RealisticBodyVisualizer
import com.example.ui.viewmodel.BodyDraft
import com.example.ui.viewmodel.DengeUiState
import kotlin.math.roundToInt

@Composable
fun SilhouetteScreen(
    state: DengeUiState,
    draft: BodyDraft,
    onUpdateDraft: ((BodyDraft) -> BodyDraft) -> Unit,
    onSaveSnapshot: (String) -> Unit,
    onDeleteSnapshot: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var tone by remember { mutableStateOf(BodyTonePalette.WHEAT) }
    var viewMode by remember { mutableStateOf(BodyViewMode.FRONT) }
    var showTapeGuides by remember { mutableStateOf(true) }
    var showAthleticSuit by remember { mutableStateOf(true) }
    var showCompare by remember { mutableStateOf(false) }
    var showGoalPreview by remember { mutableStateOf(false) }
    var snapshotLabel by remember { mutableStateOf("") }

    val gender = runCatching { Gender.valueOf(state.profile.gender) }.getOrDefault(Gender.FEMALE)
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

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text("Gerçekçi Vücut Silüeti", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Göğüs, bel, kalça, uyluk, kol ve iç bacak uzunluğunuzla anlık 3D gölgeli anatomik model.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Realistic Studio Visualizer Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(3f / 4f)
                                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                        ) {
                            RealisticBodyVisualizer(
                                measurements = draft,
                                compareSnapshot = compareDraft,
                                goalOverlay = goalDraft,
                                gender = gender,
                                heightCm = state.profile.heightCm,
                                tone = tone,
                                viewMode = viewMode,
                                showTapeGuides = showTapeGuides,
                                showAthleticSuit = showAthleticSuit
                            )

                            // Body Shape floating badge top-left
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                            ) {
                                Text(
                                    text = "Vücut Tipi: ${analysis.bodyShape}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }

                            // Legend for Compare / Goal
                            if (showCompare || showGoalPreview) {
                                Row(
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (showCompare) {
                                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.88f)) {
                                            Text(
                                                "--- Önceki Kayıt",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (showGoalPreview) {
                                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.88f)) {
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

                        // Controls Bar below Canvas
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Front / Side + Toggle Chips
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
                                    label = { Text("Hedef") }
                                )
                                if (gender == Gender.MALE) {
                                    FilterChip(
                                        selected = showAthleticSuit,
                                        onClick = { showAthleticSuit = !showAthleticSuit },
                                        label = { Text(if (showAthleticSuit) "Atletik Form" else "Stüdyo Model") }
                                    )
                                }
                            }

                            // Realistic Skin/Studio Tone Selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Görsel Ton:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BodyTonePalette.entries.forEach { p ->
                                        val selected = tone == p
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(p.skinMid)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                    shape = CircleShape
                                                )
                                                .clickable { tone = p }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Health Ratios Card
            item {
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
            }

            // 6 Measurement Sliders Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("Vücut Ölçümleriniz (cm)", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Kaydırıcıları hareket ettirdiğinizde modelin oranları eş zamanlı güncellenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))

                        MeasurementSlider("Göğüs Çevresi", draft.chestCm, 70f..130f) { v -> onUpdateDraft { it.copy(chestCm = v) } }
                        MeasurementSlider("Bel Çevresi", draft.waistCm, 52f..120f) { v -> onUpdateDraft { it.copy(waistCm = v) } }
                        MeasurementSlider("Kalça Çevresi", draft.hipCm, 76f..140f) { v -> onUpdateDraft { it.copy(hipCm = v) } }
                        MeasurementSlider("Uyluk Çevresi", draft.thighCm, 40f..82f) { v -> onUpdateDraft { it.copy(thighCm = v) } }
                        MeasurementSlider("Kol Çevresi", draft.armCm, 20f..48f) { v -> onUpdateDraft { it.copy(armCm = v) } }
                        MeasurementSlider("İç Bacak Uzunluğu", draft.inseamCm, 60f..98f) { v -> onUpdateDraft { it.copy(inseamCm = v) } }

                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = snapshotLabel,
                            onValueChange = { snapshotLabel = it },
                            label = { Text("Kayıt Notu (isteğe bağlı)") },
                            placeholder = { Text("Örn. 4. Hafta Kontrolü") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onSaveSnapshot(snapshotLabel.ifBlank { "Ölçüm Kaydı" })
                                snapshotLabel = ""
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_measurement_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Bu Ölçümleri Kaydet")
                        }
                    }
                }
            }

            // Saved Snapshot History
            item {
                Text("Kayıtlı Ölçüm Geçmişi", style = MaterialTheme.typography.headlineMedium)
            }

            items(state.measurements, key = { it.id }) { snap ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(snap.label, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    snap.dateKey,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Göğüs ${HealthCalculators.formatDecimal(snap.chestCm)} · Bel ${HealthCalculators.formatDecimal(snap.waistCm)} · Kalça ${HealthCalculators.formatDecimal(snap.hipCm)} · Uyluk ${HealthCalculators.formatDecimal(snap.thighCm)} · Kol ${HealthCalculators.formatDecimal(snap.armCm)} · İç Bacak ${HealthCalculators.formatDecimal(snap.inseamCm)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteSnapshot(snap.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Ölçümü sil")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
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
    onChange: (Double) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                "${HealthCalculators.formatDecimal(valueCm)} cm",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = valueCm.toFloat(),
            onValueChange = { onChange((it * 2f).roundToInt() / 2.0) },
            valueRange = range
        )
    }
}
