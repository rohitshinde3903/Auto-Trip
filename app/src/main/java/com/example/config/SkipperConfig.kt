package com.example.config

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Central configuration model for Skipper automation and detection engine.
 */
data class SkipperConfig(
    // Detection Thresholds (0.0 to 1.0)
    val watchAdsThreshold: Float = 0.75f,
    val closeButtonThreshold: Float = 0.75f,

    // Timeouts and Delays (in milliseconds)
    val watchAdsTimeoutMs: Long = 15000L,
    val closeSearchTimeoutMs: Long = 35000L,
    val clickCooldownMs: Long = 1200L,
    val screenChangeDelayMs: Long = 1000L,
    val detectionIntervalMs: Long = 350L,
    val minWatchAdsDelayMs: Long = 1000L,
    val maxWatchAdsDelayMs: Long = 5000L,
    val randomizeWatchAdsDelay: Boolean = true,
    val closeAppearanceDelayMs: Long = 5000L, // Wait 5 seconds after close (X) appears before clicking
    val rotationsPerBatch: Int = 10, // After every 10 rotations
    val batchRestDurationMs: Long = 60000L, // 1 minute (60 seconds) gap after 10 rotations
    val enforceSingleClickPerTarget: Boolean = true,

    // Feature Toggles
    val watchAdsEnabled: Boolean = true,
    val closeButtonEnabled: Boolean = true,
    val accessibilityDetectionEnabled: Boolean = true,
    val visualDetectionEnabled: Boolean = true,
    val screenChangeDetectionEnabled: Boolean = true,

    // Debugging & Overlays
    val debugMode: Boolean = true,
    val showDebugOverlay: Boolean = true,
    val mockSimulationMode: Boolean = false
)

object ConfigManager {
    private val _config = MutableStateFlow(SkipperConfig())
    val config: StateFlow<SkipperConfig> = _config.asStateFlow()

    fun current(): SkipperConfig = _config.value

    fun updateConfig(update: (SkipperConfig) -> SkipperConfig) {
        _config.update(update)
    }

    fun resetToDefaults() {
        _config.value = SkipperConfig()
    }
}
