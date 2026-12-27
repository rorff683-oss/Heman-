package com.example.ui

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CameraMode
import com.example.data.CarModelType
import com.example.data.ControlInput
import com.example.data.GamePreferences
import com.example.data.GamePreferencesRepository
import com.example.data.HudSnapshot
import com.example.data.LiveryColor
import com.example.data.RaceMode
import com.example.data.RaceResult
import com.example.data.Screen
import com.example.data.TrackId
import com.example.game.RaceEngine
import com.example.game.SceneMode
import com.example.game.SoundEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val repo = GamePreferencesRepository(application)
    val soundEngine = SoundEngine()

    private val _screen = MutableStateFlow(Screen.HOME)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _prefs = MutableStateFlow(GamePreferences())
    val prefs: StateFlow<GamePreferences> = _prefs.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _lastResult = MutableStateFlow<RaceResult?>(null)
    val lastResult: StateFlow<RaceResult?> = _lastResult.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    val raceEngine: RaceEngine = RaceEngine(
        soundEngine = soundEngine,
        onRaceFinished = { result ->
            viewModelScope.launch {
                _lastResult.value = result
                repo.recordRaceResult(result)
                delay(1100L)
                _screen.value = Screen.RESULTS
            }
        }
    )

    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = application.getSystemService(DisplayManager::class.java)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var tiltSteerValue = 0f
    private var currentControl = ControlInput()

    init {
        soundEngine.start()
        viewModelScope.launch {
            val loaded = repo.preferences.first()
            applyPreferencesToEngine(loaded)
            repo.preferences.collect { p ->
                _prefs.value = p
                applyPreferencesToEngine(p)
            }
        }
        // Lightweight HUD polling loop (30 Hz) keeps Compose smooth and decoupled from GL thread
        viewModelScope.launch {
            while (true) {
                if (_screen.value == Screen.RACING) {
                    _hud.value = raceEngine.hudSnapshot
                }
                delay(33L)
            }
        }
    }

    private fun applyPreferencesToEngine(p: GamePreferences) {
        raceEngine.selectedCar = p.selectedCar
        raceEngine.selectedLivery = p.selectedLivery
        raceEngine.activeTrackId = p.selectedTrack
        raceEngine.activeMode = p.selectedMode
        raceEngine.cameraMode = p.cameraMode
        raceEngine.autoGas = p.autoGas
        soundEngine.enabled = p.soundEnabled
        updateSensorRegistration(p.tiltSteering && _screen.value == Screen.RACING)
    }

    private fun updateSensorRegistration(shouldListen: Boolean) {
        sensorManager.unregisterListener(this)
        if (shouldListen && accelSensor != null) {
            sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            tiltSteerValue = 0f
            pushControl()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val rawX = when (rotation) {
            Surface.ROTATION_90 -> event.values[1]
            Surface.ROTATION_270 -> -event.values[1]
            Surface.ROTATION_180 -> event.values[0]
            else -> -event.values[0]
        }
        // Deadzone + smooth clamp
        val normalized = (rawX / 4.2f).coerceIn(-1f, 1f)
        val filtered = if (kotlin.math.abs(normalized) < 0.08f) 0f else normalized
        tiltSteerValue = tiltSteerValue * 0.65f + filtered * 0.35f
        pushControl()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun navigateTo(dest: Screen) {
        _screen.value = dest
        raceEngine.sceneMode = when (dest) {
            Screen.RACING -> SceneMode.RACE
            else -> SceneMode.SHOWROOM
        }
        updateSensorRegistration(_prefs.value.tiltSteering && dest == Screen.RACING)
    }

    fun startRace(trackOverride: TrackId? = null) {
        val p = _prefs.value
        val track = trackOverride ?: p.selectedTrack
        if (trackOverride != null) {
            viewModelScope.launch { repo.setSelectedTrack(trackOverride) }
        }
        val prevBest = p.bestLapTimesMs[track.id] ?: 0L
        currentControl = ControlInput()
        raceEngine.controlInput = currentControl
        raceEngine.sceneMode = SceneMode.RACE
        raceEngine.resetRace(track, p.selectedMode, p.selectedCar, p.selectedLivery, prevBest)
        _hud.value = raceEngine.hudSnapshot
        _screen.value = Screen.RACING
        updateSensorRegistration(p.tiltSteering)
    }

    fun nextTrackRace() {
        val tracks = TrackId.entries
        val nextIdx = (tracks.indexOf(_prefs.value.selectedTrack) + 1) % tracks.size
        startRace(tracks[nextIdx])
    }

    fun setPaused(paused: Boolean) {
        raceEngine.isPaused = paused
        _hud.value = raceEngine.hudSnapshot.copy(isPaused = paused)
    }

    fun setShowSettings(show: Boolean) {
        _showSettings.value = show
    }

    fun selectCar(car: CarModelType) {
        raceEngine.selectedCar = car
        viewModelScope.launch { repo.setSelectedCar(car) }
    }

    fun selectLivery(livery: LiveryColor) {
        raceEngine.selectedLivery = livery
        viewModelScope.launch { repo.setSelectedLivery(livery) }
    }

    fun selectTrack(track: TrackId) {
        viewModelScope.launch { repo.setSelectedTrack(track) }
    }

    fun selectMode(mode: RaceMode) {
        viewModelScope.launch { repo.setSelectedMode(mode) }
    }

    fun cycleCamera() {
        val modes = CameraMode.entries
        val next = modes[(modes.indexOf(_prefs.value.cameraMode) + 1) % modes.size]
        raceEngine.cameraMode = next
        viewModelScope.launch { repo.setCameraMode(next) }
    }

    fun toggleSound() {
        val next = !_prefs.value.soundEnabled
        soundEngine.enabled = next
        viewModelScope.launch { repo.setSoundEnabled(next) }
    }

    fun toggleAutoGas() {
        val next = !_prefs.value.autoGas
        raceEngine.autoGas = next
        viewModelScope.launch { repo.setAutoGas(next) }
    }

    fun toggleTiltSteering() {
        val next = !_prefs.value.tiltSteering
        updateSensorRegistration(next && _screen.value == Screen.RACING)
        viewModelScope.launch { repo.setTiltSteering(next) }
    }

    fun setSteerLeft(down: Boolean) {
        currentControl = currentControl.copy(steerLeft = down)
        pushControl()
    }

    fun setSteerRight(down: Boolean) {
        currentControl = currentControl.copy(steerRight = down)
        pushControl()
    }

    fun setBrake(down: Boolean) {
        currentControl = currentControl.copy(brake = down)
        pushControl()
    }

    fun setGas(down: Boolean) {
        currentControl = currentControl.copy(gas = down)
        pushControl()
    }

    fun setNitro(down: Boolean) {
        currentControl = currentControl.copy(nitro = down)
        pushControl()
    }

    fun rotateShowroom(deltaPx: Float) {
        raceEngine.showroomYaw += deltaPx * 0.0085f
    }

    fun setShowroomDragging(dragging: Boolean) {
        raceEngine.showroomDragActive = dragging
    }

    private fun pushControl() {
        raceEngine.controlInput = currentControl.copy(
            tiltSteer = if (_prefs.value.tiltSteering) tiltSteerValue else 0f
        )
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.unregisterListener(this)
        soundEngine.release()
    }
}
