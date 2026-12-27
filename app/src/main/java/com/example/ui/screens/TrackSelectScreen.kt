package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GamePreferences
import com.example.data.RaceMode
import com.example.data.TrackId
import com.example.data.formatRaceTime
import com.example.ui.components.GlassChip
import com.example.ui.theme.ApexGold
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RedlinePrimary
import com.example.ui.theme.SteelMuted

@Composable
fun TrackSelectScreen(
    prefs: GamePreferences,
    onSelectTrack: (TrackId) -> Unit,
    onSelectMode: (RaceMode) -> Unit,
    onStartRace: (TrackId) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A1020),
                        ObsidianBg,
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .background(CarbonElevated, RoundedCornerShape(12.dp))
                            .testTag("tracks_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = IceWhite,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("SELECT CIRCUIT", style = MaterialTheme.typography.titleLarge, color = IceWhite)
                        Text("3 LAPS • ${prefs.selectedCar.displayName}", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                    }
                }
            }

            // Race Mode Switcher (Grand Prix vs Time Trial)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RaceMode.entries.forEach { mode ->
                    val selected = prefs.selectedMode == mode
                    Surface(
                        color = if (selected) NitroCyan.copy(alpha = 0.2f) else CarbonElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, if (selected) NitroCyan else CarbonStroke),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { onSelectMode(mode) }
                            .testTag("mode_${mode.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) NitroCyan else SteelMuted,
                            )
                        }
                    }
                }
            }

            // Track cards list
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(TrackId.entries, key = { it.id }) { track ->
                    val selected = track == prefs.selectedTrack
                    val bestMs = prefs.bestLapTimesMs[track.id] ?: 0L
                    TrackCard(
                        track = track,
                        selected = selected,
                        bestLapMs = bestMs,
                        onSelect = { onSelectTrack(track) },
                        onPlay = { onStartRace(track) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackCard(
    track: TrackId,
    selected: Boolean,
    bestLapMs: Long,
    onSelect: () -> Unit,
    onPlay: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(track.previewRes) else null
    val diffColor = when (track.difficulty) {
        "EASY" -> Color(0xFF00E676)
        "MEDIUM" -> ApexGold
        else -> RedlinePrimary
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CarbonElevated,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) RedlinePrimary else CarbonStroke),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("track_card_${track.id}"),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            AsyncImage(
                model = track.previewRes,
                contentDescription = stringResource(R.string.cd_track_preview),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)),
            )

            // Gradient scrim for crisp readable overlay text
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x66060A14),
                                Color(0x22060A14),
                                Color(0xEE070B16),
                            )
                        )
                    )
            )

            // Top badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlassChip(text = track.difficulty, accent = diffColor)
                GlassChip(text = track.lengthLabel, accent = IceWhite)
            }

            // Bottom title + PB + Play CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(14.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.location, style = MaterialTheme.typography.labelSmall, color = NitroCyan)
                    Text(track.displayName, style = MaterialTheme.typography.headlineLarge, color = IceWhite)
                    if (bestLapMs > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 3.dp),
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = ApexGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "BEST ${formatRaceTime(bestLapMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ApexGold,
                            )
                        }
                    }
                }
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = RedlinePrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("track_play_${track.id}"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = IceWhite, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("RACE", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                }
            }
        }
    }
}
