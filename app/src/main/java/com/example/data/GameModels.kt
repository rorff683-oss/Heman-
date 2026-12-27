package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class Screen {
    HOME,
    GARAGE,
    TRACKS,
    RACING,
    RESULTS,
}

enum class RaceMode(val label: String, val laps: Int) {
    GRAND_PRIX("GRAND PRIX", 3),
    TIME_TRIAL("TIME TRIAL", 3),
}

enum class CameraMode(val label: String) {
    CHASE("CHASE"),
    FAR("WIDE"),
    HOOD("HOOD"),
}

enum class CarModelType(
    val id: String,
    val displayName: String,
    val category: String,
    val maxSpeedKmh: Float,
    val accelRating: Float,     // 0..1
    val handlingRating: Float,  // 0..1
    val nitroRating: Float,     // 0..1
    val speedRating: Float,     // 0..1
    val maxSpeedWorld: Float,   // m/s in world space
    val acceleration: Float,
    val grip: Float,
    val driftAgility: Float,
    val nitroPower: Float,
) {
    APEX_GT(
        id = "apex_gt",
        displayName = "APEX GT",
        category = "GT3 PRO",
        maxSpeedKmh = 318f,
        accelRating = 0.80f,
        handlingRating = 0.86f,
        nitroRating = 0.78f,
        speedRating = 0.82f,
        maxSpeedWorld = 84f,
        acceleration = 33f,
        grip = 1.0f,
        driftAgility = 1.05f,
        nitroPower = 1.24f,
    ),
    VOLT_RS(
        id = "volt_rs",
        displayName = "VOLT RS",
        category = "HYPER EV",
        maxSpeedKmh = 308f,
        accelRating = 0.94f,
        handlingRating = 0.92f,
        nitroRating = 0.92f,
        speedRating = 0.76f,
        maxSpeedWorld = 81.5f,
        acceleration = 38.5f,
        grip = 1.08f,
        driftAgility = 1.18f,
        nitroPower = 1.30f,
    ),
    PHANTOM_V12(
        id = "phantom_v12",
        displayName = "PHANTOM V12",
        category = "PROTOTYPE",
        maxSpeedKmh = 342f,
        accelRating = 0.88f,
        handlingRating = 0.78f,
        nitroRating = 0.84f,
        speedRating = 0.97f,
        maxSpeedWorld = 90f,
        acceleration = 36f,
        grip = 0.94f,
        driftAgility = 0.98f,
        nitroPower = 1.28f,
    ),
}

enum class LiveryColor(
    val id: String,
    val label: String,
    val color: Color,
    val r: Float,
    val g: Float,
    val b: Float,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
) {
    CRIMSON("crimson", "Redline", Color(0xFFE81D3A), 0.91f, 0.11f, 0.23f, 1.0f, 1.0f, 1.0f),
    CYAN("cyan", "Electric", Color(0xFF00C8FF), 0.0f, 0.78f, 1.0f, 0.06f, 0.10f, 0.18f),
    GOLD("gold", "Solar", Color(0xFFFFB300), 1.0f, 0.70f, 0.0f, 0.08f, 0.08f, 0.10f),
    OBSIDIAN("obsidian", "Stealth", Color(0xFF2B3548), 0.17f, 0.21f, 0.28f, 1.0f, 0.18f, 0.30f),
    EMERALD("emerald", "Venom", Color(0xFF00D67D), 0.0f, 0.84f, 0.49f, 0.06f, 0.10f, 0.12f),
    PEARL("pearl", "Arctic", Color(0xFFEAF2FF), 0.92f, 0.95f, 1.0f, 1.0f, 0.18f, 0.30f),
}

enum class TrackTheme {
    COASTAL_SUNSET,
    ALPINE_CANYON,
    NEON_CYBER,
}

