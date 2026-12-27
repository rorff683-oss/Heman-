package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GamePreferences
import com.example.data.formatRaceTime
import com.example.ui.components.GlassChip
import com.example.ui.theme.ApexGold
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RedlinePrimary
import com.example.ui.theme.SteelMuted

@Composable
fun HomeScreen(
    prefs: GamePreferences,
    onRaceNow: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenTracks: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianBg.copy(alpha = 0.80f),
                        Color.Transparent,
                        Color.Transparent,
                        ObsidianBg.copy(alpha = 0.90f),
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        // Top header bar with title & stats
        Column(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassChip(text = "${prefs.selectedCar.category} SERIES", accent = NitroCyan)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = GlassScrim,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ApexGold.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = ApexGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "${prefs.totalWins} WINS",
                                style = MaterialTheme.typography.labelMedium,
                                color = IceWhite,
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .background(GlassScrim, RoundedCornerShape(12.dp))
                            .testTag("home_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = IceWhite,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "APEX",
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 44.sp,
                letterSpacing = 6.sp,
                color = IceWhite,
                lineHeight = 44.sp,
            )
            Text(
                text = "VELOCITY",
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                letterSpacing = 7.sp,
                color = RedlinePrimary,
                lineHeight = 32.sp,
            )
            Text(
                text = "3D MOTORSPORT CHAMPIONSHIP",
                style = MaterialTheme.typography.labelMedium,
                color = SteelMuted,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        // Bottom command deck floating cleanly beneath the live 3D spinning supercar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Selected Car & Track summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = GlassScrim,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CarbonStroke),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenGarage)
                        .testTag("home_garage_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = stringResource(R.string.cd_garage),
                            tint = prefs.selectedLivery.color,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("GARAGE", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                            Text(prefs.selectedCar.displayName, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        }
                    }
                }

                Surface(
                    color = GlassScrim,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CarbonStroke),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenTracks)
                        .testTag("home_track_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = NitroCyan,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("CIRCUIT", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                            Text(prefs.selectedTrack.displayName, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        }
                    }
                }
            }

            // Personal best strip
            val best = prefs.bestLapTimesMs[prefs.selectedTrack.id] ?: 0L
            if (best > 0L) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = ApexGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "BEST LAP  ${formatRaceTime(best)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ApexGold,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Primary RACE NOW CTA
            Button(
                onClick = onRaceNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("race_now_button"),
                colors = ButtonDefaults.buttonColors(containerColor = RedlinePrimary),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = IceWhite,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "RACE NOW",
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    letterSpacing = 2.sp,
                    color = IceWhite,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = GlassScrim,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable(onClick = onOpenTracks)
                        .testTag("home_tracks_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("CIRCUITS", style = MaterialTheme.typography.labelLarge, color = NitroCyan)
                    }
                }
                Surface(
                    color = GlassScrim,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CarbonStroke),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable(onClick = onOpenGarage)
                        .testTag("home_garage_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("GARAGE", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                    }
                }
            }
        }
    }
}
