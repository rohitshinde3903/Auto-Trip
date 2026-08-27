package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.accessibility.SkipperAccessibilityService
import com.example.automation.AutomationController
import com.example.screen.ScreenCaptureManager
import com.example.ui.DebugScreen
import com.example.ui.HomeScreen
import com.example.ui.SettingsScreen
import com.example.ui.SetupScreen
import com.example.ui.SimulationScreen
import com.example.ui.theme.MyApplicationTheme

enum class AppDestination {
    SETUP,
    HOME,
    SETTINGS,
    DEBUG,
    SIMULATION
}

class MainActivity : ComponentActivity() {

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ScreenCaptureManager.onMediaProjectionResult(this, result.resultCode, data)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AutomationController.init(this)

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val isOverlayGranted = Settings.canDrawOverlays(this)
                    val isAccessibilityGranted = SkipperAccessibilityService.isAccessibilityEnabled(this)
                    val initialDestination = if (isOverlayGranted && isAccessibilityGranted) {
                        AppDestination.HOME
                    } else {
                        AppDestination.SETUP
                    }

                    var currentDestination by remember { mutableStateOf(initialDestination) }

                    when (currentDestination) {
                        AppDestination.SETUP -> {
                            SetupScreen(
                                onRequestScreenCapture = { requestScreenCapture() },
                                onNavigateToHome = { currentDestination = AppDestination.HOME }
                            )
                        }

                        AppDestination.HOME -> {
                            HomeScreen(
                                onOpenSetup = { currentDestination = AppDestination.SETUP },
                                onOpenSettings = { currentDestination = AppDestination.SETTINGS },
                                onOpenDebug = { currentDestination = AppDestination.DEBUG },
                                onOpenSimulation = { currentDestination = AppDestination.SIMULATION }
                            )
                        }

                        AppDestination.SETTINGS -> {
                            SettingsScreen(
                                onBack = { currentDestination = AppDestination.HOME }
                            )
                        }

                        AppDestination.DEBUG -> {
                            DebugScreen(
                                onBack = { currentDestination = AppDestination.HOME }
                            )
                        }

                        AppDestination.SIMULATION -> {
                            SimulationScreen(
                                onBack = { currentDestination = AppDestination.HOME }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun requestScreenCapture() {
        val mpManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mpManager != null) {
            mediaProjectionLauncher.launch(mpManager.createScreenCaptureIntent())
        }
    }
}
