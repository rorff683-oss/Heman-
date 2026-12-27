package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CarModelType
import com.example.data.GamePreferences
import com.example.data.LiveryColor
import com.example.ui.components.GlassChip
import com.example.ui.components.StatBarRow
import com.example.ui.theme.ApexGold
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RedlinePrimary
import com.example.ui.theme.SteelMuted

@Composable
fun GarageScreen(
    prefs: GamePreferences,
    onSelectCar: (CarModelType) -> Unit,
    onSelectLivery: (LiveryColor) -> Unit,
    onRotateShowroom: (Float) -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    onRaceNow: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val car = prefs.selectedCar

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianBg.copy(alpha = 0.72f),
                        Color.Transparent,
                        Color.Transparent,
                        ObsidianBg.copy(alpha = 0.94f),
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Middle touch-drag zone for rotating the live 3D car turntable
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { onDragStateChange(true) },
                        onDragEnd = { onDragStateChange(false) },
                        onDragCancel = { onDragStateChange(false) },
                        onHorizontalDrag = { _, dragAmount ->
                            onRotateShowroom(dragAmount)
                        },
                    )
                },
        )

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .background(GlassScrim, RoundedCornerShape(12.dp))
                        .testTag("garage_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = IceWhite,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("SHOWROOM", style = MaterialTheme.typography.titleLarge, color = IceWhite)
                    Text(car.category, style = MaterialTheme.typography.labelSmall, color = NitroCyan)
                }
            }
            GlassChip(text = "${car.maxSpeedKmh.toInt()} KM/H", accent = ApexGold)
        }

        // Subtle drag hint centered under car
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 120.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Swipe, contentDescription = null, tint = SteelMuted.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("DRAG TO ROTATE 3D", style = MaterialTheme.typography.labelSmall, color = SteelMuted.copy(alpha = 0.7f))
        }

        // Bottom Spec & Customization Sheet
        Surface(
            color = GlassScrim,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(1.dp, CarbonStroke),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.BottomCenter),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Car selector tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CarModelType.entries.forEach { model ->
                        val selected = model == car
                        Surface(
                            color = if (selected) RedlinePrimary else CarbonElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) RedlinePrimary else CarbonStroke),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onSelectCar(model) }
                                .testTag("car_select_${model.id}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = model.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) IceWhite else SteelMuted,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Performance telemetry bars
                StatBarRow("TOP SPEED", car.speedRating, RedlinePrimary)
                Spacer(Modifier.height(6.dp))
                StatBarRow("ACCEL", car.accelRating, ApexGold)
                Spacer(Modifier.height(6.dp))
                StatBarRow("HANDLING", car.handlingRating, Color(0xFF00E676))
                Spacer(Modifier.height(6.dp))
                StatBarRow("NITRO", car.nitroRating, NitroCyan)

                Spacer(Modifier.height(14.dp))

                // Metallic livery color swatches
                Text("METALLIC FINISH", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiveryColor.entries.forEach { livery ->
                        val selected = livery == prefs.selectedLivery
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) IceWhite else CarbonStroke,
                                    shape = CircleShape,
                                )
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(livery.color)
                                .clickable { onSelectLivery(livery) }
                                .testTag("livery_${livery.id}"),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = onRaceNow,
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("garage_race_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RedlinePrimary),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = IceWhite)
                    Spacer(Modifier.width(8.dp))
                    Text("DRIVE ${car.displayName}", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                }
            }
        }
    }
}
