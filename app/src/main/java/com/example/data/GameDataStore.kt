package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "apex_velocity_prefs"
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_CAR = stringPreferencesKey("selected_car")
        val SELECTED_LIVERY = stringPreferencesKey("selected_livery")
        val SELECTED_TRACK = stringPreferencesKey("selected_track")
        val SELECTED_MODE = stringPreferencesKey("selected_mode")
        val CAMERA_MODE = stringPreferencesKey("camera_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val AUTO_GAS = booleanPreferencesKey("auto_gas")
        val TILT_STEERING = booleanPreferencesKey("tilt_steering")
        val TOTAL_WINS = intPreferencesKey("total_wins")
        val TOTAL_DRIFT = longPreferencesKey("total_drift")
        fun bestLapKey(trackId: String) = longPreferencesKey("best_lap_$trackId")
    }

    val preferences: Flow<GamePreferences> = context.gameDataStore.data.map { prefs ->
        val carId = prefs[Keys.SELECTED_CAR]
        val liveryId = prefs[Keys.SELECTED_LIVERY]
        val trackId = prefs[Keys.SELECTED_TRACK]
        val modeName = prefs[Keys.SELECTED_MODE]
        val camName = prefs[Keys.CAMERA_MODE]

        val bestLaps = buildMap {
            TrackId.entries.forEach { t ->
                val ms = prefs[Keys.bestLapKey(t.id)] ?: 0L
                if (ms > 0L) put(t.id, ms)
            }
        }

        GamePreferences(
            selectedCar = CarModelType.entries.find { it.id == carId } ?: CarModelType.APEX_GT,
            selectedLivery = LiveryColor.entries.find { it.id == liveryId } ?: LiveryColor.CRIMSON,
            selectedTrack = TrackId.entries.find { it.id == trackId } ?: TrackId.MONACO_BAY,
            selectedMode = RaceMode.entries.find { it.name == modeName } ?: RaceMode.GRAND_PRIX,
            cameraMode = CameraMode.entries.find { it.name == camName } ?: CameraMode.CHASE,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            autoGas = prefs[Keys.AUTO_GAS] ?: true,
            tiltSteering = prefs[Keys.TILT_STEERING] ?: false,
            totalWins = prefs[Keys.TOTAL_WINS] ?: 0,
            totalDriftPoints = prefs[Keys.TOTAL_DRIFT] ?: 0L,
            bestLapTimesMs = bestLaps,
        )
    }

    suspend fun setSelectedCar(car: CarModelType) {
        context.gameDataStore.edit { it[Keys.SELECTED_CAR] = car.id }
    }

    suspend fun setSelectedLivery(livery: LiveryColor) {
        context.gameDataStore.edit { it[Keys.SELECTED_LIVERY] = livery.id }
    }

    suspend fun setSelectedTrack(track: TrackId) {
        context.gameDataStore.edit { it[Keys.SELECTED_TRACK] = track.id }
    }

    suspend fun setSelectedMode(mode: RaceMode) {
        context.gameDataStore.edit { it[Keys.SELECTED_MODE] = mode.name }
    }

    suspend fun setCameraMode(mode: CameraMode) {
        context.gameDataStore.edit { it[Keys.CAMERA_MODE] = mode.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setAutoGas(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.AUTO_GAS] = enabled }
    }

    suspend fun setTiltSteering(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.TILT_STEERING] = enabled }
    }

    suspend fun recordRaceResult(result: RaceResult) {
        context.gameDataStore.edit { prefs ->
            if (result.mode == RaceMode.GRAND_PRIX && result.position == 1) {
                prefs[Keys.TOTAL_WINS] = (prefs[Keys.TOTAL_WINS] ?: 0) + 1
            }
            prefs[Keys.TOTAL_DRIFT] = (prefs[Keys.TOTAL_DRIFT] ?: 0L) + result.driftBonus.toLong()
            val lapKey = Keys.bestLapKey(result.track.id)
            val prev = prefs[lapKey] ?: 0L
            if (result.bestLapMs > 0L && (prev == 0L || result.bestLapMs < prev)) {
                prefs[lapKey] = result.bestLapMs
            }
        }
    }
}
