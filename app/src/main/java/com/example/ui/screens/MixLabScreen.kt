package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioDspSettings
import com.example.data.model.ListeningInsights
import com.example.data.model.Track
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.VinylAmber

private val mixMoods = listOf(
    "Electronic", "Lo-Fi", "Chill", "Hip-Hop/Rap", "Ambient", "Jazz", "Rock", "Pop", "Focus", "Indie"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MixLabScreen(
    insights: ListeningInsights,
    dsp: AudioDspSettings,
    mixTracks: List<Track>,
    isBuildingMix: Boolean,
    currentTrackId: String?,
    downloadProgress: Map<String, Float>,
    onBuildMix: (Set<String>, Boolean, Boolean) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onOpenEqualizer: () -> Unit,
    contentPadding: PaddingValues
) {
    var selectedMoods by remember { mutableStateOf(setOf("Electronic", "Lo-Fi")) }
    var includeLocal by remember { mutableStateOf(true) }
    var includeOnline by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mix_lab_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Mix Lab & Insights", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Blend local + streaming mixes, tune AutoEQ, and track private listening stats",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Studio Audio DSP & AutoEQ Launcher Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(ElectricViolet.copy(alpha = 0.6f), AcousticCyan.copy(alpha = 0.4f))),
                        RoundedCornerShape(20.dp)
                    )
                    .clickable(onClick = onOpenEqualizer)
                    .testTag("mixlab_open_eq_card"),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(ElectricViolet, AcousticCyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Equalizer, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("10-Band EQ & AutoEQ Catalog", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (dsp.eqEnabled) "Active: ${dsp.activeProfileName} · Bass ${dsp.bassBoostStrength / 10}%"
                            else "Tap to select headphone AutoEQ or tune 10-band curve",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (dsp.eqEnabled) AcousticCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Smart Unified Mix Builder Card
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricViolet)
                        Text("Smart Mix Builder", style = MaterialTheme.typography.titleLarge)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        mixMoods.forEach { mood ->
                            val selected = selectedMoods.contains(mood)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedMoods = if (selected && selectedMoods.size > 1) selectedMoods - mood
                                    else selectedMoods + mood
                                },
                                label = { Text(mood) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Blend Local & Saved Library", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = includeLocal, onCheckedChange = { includeLocal = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Blend Online Discovery", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = includeOnline, onCheckedChange = { includeOnline = it })
                    }

                    Button(
                        onClick = { onBuildMix(selectedMoods, includeLocal, includeOnline) },
                        enabled = !isBuildingMix,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("build_smart_mix_btn")
                    ) {
                        if (isBuildingMix) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Crafting Mix...")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate & Play Unified Mix")
                        }
                    }
                }
            }
        }

        if (mixTracks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Active Smart Mix",
                    subtitle = "${mixTracks.size} tracks blended across sources"
                )
            }
            itemsIndexed(mixTracks.take(8), key = { _, t -> "mix_${t.id}" }) { index, track ->
                TrackRowItem(
                    track = track,
                    isPlayingCurrent = track.id == currentTrackId,
                    downloadProgress = downloadProgress[track.id],
                    onClick = { onPlayTracks(mixTracks, index) },
                    onMoreClick = { onTrackMoreClick(track) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        // Local Private Listening Insights Section
        item {
            SectionHeader(
                title = "Listening Insights",
                subtitle = "Stored 100% locally on your device · Zero telemetry"
            )
        }

        item {
            val totalMinutes = (insights.totalListenMs / 60_000L).toInt()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InsightMetricTile(
                    icon = Icons.Filled.Schedule,
                    value = "${totalMinutes}m",
                    label = "Listen Time",
                    accent = ElectricViolet,
                    modifier = Modifier.weight(1f)
                )
                InsightMetricTile(
                    icon = Icons.Filled.Headphones,
                    value = "${insights.totalPlays}",
                    label = "Total Plays",
                    accent = AcousticCyan,
                    modifier = Modifier.weight(1f)
                )
                InsightMetricTile(
                    icon = Icons.Filled.BarChart,
                    value = "${insights.uniqueArtists}",
                    label = "Top Artists",
                    accent = VinylAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Genre Distribution Bars
        if (insights.topGenres.isNotEmpty()) {
            item {
                val maxPlays = insights.topGenres.maxOf { it.playCount }.coerceAtLeast(1)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Genre Distribution", style = MaterialTheme.typography.titleMedium)
                        insights.topGenres.forEachIndexed { idx, stat ->
                            val barAccent = when (idx % 4) {
                                0 -> ElectricViolet
                                1 -> AcousticCyan
                                2 -> VinylAmber
                                else -> SignalEmerald
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(stat.genre, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${stat.playCount} plays",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = barAccent
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { stat.playCount.toFloat() / maxPlays.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = barAccent,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Artists
        if (insights.topArtists.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Top Artists", style = MaterialTheme.typography.titleMedium)
                        insights.topArtists.take(5).forEachIndexed { idx, artistStat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "#${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (idx == 0) VinylAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(artistStat.artist, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    "${artistStat.playCount} plays",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AcousticCyan
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Played Tracks
        if (insights.topTracks.isNotEmpty()) {
            item {
                SectionHeader(title = "Most Played Tracks")
            }
            itemsIndexed(insights.topTracks.take(5), key = { _, t -> "top_${t.id}" }) { index, track ->
                TrackRowItem(
                    track = track,
                    isPlayingCurrent = track.id == currentTrackId,
                    downloadProgress = downloadProgress[track.id],
                    rankNumber = index + 1,
                    onClick = { onPlayTracks(insights.topTracks, index) },
                    onMoreClick = { onTrackMoreClick(track) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun InsightMetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
