package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Screen
import com.example.game.RacingGLView
import com.example.ui.MainViewModel
import com.example.ui.components.SettingsDialog
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RacingHudScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.TrackSelectScreen
import com.example.ui.theme.ApexVelocityTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            ApexVelocityTheme {
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val prefs by viewModel.prefs.collectAsStateWithLifecycle()
                val hud by viewModel.hud.collectAsStateWithLifecycle()
                val lastResult by viewModel.lastResult.collectAsStateWithLifecycle()
                val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()

                val lifecycleOwner = LocalLifecycleOwner.current
                val glView = remember { RacingGLView(this@MainActivity, viewModel.raceEngine) }

                DisposableEffect(lifecycleOwner, glView) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> glView.onResume()
                            Lifecycle.Event.ON_PAUSE -> glView.onPause()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Single persistent hardware-accelerated 3D OpenGL ES surface
                    AndroidView(
                        factory = { glView },
                        modifier = Modifier.fillMaxSize(),
                    )

                    when (screen) {
                        Screen.HOME -> HomeScreen(
                            prefs = prefs,
                            onRaceNow = { viewModel.startRace() },
                            onOpenGarage = { viewModel.navigateTo(Screen.GARAGE) },
                            onOpenTracks = { viewModel.navigateTo(Screen.TRACKS) },
                            onOpenSettings = { viewModel.setShowSettings(true) },
                        )
                        Screen.GARAGE -> GarageScreen(
                            prefs = prefs,
                            onSelectCar = viewModel::selectCar,
                            onSelectLivery = viewModel::selectLivery,
                            onRotateShowroom = viewModel::rotateShowroom,
                            onDragStateChange = viewModel::setShowroomDragging,
                            onRaceNow = { viewModel.startRace() },
                            onBack = { viewModel.navigateTo(Screen.HOME) },
                        )
                        Screen.TRACKS -> TrackSelectScreen(
                            prefs = prefs,
                            onSelectTrack = viewModel::selectTrack,
                            onSelectMode = viewModel::selectMode,
                            onStartRace = { viewModel.startRace(it) },
                            onBack = { viewModel.navigateTo(Screen.HOME) },
                        )
                        Screen.RACING -> RacingHudScreen(
                            hud = hud,
                            prefs = prefs,
                            miniMapOutline = viewModel.raceEngine.track.miniMapOutline,
                            onSteerLeft = viewModel::setSteerLeft,
                            onSteerRight = viewModel::setSteerRight,
                            onBrake = viewModel::setBrake,
                            onGas = viewModel::setGas,
                            onNitro = viewModel::setNitro,
                            onCycleCamera = viewModel::cycleCamera,
                            onToggleSound = viewModel::toggleSound,
                            onSetPaused = viewModel::setPaused,
                            onRestart = { viewModel.startRace() },
                            onOpenSettings = { viewModel.setShowSettings(true) },
                            onQuitToHome = {
                                viewModel.setPaused(false)
                                viewModel.navigateTo(Screen.HOME)
                            },
                        )
                        Screen.RESULTS -> ResultsScreen(
                            result = lastResult,
                            onRaceAgain = { viewModel.startRace() },
                            onNextTrack = { viewModel.nextTrackRace() },
                            onOpenGarage = { viewModel.navigateTo(Screen.GARAGE) },
                            onHome = { viewModel.navigateTo(Screen.HOME) },
                        )
                    }

                    if (showSettings) {
                        SettingsDialog(
                            prefs = prefs,
                            onToggleSound = viewModel::toggleSound,
                            onToggleAutoGas = viewModel::toggleAutoGas,
                            onToggleTilt = viewModel::toggleTiltSteering,
                            onDismiss = { viewModel.setShowSettings(false) },
                        )
                    }
                }
            }
        }
    }
}