enum class TrackId(
    val id: String,
    val displayName: String,
    val location: String,
    val difficulty: String,
    val lengthLabel: String,
    val theme: TrackTheme,
    @param:DrawableRes val previewRes: Int,
    val roadHalfWidth: Float,
    val curbPrimaryR: Float,
    val curbPrimaryG: Float,
    val curbPrimaryB: Float,
    val curbAltR: Float,
    val curbAltG: Float,
    val curbAltB: Float,
) {
    MONACO_BAY(
        id = "monaco_bay",
        displayName = "MONACO BAY",
        location = "COASTAL CIRCUIT",
        difficulty = "EASY",
        lengthLabel = "2.8 KM",
        theme = TrackTheme.COASTAL_SUNSET,
        previewRes = R.drawable.img_track_coastal,
        roadHalfWidth = 10.5f,
        curbPrimaryR = 0.94f, curbPrimaryG = 0.14f, curbPrimaryB = 0.18f,
        curbAltR = 0.96f, curbAltG = 0.96f, curbAltB = 0.94f,
    ),
    REDLINE_PASS(
        id = "redline_pass",
        displayName = "REDLINE PASS",
        location = "ALPINE CANYON",
        difficulty = "MEDIUM",
        lengthLabel = "3.4 KM",
        theme = TrackTheme.ALPINE_CANYON,
        previewRes = R.drawable.img_track_alpine,
        roadHalfWidth = 9.8f,
        curbPrimaryR = 0.96f, curbPrimaryG = 0.56f, curbPrimaryB = 0.08f,
        curbAltR = 0.95f, curbAltG = 0.95f, curbAltB = 0.95f,
    ),
    NEO_TOKYO(
        id = "neo_tokyo",
        displayName = "NEO TOKYO",
        location = "CYBER LOOP",
        difficulty = "PRO",
        lengthLabel = "3.7 KM",
        theme = TrackTheme.NEON_CYBER,
        previewRes = R.drawable.img_track_neon,
        roadHalfWidth = 9.4f,
        curbPrimaryR = 0.0f, curbPrimaryG = 0.92f, curbPrimaryB = 1.0f,
        curbAltR = 0.98f, curbAltG = 0.12f, curbAltB = 0.65f,
    ),
}

data class RacerStanding(
    val name: String,
    val isPlayer: Boolean,
    val color: Color,
    val position: Int,
    val totalTimeMs: Long,
    val bestLapMs: Long,
)

data class MiniMapDot(
    val normX: Float,
    val normZ: Float,
    val heading: Float,
    val isPlayer: Boolean,
    val colorArgb: Long,
)

data class HudSnapshot(
    val speedKmh: Int = 0,
    val gear: Int = 1,
    val rpmNormalized: Float = 0.12f,
    val nitroNormalized: Float = 0.5f,
    val isNitroActive: Boolean = false,
    val isDrifting: Boolean = false,
    val currentDriftPoints: Int = 0,
    val totalDriftScore: Int = 0,
    val lap: Int = 1,
    val totalLaps: Int = 3,
    val position: Int = 1,
    val totalRacers: Int = 4,
    val raceTimeMs: Long = 0L,
    val currentLapMs: Long = 0L,
    val bestLapMs: Long = 0L,
    val countdownValue: Int = 3, // 3,2,1,0 (0 = GO! flash, -1 = active racing)
    val wrongWay: Boolean = false,
    val finalLapFlash: Boolean = false,
    val finished: Boolean = false,
    val isPaused: Boolean = false,
    val racerDots: List<MiniMapDot> = emptyList(),
    val standings: List<RacerStanding> = emptyList(),
    val speedLinesIntensity: Float = 0f,
)

data class ControlInput(
    val steerLeft: Boolean = false,
    val steerRight: Boolean = false,
    val brake: Boolean = false,
    val gas: Boolean = false,
    val nitro: Boolean = false,
    val tiltSteer: Float = 0f, // -1..1
)

data class GamePreferences(
    val selectedCar: CarModelType = CarModelType.APEX_GT,
    val selectedLivery: LiveryColor = LiveryColor.CRIMSON,
    val selectedTrack: TrackId = TrackId.MONACO_BAY,
    val selectedMode: RaceMode = RaceMode.GRAND_PRIX,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val soundEnabled: Boolean = true,
    val autoGas: Boolean = true,
    val tiltSteering: Boolean = false,
    val totalWins: Int = 0,
    val totalDriftPoints: Long = 0L,
    val bestLapTimesMs: Map<String, Long> = emptyMap(),
)

data class RaceResult(
    val track: TrackId,
    val mode: RaceMode,
    val car: CarModelType,
    val position: Int,
    val totalRacers: Int,
    val totalTimeMs: Long,
    val bestLapMs: Long,
    val isNewBestLap: Boolean,
    val driftBonus: Int,
    val standings: List<RacerStanding>,
)

fun formatRaceTime(ms: Long): String {
    if (ms <= 0L) return "--:--.--"
    val minutes = (ms / 60_000L)
    val seconds = (ms % 60_000L) / 1_000L
    val hundredths = (ms % 1_000L) / 10L
    return "%d:%02d.%02d".format(minutes, seconds, hundredths)
}

fun ordinalSuffix(position: Int): String = when (position) {
    1 -> "1ST"
    2 -> "2ND"
    3 -> "3RD"
    else -> "${position}TH"
}
