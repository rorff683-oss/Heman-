package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.GamePreferences
import com.example.data.MiniMapDot
import com.example.ui.theme.ApexGold
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RedlinePrimary
import com.example.ui.theme.SteelMuted
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassChip(
    text: String,
    accent: Color = NitroCyan,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = GlassScrim,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun StatBarRow(
    label: String,
    value: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SteelMuted,
            modifier = Modifier.width(72.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF1E2942)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value.coerceIn(0.05f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(color.copy(alpha = 0.72f), color)
                        )
                    ),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${(value * 100).toInt()}",
            style = MaterialTheme.typography.labelMedium,
            color = IceWhite,
            modifier = Modifier.width(28.dp),
        )
    }
}

@Composable
fun RpmTachometer(
    speedKmh: Int,
    gear: Int,
    rpm: Float,
    nitro: Float,
    isNitroActive: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(124.dp)
            .clip(CircleShape)
            .background(GlassScrim)
            .border(1.5.dp, if (isNitroActive) NitroCyan else CarbonStroke.copy(alpha = 0.8f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            val start = 140f
            val sweepTotal = 260f
            // Track background arc
            drawArc(
                color = Color(0x55304266),
                startAngle = start,
                sweepAngle = sweepTotal,
                useCenter = false,
                style = stroke,
            )
            // Active RPM sweep
            val rpmColor = when {
                isNitroActive -> NitroCyan
                rpm > 0.84f -> RedlinePrimary
                rpm > 0.65f -> ApexGold
                else -> Color(0xFF28E094)
            }
            drawArc(
                color = rpmColor,
                startAngle = start,
                sweepAngle = sweepTotal * rpm.coerceIn(0f, 1f),
                useCenter = false,
                style = stroke,
            )
            // Inner nitro arc
            val nStroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            val inset = 10.dp.toPx()
            drawArc(
                color = Color(0x4400E5FF),
                startAngle = 155f,
                sweepAngle = 230f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                style = nStroke,
            )
            drawArc(
                color = NitroCyan,
                startAngle = 155f,
                sweepAngle = 230f * nitro.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                style = nStroke,
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$speedKmh",
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 27.sp,
                color = if (isNitroActive) NitroCyan else IceWhite,
            )
            Text(
                text = "KM/H",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted,
            )
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (rpm > 0.85f) RedlinePrimary else CarbonElevated,
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(
                    text = "G$gear",
                    style = MaterialTheme.typography.labelSmall,
                    color = IceWhite,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
fun TrackMiniMap(
    outline: List<Pair<Float, Float>>,
    dots: List<MiniMapDot>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(92.dp),
        color = GlassScrim,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CarbonStroke.copy(alpha = 0.8f)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            if (outline.size > 2) {
                val path = Path()
                outline.forEachIndexed { idx, (nx, nz) ->
                    val x = nx * size.width
                    val y = nz * size.height
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color = Color(0xAA8DA2C4), style = Stroke(width = 4.dp.toPx()))
                drawPath(path, color = Color(0xFF0A1020), style = Stroke(width = 1.5.dp.toPx()))
            }

            // Rival dots first
            dots.filter { !it.isPlayer }.forEach { dot ->
                drawCircle(
                    color = Color(dot.colorArgb),
                    radius = 3.8.dp.toPx(),
                    center = Offset(dot.normX * size.width, dot.normZ * size.height),
                )
            }
            // Player arrow/dot on top
            dots.firstOrNull { it.isPlayer }?.let { dot ->
                val cx = dot.normX * size.width
                val cy = dot.normZ * size.height
                drawCircle(
                    color = RedlinePrimary,
                    radius = 6.2.dp.toPx(),
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.0.dp.toPx(),
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

@Composable
fun SpeedLinesOverlay(
    intensity: Float,
    isNitro: Boolean,
    modifier: Modifier = Modifier,
) {
    if (intensity <= 0.02f) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val maxR = size.maxDimension * 0.65f
        val color = if (isNitro) NitroCyan else Color.White
        val lines = 22
        for (i in 0 until lines) {
            val angle = (i.toFloat() / lines) * (PI.toFloat() * 2f)
            val innerR = maxR * (0.58f - intensity * 0.14f + (i % 3) * 0.05f)
            val outerR = maxR
            drawLine(
                color = color.copy(alpha = intensity * (if (isNitro) 0.28f else 0.13f)),
                start = Offset(cx + cos(angle) * innerR, cy + sin(angle) * innerR),
                end = Offset(cx + cos(angle) * outerR, cy + sin(angle) * outerR),
                strokeWidth = if (isNitro) 2.5.dp.toPx() else 1.5.dp.toPx(),
            )
        }
    }
}

@Composable
fun SettingsDialog(
    prefs: GamePreferences,
    onToggleSound: () -> Unit,
    onToggleAutoGas: () -> Unit,
    onToggleTilt: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CarbonSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, CarbonStroke),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "SETTINGS",
                        style = MaterialTheme.typography.titleLarge,
                        color = IceWhite,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("settings_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = SteelMuted,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                SettingToggleRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "Engine Audio & SFX",
                    subtitle = "Synthesized RPM roar, drift & nitro",
                    checked = prefs.soundEnabled,
                    onToggle = onToggleSound,
                    tag = "toggle_sound",
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    icon = Icons.Rounded.LocalGasStation,
                    title = "Auto-Accelerate",
                    subtitle = "Focus on steering, drift & nitro",
                    checked = prefs.autoGas,
                    onToggle = onToggleAutoGas,
                    tag = "toggle_auto_gas",
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    icon = Icons.Rounded.ScreenRotation,
                    title = "Tilt Steering",
                    subtitle = "Use device motion to steer",
                    checked = prefs.tiltSteering,
                    onToggle = onToggleTilt,
                    tag = "toggle_tilt",
                )

                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_done_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RedlinePrimary),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("DONE", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    tag: String,
) {
    Surface(
        color = CarbonElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = IceWhite,
                    checkedTrackColor = NitroCyan,
                    uncheckedTrackColor = ObsidianBg,
                ),
            )
        }
    }
}
