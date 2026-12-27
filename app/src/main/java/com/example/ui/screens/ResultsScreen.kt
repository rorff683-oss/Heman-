package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RaceResult
import com.example.data.formatRaceTime
import com.example.data.ordinalSuffix
import com.example.ui.components.GlassChip
import com.example.ui.theme.ApexGold
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RedlinePrimary
import com.example.ui.theme.SteelMuted

@Composable
fun ResultsScreen(
    result: RaceResult?,
    onRaceAgain: () -> Unit,
    onNextTrack: () -> Unit,
    onOpenGarage: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onHome)
    val res = result ?: return

    val rankColor = when (res.position) {
        1 -> ApexGold
        2 -> Color(0xFFDDE6F5)
        3 -> Color(0xFFCD7F32)
        else -> NitroCyan
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianBg.copy(alpha = 0.88f),
                        Color(0xEE070B14),
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = rankColor,
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = ordinalSuffix(res.position),
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 48.sp,
                color = rankColor,
            )
            Text(
                text = "PLACE • ${res.track.displayName}",
                style = MaterialTheme.typography.labelLarge,
                color = SteelMuted,
            )

            if (res.isNewBestLap) {
                Spacer(Modifier.height(8.dp))
                GlassChip(text = "NEW BEST LAP RECORD!", accent = ApexGold)
            }

            Spacer(Modifier.height(18.dp))

            // Stats summary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SummaryBox("TOTAL TIME", formatRaceTime(res.totalTimeMs), IceWhite, Modifier.weight(1f))
                SummaryBox("BEST LAP", formatRaceTime(res.bestLapMs), NitroCyan, Modifier.weight(1f))
                SummaryBox("DRIFT PTS", "+${res.driftBonus}", ApexGold, Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))

            // Standings Table
            Surface(
                color = GlassScrim,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CarbonStroke),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CLASSIFICATION", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                    res.standings.forEach { s ->
                        Surface(
                            color = if (s.isPlayer) RedlinePrimary.copy(alpha = 0.22f) else CarbonElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = if (s.isPlayer) BorderStroke(1.dp, RedlinePrimary) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${s.position}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (s.position == 1) ApexGold else IceWhite,
                                    modifier = Modifier.width(24.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(s.color),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = s.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IceWhite,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = formatRaceTime(s.totalTimeMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SteelMuted,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Primary action buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRaceAgain,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("results_retry_button"),
                    border = BorderStroke(1.5.dp, CarbonStroke),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, tint = IceWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("RETRY", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                }
                Button(
                    onClick = onNextTrack,
                    modifier = Modifier.weight(1.3f).height(52.dp).testTag("results_next_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RedlinePrimary),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("NEXT TRACK", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.FastForward, contentDescription = null, tint = IceWhite, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = CarbonElevated,
                    shape = RoundedCornerShape(12.dp),
                    onClick = onOpenGarage,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("results_garage_button"),
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("GARAGE", style = MaterialTheme.typography.labelLarge, color = NitroCyan)
                    }
                }
                Surface(
                    color = CarbonElevated,
                    shape = RoundedCornerShape(12.dp),
                    onClick = onHome,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("results_home_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("MENU", style = MaterialTheme.typography.labelLarge, color = SteelMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = GlassScrim,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CarbonStroke),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SteelMuted)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        }
    }
}
