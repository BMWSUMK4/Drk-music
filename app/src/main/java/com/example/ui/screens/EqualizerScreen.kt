package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AutoEqCatalog
import com.example.data.model.AudioDspSettings
import com.example.data.model.AutoEqProfile
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.VinylAmber
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    dsp: AudioDspSettings,
    customPresets: List<AutoEqProfile>,
    onClose: () -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onUpdateBand: (Int, Float) -> Unit,
    onApplyProfile: (AutoEqProfile) -> Unit,
    onSetPreamp: (Float) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetVirtualizer: (Int) -> Unit,
    onSetLoudnessNorm: (Boolean) -> Unit,
    onSetGapless: (Boolean) -> Unit,
    onSetCrossfade: (Int) -> Unit,
    onResetFlat: () -> Unit,
    onSaveCustomPreset: (String) -> Unit
) {
    BackHandler { onClose() }

    var headphoneQuery by remember { mutableStateOf("") }
    var showSaveDialog by remember { mutableStateOf(false) }

    val filteredHeadphones = remember(headphoneQuery) {
        if (headphoneQuery.isBlank()) AutoEqCatalog.headphoneProfiles
        else {
            val q = headphoneQuery.trim().lowercase()
            AutoEqCatalog.headphoneProfiles.filter {
                it.name.lowercase().contains(q) ||
                    it.brand.lowercase().contains(q) ||
                    it.type.lowercase().contains(q)
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("equalizer_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("eq_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Equalizer & AutoEQ", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = dsp.activeProfileName,
                            style = MaterialTheme.typography.labelMedium,
                            color = AcousticCyan
                        )
                    }
                    IconButton(onClick = { showSaveDialog = true }) {
                        Icon(Icons.Filled.Save, contentDescription = "Save Preset", tint = AcousticCyan)
                    }
                    IconButton(onClick = onResetFlat) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset Flat")
                    }
                    Switch(
                        checked = dsp.eqEnabled,
                        onCheckedChange = onSetEqEnabled,
                        modifier = Modifier.padding(end = 8.dp).testTag("eq_master_switch")
                    )
                }
            }

            // Live 10-Band Frequency Curve Visualizer
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("10-Band Acoustic Curve", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Preamp %+.1f dB".format(dsp.preampDb),
                                style = MaterialTheme.typography.labelMedium,
                                color = VinylAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        EqCurveCanvas(
                            bandsDb = dsp.bandsDb,
                            enabled = dsp.eqEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        )
                    }
                }
            }

            // Studio & Custom Presets Strip
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(customPresets + AutoEqCatalog.builtInPresets, key = { it.id }) { preset ->
                        FilterChip(
                            selected = dsp.activeProfileId == preset.id,
                            onClick = { onApplyProfile(preset) },
                            label = { Text(preset.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            // 10-Band Precision Sliders
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("10-Band Graphic Equalizer", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        dsp.bandsDb.forEachIndexed { idx, gainDb ->
                            val freqLabel = AutoEqCatalog.frequencyLabels.getOrElse(idx) { "" }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${freqLabel}Hz",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AcousticCyan,
                                    modifier = Modifier.width(48.dp)
                                )
                                Slider(
                                    value = gainDb,
                                    onValueChange = { onUpdateBand(idx, it) },
                                    valueRange = -12f..12f,
                                    enabled = dsp.eqEnabled,
                                    colors = SliderDefaults.colors(
                                        thumbColor = ElectricViolet,
                                        activeTrackColor = ElectricViolet
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "%+.1f".format(gainDb),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (gainDb > 0.2f) SignalEmerald else if (gainDb < -0.2f) VinylAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(44.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bass Boost, Virtualizer, Preamp, Normalization & Crossfade
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Pro Audio DSP & Playback Engine", style = MaterialTheme.typography.titleMedium)

                        DspSliderRow(
                            label = "Preamp Gain",
                            valueLabel = "%+.1f dB".format(dsp.preampDb),
                            value = dsp.preampDb,
                            range = -12f..12f,
                            enabled = dsp.eqEnabled,
                            onValueChange = onSetPreamp
                        )
                        DspSliderRow(
                            label = "Bass Boost",
                            valueLabel = "${dsp.bassBoostStrength / 10}%",
                            value = dsp.bassBoostStrength.toFloat(),
                            range = 0f..1000f,
                            enabled = dsp.eqEnabled,
                            onValueChange = { onSetBassBoost(it.roundToInt()) }
                        )
                        DspSliderRow(
                            label = "3D Virtualizer",
                            valueLabel = "${dsp.virtualizerStrength / 10}%",
                            value = dsp.virtualizerStrength.toFloat(),
                            range = 0f..1000f,
                            enabled = dsp.eqEnabled,
                            onValueChange = { onSetVirtualizer(it.roundToInt()) }
                        )
                        DspSliderRow(
                            label = "Crossfade",
                            valueLabel = if (dsp.crossfadeSeconds == 0) "Off" else "${dsp.crossfadeSeconds}s",
                            value = dsp.crossfadeSeconds.toFloat(),
                            range = 0f..12f,
                            enabled = true,
                            onValueChange = { onSetCrossfade(it.roundToInt()) }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Loudness Normalization", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Keep perceived volume consistent across tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = dsp.loudnessNormalization, onCheckedChange = onSetLoudnessNorm)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Gapless Playback", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Zero silence between consecutive album tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = dsp.gaplessPlayback, onCheckedChange = onSetGapless)
                        }
                    }
                }
            }

            // AutoEQ Headphone Correction Catalog
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Headphones, contentDescription = null, tint = AcousticCyan)
                        Text("AutoEQ Headphone Profiles", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "Harman-target acoustic correction curves for headphones & IEMs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = headphoneQuery,
                        onValueChange = { headphoneQuery = it },
                        placeholder = { Text("Search Sony, AirPods, Sennheiser, Moondrop...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("autoeq_search_input")
                    )
                }
            }

            items(filteredHeadphones, key = { it.id }) { profile ->
                val isSelected = dsp.activeProfileId == profile.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (isSelected) 1.5.dp else 0.dp,
                            color = if (isSelected) ElectricViolet else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onApplyProfile(profile) },
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${profile.brand} · ${profile.type} · Preamp ${profile.preampDb} dB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (isSelected) "ACTIVE" else "APPLY",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) SignalEmerald else AcousticCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom EQ Preset") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (presetName.isNotBlank()) {
                        onSaveCustomPreset(presetName)
                        showSaveDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun EqCurveCanvas(
    bandsDb: List<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        // Zero dB reference line
        drawLine(
            color = Color.White.copy(alpha = 0.14f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )

        if (bandsDb.isEmpty()) return@Canvas
        val stepX = size.width / (bandsDb.size - 1).coerceAtLeast(1)
        val points = bandsDb.mapIndexed { idx, db ->
            val x = idx * stepX
            val normalized = (db / 12f).coerceIn(-1f, 1f)
            val y = midY - (normalized * (size.height * 0.42f))
            Offset(x, y)
        }

        val strokePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }

        val lineColor = if (enabled) ElectricViolet else Color.Gray
        val accentColor = if (enabled) AcousticCyan else Color.DarkGray

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.34f), Color.Transparent)
            )
        )
        drawPath(
            path = strokePath,
            brush = Brush.horizontalGradient(listOf(lineColor, accentColor)),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(color = accentColor, radius = 3.5.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun DspSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = AcousticCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = AcousticCyan,
                activeTrackColor = AcousticCyan
            )
        )
    }
}
