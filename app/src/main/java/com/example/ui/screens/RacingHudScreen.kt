package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GamePreferences
import com.example.data.HudSnapshot
import com.example.data.formatRaceTime
import com.example.data.ordinalSuffix
import com.example.ui.components.GlassChip
import com.example.ui.components.RpmTachometer
import com.example.ui.components.SpeedLinesOverlay
import com.example.ui.components.TrackMiniMap
import com.example.ui.theme.ApexGold
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RedlinePrimary
import com.example.ui.theme.SteelMuted

@Composable
fun RacingHudScreen(
    hud: HudSnapshot,
    prefs: GamePreferences,
    miniMapOutline: List<Pair<Float, Float>>,
    onSteerLeft: (Boolean) -> Unit,
    onSteerRight: (Boolean) -> Unit,
    onBrake: (Boolean) -> Unit,
    onGas: (Boolean) -> Unit,
    onNitro: (Boolean) -> Unit,
    onCycleCamera: () -> Unit,
    onToggleSound: () -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuitToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        onSetPaused(!hud.isPaused)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Radial high-speed & nitro streaks
        SpeedLinesOverlay(
            intensity = hud.speedLinesIntensity,
            isNitro = hud.isNitroActive,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // TOP HUD: Position / Lap / Timer / Mini-map / Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Position badge
                        Surface(
                            color = GlassScrim,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, if (hud.position == 1) ApexGold else CarbonStroke),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Text(
                                    text = ordinalSuffix(hud.position),
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    color = if (hud.position == 1) ApexGold else IceWhite,
                                )
                                Text(
                                    text = " /${hud.totalRacers}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SteelMuted,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                        }

                        // Lap counter
                        Surface(
                            color = GlassScrim,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CarbonStroke),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("LAP", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                                Text(
                                    "${hud.lap}/${hud.totalLaps}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IceWhite,
                                )
                            }
                        }
                    }

                    // Live timer
                    GlassChip(text = formatRaceTime(hud.raceTimeMs), accent = NitroCyan)
                }

                // Right top cluster: Mini-map + compact icon actions
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = onCycleCamera,
                            modifier = Modifier
                                .background(GlassScrim, RoundedCornerShape(12.dp))
                                .testTag("hud_camera_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = stringResource(R.string.cd_camera),
                                tint = IceWhite,
                            )
                        }
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .background(GlassScrim, RoundedCornerShape(12.dp))
                                .testTag("hud_mute_button"),
                        ) {
                            Icon(
                                imageVector = if (prefs.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = stringResource(R.string.cd_mute),
                                tint = if (prefs.soundEnabled) IceWhite else SteelMuted,
                            )
                        }
                        IconButton(
                            onClick = { onSetPaused(true) },
                            modifier = Modifier
                                .background(GlassScrim, RoundedCornerShape(12.dp))
                                .testTag("hud_pause_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = IceWhite,
                            )
                        }
                    }

                    TrackMiniMap(outline = miniMapOutline, dots = hud.racerDots)
                }
            }

            // CENTER ALERTS: Countdown lights, GO!, Final Lap, Drift Score, Wrong Way
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (hud.countdownValue in 1..3) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Start gantry lights
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .background(GlassScrim, RoundedCornerShape(18.dp))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            for (light in 3 downTo 1) {
                                val lit = light >= hud.countdownValue
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (lit) RedlinePrimary else Color(0xFF2B3140))
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${hud.countdownValue}",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 64.sp,
                            color = IceWhite,
                        )
                    }
                } else if (hud.countdownValue == 0) {
                    Text(
                        text = "GO!",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 62.sp,
                        letterSpacing = 6.sp,
                        color = EmeraldGo,
                    )
                } else if (hud.wrongWay) {
                    GlassChip(text = "WRONG WAY!", accent = RedlinePrimary)
                } else if (hud.finalLapFlash) {
                    Surface(
                        color = RedlinePrimary.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "FINAL LAP",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IceWhite,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                } else if (hud.isDrifting && hud.currentDriftPoints > 20) {
                    Surface(
                        color = GlassScrim,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, ApexGold),
                    ) {
                        Text(
                            text = "DRIFT +${hud.currentDriftPoints}",
                            style = MaterialTheme.typography.titleLarge,
                            color = ApexGold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // BOTTOM INSTRUMENT & CONTROLS DECK
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // LEFT: Ergonomic Steer pads (still usable as backup if Tilt is ON)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HoldControlButton(
                        contentDesc = stringResource(R.string.cd_steer_left),
                        tag = "btn_steer_left",
                        onPressChange = onSteerLeft,
                        modifier = Modifier.size(66.dp),
                        accent = IceWhite,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = IceWhite,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    HoldControlButton(
                        contentDesc = stringResource(R.string.cd_steer_right),
                        tag = "btn_steer_right",
                        onPressChange = onSteerRight,
                        modifier = Modifier.size(66.dp),
                        accent = IceWhite,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = IceWhite,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }

                // CENTER: Sleek RPM Arc Tachometer + Digital Speedometer
                RpmTachometer(
                    speedKmh = hud.speedKmh,
                    gear = hud.gear,
                    rpm = hud.rpmNormalized,
                    nitro = hud.nitroNormalized,
                    isNitroActive = hud.isNitroActive,
                )

                // RIGHT: Nitro Boost + Brake/Drift (+ Gas pedal when auto-gas OFF)
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Pulsing Nitro Boost button
                    val nitroReady = hud.nitroNormalized > 0.12f
                    HoldControlButton(
                        contentDesc = stringResource(R.string.cd_nitro),
                        tag = "btn_nitro",
                        onPressChange = onNitro,
                        modifier = Modifier.width(86.dp).height(54.dp),
                        accent = if (nitroReady) NitroCyan else SteelMuted,
                        fillBrush = if (nitroReady) {
                            Brush.horizontalGradient(listOf(Color(0xBB0077FF), Color(0xDD00E5FF)))
                        } else null,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = if (nitroReady) IceWhite else SteelMuted,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "NOS",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (nitroReady) IceWhite else SteelMuted,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HoldControlButton(
                            contentDesc = stringResource(R.string.cd_brake),
                            tag = "btn_brake",
                            onPressChange = onBrake,
                            modifier = Modifier.width(if (prefs.autoGas) 86.dp else 64.dp).height(58.dp),
                            accent = RedlinePrimary,
                            fillBrush = Brush.verticalGradient(listOf(Color(0xAAFF2E4C), Color(0xCC990C24))),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(
                                text = if (prefs.autoGas) "DRIFT" else "BRK",
                                style = MaterialTheme.typography.labelLarge,
                                color = IceWhite,
                            )
                        }
                        if (!prefs.autoGas) {
                            HoldControlButton(
                                contentDesc = stringResource(R.string.cd_gas),
                                tag = "btn_gas",
                                onPressChange = onGas,
                                modifier = Modifier.width(64.dp).height(58.dp),
                                accent = EmeraldGo,
                                fillBrush = Brush.verticalGradient(listOf(Color(0xAA00C853), Color(0xCC007E33))),
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Text("GAS", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                            }
                        }
                    }
                }
            }
        }

        // PAUSE OVERLAY
        AnimatedVisibility(
            visible = hud.isPaused,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB050811)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, CarbonStroke),
                    modifier = Modifier.padding(24.dp).width(310.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.displayMedium, color = IceWhite)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${prefs.selectedTrack.displayName} • LAP ${hud.lap}/${hud.totalLaps}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NitroCyan,
                        )
                        Spacer(Modifier.height(20.dp))

                        Button(
                            onClick = { onSetPaused(false) },
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pause_resume_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = RedlinePrimary),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = IceWhite)
                            Spacer(Modifier.width(6.dp))
                            Text("RESUME", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button"),
                            border = BorderStroke(1.dp, CarbonStroke),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = IceWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("RESTART RACE", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_button"),
                            border = BorderStroke(1.dp, CarbonStroke),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CONTROLS & AUDIO", style = MaterialTheme.typography.labelLarge, color = NitroCyan)
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = CarbonElevated,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_quit_button"),
                            onClick = onQuitToHome,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("EXIT TO MENU", style = MaterialTheme.typography.labelLarge, color = SteelMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Multi-touch safe press-and-hold racing button using pointerInput so players can steer,
 * drift, and fire Nitro simultaneously with instant tactile feedback.
 */
@Composable
private fun HoldControlButton(
    contentDesc: String,
    tag: String,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = IceWhite,
    fillBrush: Brush? = null,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
    content: @Composable () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (fillBrush != null) {
                    fillBrush
                } else {
                    Brush.verticalGradient(
                        listOf(
                            if (pressed) accent.copy(alpha = 0.45f) else Color(0x88101829),
                            if (pressed) accent.copy(alpha = 0.25f) else Color(0xAA080D18),
                        )
                    )
                }
            )
            .then(
                Modifier.background(
                    if (pressed) Color.White.copy(alpha = 0.2f) else Color.Transparent,
                    shape,
                )
            )
            .semantics { contentDescription = contentDesc }
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChange(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = Color.Transparent,
            shape = shape,
            border = BorderStroke(
                width = if (pressed) 2.2.dp else 1.3.dp,
                color = if (pressed) accent else accent.copy(alpha = 0.52f),
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}
