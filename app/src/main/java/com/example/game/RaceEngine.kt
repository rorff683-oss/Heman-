package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.CameraMode
import com.example.data.CarModelType
import com.example.data.ControlInput
import com.example.data.HudSnapshot
import com.example.data.LiveryColor
import com.example.data.MiniMapDot
import com.example.data.RaceMode
import com.example.data.RaceResult
import com.example.data.RacerStanding
import com.example.data.TrackId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class Particle(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var size: Float = 0.6f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var r: Float = 1f,
    var g: Float = 1f,
    var b: Float = 1f,
    var alpha: Float = 0.8f,
    var additive: Boolean = false,
)

class SkidMark(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var heading: Float = 0f,
    var alpha: Float = 0f,
)

class CarState(
    val name: String,
    val isPlayer: Boolean,
    val modelType: CarModelType,
    val livery: LiveryColor,
    val uiColor: Color,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var heading: Float = 0f,      // radians, +Z = 0, +X = +PI/2
    var speed: Float = 0f,        // forward speed m/s
    var steerVisual: Float = 0f,  // front wheel steer angle
    var driftSlipAngle: Float = 0f, // visual yaw slip while drifting
    var bodyRoll: Float = 0f,     // cornering roll radians
    var pitchOffset: Float = 0f,  // acceleration squat / braking dive
    var wheelSpin: Float = 0f,
    var braking: Boolean = false,
    var drifting: Boolean = false,
    var nitroActive: Boolean = false,
    var nitroCharge: Float = 0.65f, // 0..1
    var sampleIndex: Int = 0,
    var lastProgressS: Float = 0f,
    var totalProgressDist: Float = 0f,
    var lap: Int = 1,
    var lapStartTimeMs: Long = 0L,
    var bestLapMs: Long = 0L,
    var finished: Boolean = false,
    var finishTimeMs: Long = 0L,
    // AI fields
    var aiTargetOffset: Float = 0f,
    var aiSkill: Float = 1f,
    var aiLaneTimer: Float = 0f,
    var roadBankRad: Float = 0f,
    var roadPitchRad: Float = 0f,
)

enum class SceneMode {
    SHOWROOM,
    RACE,
}

class RaceEngine(
    private val soundEngine: SoundEngine,
    private val onRaceFinished: (RaceResult) -> Unit,
) {
    @Volatile var sceneMode: SceneMode = SceneMode.SHOWROOM
    @Volatile var controlInput: ControlInput = ControlInput()
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE
    @Volatile var autoGas: Boolean = true
    @Volatile var isPaused: Boolean = false
    @Volatile var showroomYaw: Float = 0.6f
    @Volatile var showroomDragActive: Boolean = false

    @Volatile var activeTrackId: TrackId = TrackId.MONACO_BAY
    @Volatile var activeMode: RaceMode = RaceMode.GRAND_PRIX
    @Volatile var selectedCar: CarModelType = CarModelType.APEX_GT
    @Volatile var selectedLivery: LiveryColor = LiveryColor.CRIMSON
    @Volatile var previousBestLapMs: Long = 0L

    val stateLock = Any()
    var track: TrackData = TrackData.build(TrackId.MONACO_BAY)
        private set

    val cars: MutableList<CarState> = mutableListOf()
    val particles: Array<Particle> = Array(180) { Particle() }
    private var particleCursor = 0
    val skidMarks: Array<SkidMark> = Array(160) { SkidMark() }
    private var skidCursor = 0
    private val rng = Random(77)

    // Race timing state
    private var raceClockMs = 0L
    private var countdownTimer = 3.6f // 3, 2, 1, GO!
    private var lastBeepSecond = 4
    private var goFlashTimer = 0f
    private var finalLapFlashTimer = 0f
    private var wrongWay = false
    private var currentDriftPoints = 0f
    private var totalDriftScore = 0
    private var reportedFinish = false
    private var currentRpm = 0.15f
    private var currentGear = 1
    private var lastShiftGear = 1

    // Camera smoothed state
    var camPos = Vec3(0f, 5f, -12f)
    var camTarget = Vec3(0f, 1f, 0f)
    var camFov = 58f
    var camShake = 0f
    private var camInitialized = false

    @Volatile var hudSnapshot: HudSnapshot = HudSnapshot()

    val currentCountdownLight: Int
        get() = when {
            countdownTimer > 0f -> kotlin.math.ceil(countdownTimer).toInt().coerceIn(1, 3)
            goFlashTimer > 0f -> 0
            else -> -1
        }

    init {
        resetRace(activeTrackId, activeMode, selectedCar, selectedLivery, previousBestLapMs)
    }

    fun resetRace(
        trackId: TrackId,
        mode: RaceMode,
        carModel: CarModelType,
        livery: LiveryColor,
        prevBestMs: Long,
    ) = synchronized(stateLock) {
        activeTrackId = trackId
        activeMode = mode
        selectedCar = carModel
        selectedLivery = livery
        previousBestLapMs = prevBestMs
        if (track.trackId != trackId) {
            track = TrackData.build(trackId)
        }

        cars.clear()
        val n = track.samples.size
        // Player starts at back-left or front-row cleanly for thrilling overtakes
        val startOffsets = if (mode == RaceMode.GRAND_PRIX) {
            listOf(
                Triple(-2.9f, -14f, 0), // player P4 back-left for exciting chase
                Triple(2.9f, -14f, 1),  // rival 1
                Triple(-2.9f, -6f, 2),  // rival 2
                Triple(2.9f, -6f, 3),   // rival 3
            )
        } else {
            listOf(Triple(0f, -6f, 0))
        }

        val rivalSpecs = listOf(
            Triple("V. ROSSI", CarModelType.VOLT_RS, LiveryColor.CYAN),
            Triple("K. SATO", CarModelType.PHANTOM_V12, LiveryColor.GOLD),
            Triple("L. NOVA", CarModelType.APEX_GT, LiveryColor.EMERALD),
        )

        startOffsets.forEachIndexed { idx, (lat, backOffset, _) ->
            val sIdx = ((n - 2 - (if (backOffset < -10f) 2 else 0)) % n + n) % n
            val sample = track.samples[sIdx]
            val p = sample.pos + sample.right * lat
            val isPlayer = idx == 0
            val spec = if (!isPlayer) rivalSpecs[idx - 1] else null

            cars.add(
                CarState(
                    name = if (isPlayer) "YOU" else spec!!.first,
                    isPlayer = isPlayer,
                    modelType = if (isPlayer) carModel else spec!!.second,
                    livery = if (isPlayer) livery else spec!!.third,
                    uiColor = if (isPlayer) livery.color else spec!!.third.color,
                    x = p.x,
                    y = p.y,
                    z = p.z,
                    heading = sample.headingRad,
                    sampleIndex = sIdx,
                    lastProgressS = sample.s,
                    totalProgressDist = backOffset,
                    lap = 1,
                    aiTargetOffset = lat,
                    aiSkill = 0.87f + (idx * 0.032f),
                    nitroCharge = 0.55f,
                    roadBankRad = sample.bankRad,
                )
            )
        }

        particles.forEach { it.life = 0f }
        skidMarks.forEach { it.alpha = 0f }
        raceClockMs = 0L
        countdownTimer = 3.2f
        lastBeepSecond = 4
        goFlashTimer = 0f
        finalLapFlashTimer = 0f
        wrongWay = false
        currentDriftPoints = 0f
        totalDriftScore = 0
        reportedFinish = false
        isPaused = false
        camInitialized = false
        camShake = 0f
        camFov = 58f
        pushHudSnapshot()
    }

    fun update(rawDt: Float) = synchronized(stateLock) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)

        if (sceneMode == SceneMode.SHOWROOM) {
            if (!showroomDragActive) {
                showroomYaw += dt * 0.42f
            }
            soundEngine.updateTelemetry(false, 0.1f, 0f, 0f, 0f)
            return
        }

        if (isPaused) {
            soundEngine.updateTelemetry(false, 0.1f, 0f, 0f, 0f)
            return
        }

        // Countdown phase
        val inCountdown = countdownTimer > 0f
        if (inCountdown) {
            countdownTimer -= dt
            val ceilSec = kotlin.math.ceil(countdownTimer).toInt().coerceAtLeast(0)
            if (ceilSec in 1..3 && ceilSec < lastBeepSecond) {
                lastBeepSecond = ceilSec
                soundEngine.playBeep(high = false)
            }
            if (countdownTimer <= 0f) {
                countdownTimer = 0f
                goFlashTimer = 0.85f
                soundEngine.playBeep(high = true)
            }
        } else {
            if (goFlashTimer > 0f) goFlashTimer = (goFlashTimer - dt).coerceAtLeast(0f)
            if (finalLapFlashTimer > 0f) finalLapFlashTimer = (finalLapFlashTimer - dt).coerceAtLeast(0f)
            if (!reportedFinish) {
                raceClockMs += (dt * 1000f).toLong()
            }
        }

        val player = cars.firstOrNull { it.isPlayer } ?: return

        // Update all cars
        for (car in cars) {
            if (car.isPlayer) {
                updatePlayerCar(car, dt, inCountdown)
            } else {
                updateAiCar(car, player, dt, inCountdown)
            }
            updateCarSurfaceAndLap(car)
        }

        // Car-to-car collision impulse resolution
        resolveCarCollisions()

        // Particles update
        updateParticles(dt)

        // Update dynamic chase camera
        updateCamera(player, dt)

        // Engine audio synth telemetry
        val speedNorm = (player.speed / player.modelType.maxSpeedWorld).coerceIn(0f, 1.35f)
        val gearThresholds = floatArrayOf(0f, 0.22f, 0.40f, 0.58f, 0.74f, 0.90f, 1.40f)
        var gear = 1
        for (g in 1..6) {
            if (speedNorm >= gearThresholds[g - 1]) gear = g
        }
        val gLow = gearThresholds[gear - 1]
        val gHigh = gearThresholds[gear]
        val gearProg = ((speedNorm - gLow) / max(gHigh - gLow, 0.01f)).coerceIn(0f, 1f)
        val targetRpm = if (inCountdown) {
            if (controlInput.gas || autoGas) 0.42f + sin(countdownTimer * 18f) * 0.08f else 0.16f
        } else {
            (0.24f + gearProg * 0.72f).coerceIn(0.14f, 1.04f)
        }
        currentGear = gear
        if (currentGear != lastShiftGear) {
            lastShiftGear = currentGear
        }
        currentRpm += (targetRpm - currentRpm) * (dt * 12f).coerceIn(0f, 1f)

        soundEngine.updateTelemetry(
            active = !reportedFinish,
            rpm = currentRpm,
            throttleInput = if (controlInput.gas || autoGas) 1f else 0.15f,
            drift = if (player.drifting && abs(player.speed) > 15f) 0.9f else 0f,
            nitro = if (player.nitroActive) 1f else 0f,
        )

        if (camShake > 0f) {
            camShake = (camShake - dt * 2.8f).coerceAtLeast(0f)
        }

        pushHudSnapshot()
    }

    private fun updatePlayerCar(car: CarState, dt: Float, inCountdown: Boolean) {
        if (inCountdown) {
            car.nitroActive = false
            car.drifting = false
            car.braking = controlInput.brake
            return
        }

        val input = controlInput
        var steerInput = 0f
        if (input.steerLeft) steerInput -= 1f
        if (input.steerRight) steerInput += 1f
        if (abs(input.tiltSteer) > 0.04f) {
            steerInput = (steerInput + input.tiltSteer).coerceIn(-1f, 1f)
        }

        val spec = car.modelType
        val throttle = if (car.finished) 0.35f else if (input.gas || autoGas) 1f else 0f
        val brake = !car.finished && input.brake
        car.braking = brake

        // Nitro activation
        val wantNitro = !car.finished && input.nitro && car.nitroCharge > 0.04f
        if (wantNitro) {
            car.nitroActive = true
            car.nitroCharge = (car.nitroCharge - dt * 0.28f).coerceAtLeast(0f)
            if (car.nitroCharge <= 0.005f) car.nitroActive = false
        } else {
            car.nitroActive = false
            // Gentle passive trickle charge
            car.nitroCharge = (car.nitroCharge + dt * 0.028f).coerceAtMost(1f)
        }

        val topSpeed = spec.maxSpeedWorld * (if (car.nitroActive) spec.nitroPower else 1.0f)
        val accelRate = spec.acceleration * (if (car.nitroActive) 1.85f else 1.0f)

        // Drifting logic (holding brake while steering at speed)
        val canDrift = abs(steerInput) > 0.2f && car.speed > 26f && brake
        if (canDrift || (car.drifting && abs(steerInput) > 0.1f && car.speed > 22f && brake)) {
            car.drifting = true
        } else {
            if (car.drifting && currentDriftPoints >= 50f) {
                totalDriftScore += currentDriftPoints.toInt()
            }
            currentDriftPoints = 0f
            car.drifting = false
        }

        // Longitudinal acceleration / drag
        when {
            car.nitroActive -> {
                car.speed += accelRate * dt
            }
            brake && !car.drifting -> {
                if (car.speed > 4f) {
                    car.speed -= 48f * dt
                } else {
                    car.speed -= 20f * dt
                }
            }
            car.drifting -> {
                // Controlled speed during power slide while charging Nitro!
                car.speed += (throttle * accelRate * 0.45f - 8f) * dt
                car.nitroCharge = (car.nitroCharge + dt * 0.18f).coerceAtMost(1f)
                currentDriftPoints += car.speed * abs(steerInput) * dt * 5.2f
            }
            throttle > 0f -> {
                car.speed += throttle * accelRate * dt
            }
            else -> {
                // Natural rolling drag
                car.speed *= (1f - 1.15f * dt).coerceAtLeast(0f)
            }
        }

        car.speed = car.speed.coerceIn(-16f, topSpeed)

        // Speed-sensitive steering turn rate
        val speedFactor = (abs(car.speed) / 22f).coerceIn(0f, 1.0f)
        val highSpeedStabilize = 1f - ((abs(car.speed) / spec.maxSpeedWorld) * 0.28f).coerceIn(0f, 0.34f)
        val driftTurnBoost = if (car.drifting) 1.38f * spec.driftAgility else 1.0f
        val turnRate = 2.05f * spec.grip * highSpeedStabilize * driftTurnBoost
        val dirSign = if (car.speed >= -0.2f) 1f else -1f
        // Positive steerInput = turn right = subtract heading (since +Z forward, +X right)
        car.heading -= steerInput * turnRate * speedFactor * dirSign * dt

        // Smooth visual cues
        val targetSteerVis = -steerInput * 0.44f
        car.steerVisual += (targetSteerVis - car.steerVisual) * (dt * 12f).coerceIn(0f, 1f)
        val targetSlip = if (car.drifting) -steerInput * 0.36f else -steerInput * 0.05f * speedFactor
        car.driftSlipAngle += (targetSlip - car.driftSlipAngle) * (dt * 8f).coerceIn(0f, 1f)
        val targetRoll = steerInput * speedFactor * (if (car.drifting) 0.11f else 0.065f)
        car.bodyRoll += (targetRoll - car.bodyRoll) * (dt * 10f).coerceIn(0f, 1f)
        val targetPitch = when {
            car.nitroActive -> -0.055f
            brake -> 0.045f
            throttle > 0f -> -0.025f
            else -> 0f
        }
        car.pitchOffset += (targetPitch - car.pitchOffset) * (dt * 9f).coerceIn(0f, 1f)

        // Advance world position
        car.x += sin(car.heading) * car.speed * dt
        car.z += cos(car.heading) * car.speed * dt
        car.wheelSpin += (car.speed / 0.39f) * dt

        // Emit tire smoke, skid marks & sparks during drift or nitro
        if (car.drifting && car.speed > 20f) {
            emitSkidMarks(car)
            if (rng.nextFloat() < 0.85f) {
                emitRearWheelSmoke(car, tintCyan = false)
            }
            if (rng.nextFloat() < 0.55f) {
                emitSparks(car.x, car.y + 0.25f, car.z, 1, 1.0f, 0.65f, 0.15f)
            }
        }
        if (car.nitroActive && rng.nextFloat() < 0.9f) {
            emitNitroTrail(car)
        }
    }

    private fun updateAiCar(car: CarState, player: CarState, dt: Float, inCountdown: Boolean) {
        if (inCountdown) return
        val samples = track.samples
        val n = samples.size

        car.aiLaneTimer -= dt
        if (car.aiLaneTimer <= 0f) {
            car.aiLaneTimer = 1.8f + rng.nextFloat() * 2.5f
            val maxLat = track.halfWidth - 3.0f
            car.aiTargetOffset = (rng.nextFloat() * 2f - 1f) * maxLat
        }

        // Look ahead along track spline
        val lookIdx = (car.sampleIndex + 7) % n
        val farIdx = (car.sampleIndex + 13) % n
        val lookSample = samples[lookIdx]
        val farSample = samples[farIdx]

        val target = lookSample.pos + lookSample.right * car.aiTargetOffset
        val dx = target.x - car.x
        val dz = target.z - car.z
        val desiredHeading = atan2(dx, dz)
        var diff = desiredHeading - car.heading
        while (diff > PI) diff -= (2 * PI).toFloat()
        while (diff < -PI) diff += (2 * PI).toFloat()

        val maxSteer = 2.6f * dt
        car.heading += diff.coerceIn(-maxSteer, maxSteer)
        car.steerVisual = diff.coerceIn(-0.4f, 0.4f)
        car.bodyRoll += (-(diff.coerceIn(-1f, 1f)) * 0.06f - car.bodyRoll) * (dt * 8f).coerceIn(0f, 1f)

        // Corner speed modulation + gentle rubber-banding for exciting pack racing
        val aheadCurv = abs(farSample.curvature)
        val cornerFactor = (1f - aheadCurv * 3.8f).coerceIn(0.68f, 1f)
        val progressDelta = car.totalProgressDist - player.totalProgressDist
        val rubberBand = when {
            progressDelta < -80f -> 1.13f
            progressDelta > 110f -> 0.88f
            else -> 1.0f
        }
        val targetSpeed = car.modelType.maxSpeedWorld * car.aiSkill * cornerFactor * rubberBand
        car.braking = targetSpeed < car.speed - 5f
        car.speed += (targetSpeed - car.speed).coerceIn(-32f * dt, 28f * dt)
        car.x += sin(car.heading) * car.speed * dt
        car.z += cos(car.heading) * car.speed * dt
        car.wheelSpin += (car.speed / 0.39f) * dt
        car.nitroActive = progressDelta < -100f && aheadCurv < 0.03f
        if (car.nitroActive && rng.nextFloat() < 0.5f) {
            emitNitroTrail(car)
        }
    }

    private fun updateCarSurfaceAndLap(car: CarState) {
        val samples = track.samples
        val n = samples.size
        val nearestIdx = track.findNearestSampleIndex(car.x, car.z, car.sampleIndex)
        val sample = samples[nearestIdx]
        car.sampleIndex = nearestIdx

        // Keep car smoothly inside guardrails
        val relX = car.x - sample.pos.x
        val relZ = car.z - sample.pos.z
        val lateral = relX * sample.right.x + relZ * sample.right.z
        val maxLat = track.halfWidth - 1.15f
        if (abs(lateral) > maxLat) {
            val clampedLat = lateral.coerceIn(-maxLat, maxLat)
            val push = clampedLat - lateral
            car.x += sample.right.x * push
            car.z += sample.right.z * push
            if (car.isPlayer && abs(car.speed) > 14f) {
                car.speed *= 0.88f
                camShake = max(camShake, 0.28f)
                soundEngine.playCrash()
                emitSparks(car.x, car.y + 0.45f, car.z, 6, 1f, 0.7f, 0.2f)
            } else {
                car.speed *= 0.94f
            }
        }

        // Exact elevation on banked road plane
        val latFinal = ((car.x - sample.pos.x) * sample.right.x + (car.z - sample.pos.z) * sample.right.z)
        car.y = sample.pos.y + latFinal * sin(sample.bankRad)
        car.roadBankRad += (sample.bankRad - car.roadBankRad) * 0.2f
        val nextSample = samples[(nearestIdx + 1) % n]
        val dy = nextSample.pos.y - sample.pos.y
        val horiz = sqrt(
            (nextSample.pos.x - sample.pos.x) * (nextSample.pos.x - sample.pos.x) +
                (nextSample.pos.z - sample.pos.z) * (nextSample.pos.z - sample.pos.z)
        ).coerceAtLeast(0.1f)
        car.roadPitchRad += (-atan2(dy, horiz) - car.roadPitchRad) * 0.2f

        // Check wrong-way for player
        if (car.isPlayer) {
            val fwdDot = sin(car.heading) * sample.forward.x + cos(car.heading) * sample.forward.z
            wrongWay = fwdDot < -0.35f && car.speed > 5f
        }

        // Continuous progress tracking across start/finish wrap
        val curS = sample.s
        var deltaS = curS - car.lastProgressS
        val halfLen = track.totalLength * 0.5f
        if (deltaS < -halfLen) {
            // Crossed finish line forward!
            deltaS += track.totalLength
            if (!car.finished && car.totalProgressDist > track.totalLength * 0.5f) {
                val lapMs = raceClockMs - car.lapStartTimeMs
                if (lapMs > 8_000L) {
                    if (car.bestLapMs == 0L || lapMs < car.bestLapMs) {
                        car.bestLapMs = lapMs
                    }
                    car.lapStartTimeMs = raceClockMs
                    car.lap++
                    if (car.isPlayer) {
                        if (car.lap == activeMode.laps) {
                            finalLapFlashTimer = 1.9f
                            soundEngine.playLapChime()
                        } else if (car.lap <= activeMode.laps) {
                            soundEngine.playLapChime()
                        }
                    }
                    if (car.lap > activeMode.laps) {
                        car.finished = true
                        car.finishTimeMs = raceClockMs
                        if (car.isPlayer && !reportedFinish) {
                            reportedFinish = true
                            totalDriftScore += currentDriftPoints.toInt()
                            currentDriftPoints = 0f
                            soundEngine.playBeep(high = true)
                            val standings = computeStandings()
                            val pRank = standings.firstOrNull { it.isPlayer }?.position ?: 1
                            val isNewBest = car.bestLapMs > 0L &&
                                (previousBestLapMs == 0L || car.bestLapMs < previousBestLapMs)
                            onRaceFinished(
                                RaceResult(
                                    track = activeTrackId,
                                    mode = activeMode,
                                    car = selectedCar,
                                    position = pRank,
                                    totalRacers = cars.size,
                                    totalTimeMs = car.finishTimeMs,
                                    bestLapMs = car.bestLapMs,
                                    isNewBestLap = isNewBest,
                                    driftBonus = totalDriftScore,
                                    standings = standings,
                                )
                            )
                        }
                    }
                }
            }
        } else if (deltaS > halfLen) {
            deltaS -= track.totalLength
        }
        car.lastProgressS = curS
        car.totalProgressDist += deltaS
    }

    private fun resolveCarCollisions() {
        val minDist = 2.65f
        val minDistSq = minDist * minDist
        for (i in 0 until cars.size) {
            for (j in i + 1 until cars.size) {
                val a = cars[i]
                val b = cars[j]
                val dx = b.x - a.x
                val dz = b.z - a.z
                val dSq = dx * dx + dz * dz
                if (dSq < minDistSq && dSq > 0.0001f) {
                    val d = sqrt(dSq)
                    val overlap = (minDist - d) * 0.5f
                    val nx = dx / d
                    val nz = dz / d
                    a.x -= nx * overlap
                    a.z -= nz * overlap
                    b.x += nx * overlap
                    b.z += nz * overlap
                    if (a.isPlayer || b.isPlayer) {
                        camShake = max(camShake, 0.35f)
                        soundEngine.playCrash()
                        emitSparks((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f + 0.6f, (a.z + b.z) * 0.5f, 8, 1f, 0.85f, 0.25f)
                    }
                    a.speed *= 0.94f
                    b.speed *= 0.94f
                }
            }
        }
    }

    private fun updateCamera(player: CarState, dt: Float) {
        val visualHeading = player.heading + player.driftSlipAngle * 0.45f
        val fwd = Vec3(sin(visualHeading), 0f, cos(visualHeading))
        val speedNorm = (abs(player.speed) / player.modelType.maxSpeedWorld).coerceIn(0f, 1.35f)

        val desiredPos: Vec3
        val desiredTarget: Vec3
        val desiredFov: Float

        when (cameraMode) {
            CameraMode.CHASE -> {
                val dist = 7.6f + speedNorm * 1.4f
                val height = 3.05f + speedNorm * 0.35f
                desiredPos = Vec3(player.x, player.y + height, player.z) - fwd * dist
                desiredTarget = Vec3(player.x, player.y + 1.15f, player.z) + fwd * 8.5f
                desiredFov = 58f + speedNorm * 11f + (if (player.nitroActive) 8f else 0f)
            }
            CameraMode.FAR -> {
                val dist = 12.0f + speedNorm * 1.8f
                val height = 5.8f
                desiredPos = Vec3(player.x, player.y + height, player.z) - fwd * dist
                desiredTarget = Vec3(player.x, player.y + 1.0f, player.z) + fwd * 9.0f
                desiredFov = 56f + speedNorm * 9f + (if (player.nitroActive) 6f else 0f)
            }
            CameraMode.HOOD -> {
                desiredPos = Vec3(player.x, player.y + 1.44f, player.z) + fwd * 1.38f
                desiredTarget = Vec3(player.x, player.y + 1.12f, player.z) + fwd * 22.0f
                desiredFov = 70f + speedNorm * 12f + (if (player.nitroActive) 9f else 0f)
            }
        }

        if (!camInitialized) {
            camPos = desiredPos
            camTarget = desiredTarget
            camFov = desiredFov
            camInitialized = true
        } else {
            val posLerp = if (cameraMode == CameraMode.HOOD) 1f else (dt * 9.5f).coerceIn(0f, 1f)
            val tgtLerp = (dt * 12f).coerceIn(0f, 1f)
            camPos = Vec3(
                camPos.x + (desiredPos.x - camPos.x) * posLerp,
                camPos.y + (desiredPos.y - camPos.y) * posLerp,
                camPos.z + (desiredPos.z - camPos.z) * posLerp,
            )
            camTarget = Vec3(
                camTarget.x + (desiredTarget.x - camTarget.x) * tgtLerp,
                camTarget.y + (desiredTarget.y - camTarget.y) * tgtLerp,
                camTarget.z + (desiredTarget.z - camTarget.z) * tgtLerp,
            )
            camFov += (desiredFov - camFov) * (dt * 6f).coerceIn(0f, 1f)
        }

        if (camShake > 0.01f) {
            camPos = camPos + Vec3(
                (rng.nextFloat() - 0.5f) * camShake * 0.6f,
                (rng.nextFloat() - 0.5f) * camShake * 0.45f,
                0f,
            )
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        size: Float, maxLife: Float,
        r: Float, g: Float, b: Float,
        alpha: Float, additive: Boolean,
    ) {
        val p = particles[particleCursor]
        particleCursor = (particleCursor + 1) % particles.size
        p.x = x; p.y = y; p.z = z
        p.vx = vx; p.vy = vy; p.vz = vz
        p.size = size
        p.life = maxLife
        p.maxLife = maxLife
        p.r = r; p.g = g; p.b = b
        p.alpha = alpha
        p.additive = additive
    }

    private fun emitRearWheelSmoke(car: CarState, tintCyan: Boolean) {
        val totalYaw = car.heading + car.driftSlipAngle
        val fx = sin(totalYaw); val fz = cos(totalYaw)
        val rx = cos(totalYaw); val rz = -sin(totalYaw)
        for (side in listOf(-0.88f, 0.88f)) {
            val px = car.x - fx * 1.45f + rx * side
            val pz = car.z - fz * 1.45f + rz * side
            spawnParticle(
                x = px, y = car.y + 0.28f, z = pz,
                vx = (rng.nextFloat() - 0.5f) * 2.2f,
                vy = 1.4f + rng.nextFloat() * 1.6f,
                vz = (rng.nextFloat() - 0.5f) * 2.2f,
                size = 0.85f + rng.nextFloat() * 0.7f,
                maxLife = 0.48f + rng.nextFloat() * 0.28f,
                r = if (tintCyan) 0.4f else 0.92f,
                g = if (tintCyan) 0.95f else 0.93f,
                b = if (tintCyan) 1f else 0.96f,
                alpha = 0.46f,
                additive = false,
            )
        }
    }

    private fun emitNitroTrail(car: CarState) {
        val totalYaw = car.heading + car.driftSlipAngle
        val fx = sin(totalYaw); val fz = cos(totalYaw)
        val rx = cos(totalYaw); val rz = -sin(totalYaw)
        for (side in listOf(-0.42f, 0.42f)) {
            val px = car.x - fx * 2.35f + rx * side
            val pz = car.z - fz * 2.35f + rz * side
            spawnParticle(
                x = px, y = car.y + 0.40f, z = pz,
                vx = -fx * 6f + (rng.nextFloat() - 0.5f) * 1.5f,
                vy = (rng.nextFloat() - 0.5f) * 0.8f,
                vz = -fz * 6f + (rng.nextFloat() - 0.5f) * 1.5f,
                size = 0.55f + rng.nextFloat() * 0.4f,
                maxLife = 0.20f + rng.nextFloat() * 0.14f,
                r = 0.05f, g = 0.85f, b = 1.0f,
                alpha = 0.85f,
                additive = true,
            )
        }
    }

    private fun emitSparks(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        for (k in 0 until count) {
            spawnParticle(
                x = x + (rng.nextFloat() - 0.5f) * 0.8f,
                y = y,
                z = z + (rng.nextFloat() - 0.5f) * 0.8f,
                vx = (rng.nextFloat() - 0.5f) * 10f,
                vy = 2f + rng.nextFloat() * 5f,
                vz = (rng.nextFloat() - 0.5f) * 10f,
                size = 0.34f + rng.nextFloat() * 0.25f,
                maxLife = 0.22f + rng.nextFloat() * 0.18f,
                r = r, g = g, b = b,
                alpha = 0.95f,
                additive = true,
            )
        }
    }

    private fun emitSkidMarks(car: CarState) {
        val totalYaw = car.heading + car.driftSlipAngle
        val fx = sin(totalYaw); val fz = cos(totalYaw)
        val rx = cos(totalYaw); val rz = -sin(totalYaw)
        for (side in listOf(-0.98f, 0.98f)) {
            val mark = skidMarks[skidCursor]
            skidCursor = (skidCursor + 1) % skidMarks.size
            mark.x = car.x - fx * 1.32f + rx * side
            mark.y = car.y + 0.055f
            mark.z = car.z - fz * 1.32f + rz * side
            mark.heading = totalYaw
            mark.alpha = 0.72f
        }
    }

    private fun updateParticles(dt: Float) {
        for (m in skidMarks) {
            if (m.alpha > 0f) {
                m.alpha = (m.alpha - dt * 0.14f).coerceAtLeast(0f)
            }
        }
        for (p in particles) {
            if (p.life <= 0f) continue
            p.life -= dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            if (!p.additive) {
                p.size += dt * 1.4f
                p.vy *= (1f - dt * 1.2f)
            } else {
                p.vy -= 9f * dt
            }
        }
    }

    private fun computeStandings(): List<RacerStanding> {
        val sorted = cars.sortedWith(
            compareByDescending<CarState> { it.finished }
                .thenBy { if (it.finished) it.finishTimeMs else Long.MAX_VALUE }
                .thenByDescending { it.totalProgressDist }
        )
        return sorted.mapIndexed { idx, c ->
            RacerStanding(
                name = c.name,
                isPlayer = c.isPlayer,
                color = c.uiColor,
                position = idx + 1,
                totalTimeMs = if (c.finished) c.finishTimeMs else raceClockMs,
                bestLapMs = c.bestLapMs,
            )
        }
    }

    private fun pushHudSnapshot() {
        val player = cars.firstOrNull { it.isPlayer } ?: return
        val standings = computeStandings()
        val pPos = standings.firstOrNull { it.isPlayer }?.position ?: 1
        val speedKmh = (abs(player.speed) * (player.modelType.maxSpeedKmh / player.modelType.maxSpeedWorld)).toInt()
        val countdownDisplay = when {
            countdownTimer > 0f -> kotlin.math.ceil(countdownTimer).toInt().coerceIn(1, 3)
            goFlashTimer > 0f -> 0
            else -> -1
        }
        val dots = cars.map { c ->
            val (nx, nz) = track.normalizeForMiniMap(c.x, c.z)
            MiniMapDot(
                normX = nx,
                normZ = nz,
                heading = c.heading,
                isPlayer = c.isPlayer,
                colorArgb = if (c.isPlayer) 0xFFFFFFFFL else (
                    (0xFFL shl 24) or
                        (((c.livery.r * 255).toInt() and 0xFF).toLong() shl 16) or
                        (((c.livery.g * 255).toInt() and 0xFF).toLong() shl 8) or
                        ((c.livery.b * 255).toInt() and 0xFF).toLong()
                    ),
            )
        }

        val speedRatio = (abs(player.speed) / player.modelType.maxSpeedWorld).coerceIn(0f, 1.3f)
        val linesIntensity = when {
            player.nitroActive -> 1.0f
            speedRatio > 0.78f -> ((speedRatio - 0.78f) / 0.25f).coerceIn(0f, 0.75f)
            else -> 0f
        }

        hudSnapshot = HudSnapshot(
            speedKmh = speedKmh,
            gear = currentGear,
            rpmNormalized = currentRpm.coerceIn(0.08f, 1f),
            nitroNormalized = player.nitroCharge,
            isNitroActive = player.nitroActive,
            isDrifting = player.drifting,
            currentDriftPoints = currentDriftPoints.toInt(),
            totalDriftScore = totalDriftScore + currentDriftPoints.toInt(),
            lap = player.lap.coerceAtMost(activeMode.laps),
            totalLaps = activeMode.laps,
            position = pPos,
            totalRacers = cars.size,
            raceTimeMs = raceClockMs,
            currentLapMs = (raceClockMs - player.lapStartTimeMs).coerceAtLeast(0L),
            bestLapMs = player.bestLapMs,
            countdownValue = countdownDisplay,
            wrongWay = wrongWay,
            finalLapFlash = finalLapFlashTimer > 0f,
            finished = reportedFinish,
            isPaused = isPaused,
            racerDots = dots,
            standings = standings,
            speedLinesIntensity = linesIntensity,
        )
    }
}
