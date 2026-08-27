package com.example.automation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import com.example.accessibility.SkipperAccessibilityService
import com.example.config.ConfigManager
import com.example.config.SkipperConfig
import com.example.detection.CombinedDetector
import com.example.detection.DetectionMethod
import com.example.detection.DetectionResult
import com.example.detection.TargetDetector
import com.example.detection.TargetType
import com.example.screen.ScreenCaptureManager
import com.example.utils.SkipperLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AutomationController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var automationJob: Job? = null

    private var detector: TargetDetector = CombinedDetector()
    private var appContext: Context? = null

    private val _status = MutableStateFlow(AutomationStatusInfo())
    val status: StateFlow<AutomationStatusInfo> = _status.asStateFlow()

    private var lastClickTime = 0L
    private var stateStartTime = 0L
    private var lastClickedBounds = Rect()
    private var closeFirstSeenTimestamp = 0L
    private var watchAdClickedThisCycle = false
    private var closeClickedThisCycle = false

    fun init(context: Context) {
        appContext = context.applicationContext
        detector = CombinedDetector(context.applicationContext)
    }

    fun notifyAccessibilityConnected(service: SkipperAccessibilityService) {
        SkipperLogger.i("AutomationController", "Accessibility Service connected to controller")
    }

    fun onWindowOrContentChanged(packageName: String, className: String) {
        _status.update { it.copy(currentScreenName = "$packageName / $className") }
    }

    fun start() {
        if (_status.value.isRunning && !_status.value.isPaused) return

        if (_status.value.isPaused) {
            resume()
            return
        }

        SkipperLogger.a("AutomationController", "Starting Skipper automation engine...")
        stateStartTime = System.currentTimeMillis()
        watchAdClickedThisCycle = false
        closeClickedThisCycle = false
        closeFirstSeenTimestamp = 0L
        _status.update {
            it.copy(
                state = AutomationState.SEARCHING_WATCH_AD,
                isRunning = true,
                isPaused = false,
                lastAction = "Automation Started",
                lastActionTimestamp = getTimestamp(),
                statusSummary = "Active - Searching for Watch Ads button"
            )
        }

        automationJob?.cancel()
        automationJob = scope.launch {
            runAutomationLoop()
        }
    }

    fun pause() {
        if (!_status.value.isRunning || _status.value.isPaused) return
        SkipperLogger.a("AutomationController", "Automation paused by user")
        _status.update {
            it.copy(
                state = AutomationState.PAUSED,
                isPaused = true,
                lastAction = "Paused",
                lastActionTimestamp = getTimestamp(),
                statusSummary = "Paused"
            )
        }
    }

    fun resume() {
        if (!_status.value.isRunning || !_status.value.isPaused) return
        SkipperLogger.a("AutomationController", "Automation resumed")
        stateStartTime = System.currentTimeMillis()
        _status.update {
            it.copy(
                state = AutomationState.SEARCHING_WATCH_AD,
                isPaused = false,
                lastAction = "Resumed",
                lastActionTimestamp = getTimestamp(),
                statusSummary = "Active - Resumed search"
            )
        }
    }

    fun stop() {
        SkipperLogger.a("AutomationController", "Automation stopped by user")
        automationJob?.cancel()
        automationJob = null
        _status.update {
            it.copy(
                state = AutomationState.STOPPED,
                isRunning = false,
                isPaused = false,
                lastAction = "Stopped",
                lastActionTimestamp = getTimestamp(),
                statusSummary = "Automation stopped"
            )
        }
    }

    private suspend fun runAutomationLoop() {
        SkipperLogger.i("AutomationController", "Entering state machine loop")

        while (scope.isActive && _status.value.isRunning) {
            if (_status.value.isPaused) {
                delay(300)
                continue
            }

            val config = ConfigManager.current()
            val currentState = _status.value.state

            try {
                when (currentState) {
                    AutomationState.IDLE, AutomationState.STOPPED, AutomationState.PAUSED -> {
                        delay(200)
                    }

                    AutomationState.SEARCHING_WATCH_AD -> {
                        handleSearchingWatchAd(config)
                    }

                    AutomationState.WATCH_AD_FOUND -> {
                        handleWatchAdFound(config)
                    }

                    AutomationState.CLICKING_WATCH_AD -> {
                        handleClickingWatchAd(config)
                    }

                    AutomationState.WAITING_FOR_AD -> {
                        handleWaitingForAd(config)
                    }

                    AutomationState.SEARCHING_CLOSE_BUTTON -> {
                        handleSearchingCloseButton(config)
                    }

                    AutomationState.CLOSE_BUTTON_FOUND -> {
                        handleCloseButtonFound(config)
                    }

                    AutomationState.CLICKING_CLOSE -> {
                        handleClickingClose(config)
                    }

                    AutomationState.WAITING_FOR_NEXT_SCREEN -> {
                        handleWaitingForNextScreen(config)
                    }
                }
            } catch (e: Exception) {
                SkipperLogger.e("AutomationController", "Error in state cycle $currentState: ${e.message}", e)
            }

            delay(config.detectionIntervalMs)
        }

        SkipperLogger.i("AutomationController", "Exited state machine loop")
    }

    private suspend fun handleSearchingWatchAd(config: SkipperConfig) {
        incrementAttempts()

        // Reset per-cycle flags for a fresh rotation
        watchAdClickedThisCycle = false
        closeClickedThisCycle = false
        closeFirstSeenTimestamp = 0L

        val rootNode = SkipperAccessibilityService.instance?.getActiveRootNode()
        val screenshot = if (config.visualDetectionEnabled) ScreenCaptureManager.captureScreen() else null

        val result = detector.detect(TargetType.WATCH_ADS, rootNode, screenshot, config)

        if (result.found) {
            SkipperLogger.i("AutomationController", "Watch Ads detected with ${(result.confidence * 100).toInt()}% confidence (${result.detectionMethod.displayName})")
            _status.update {
                it.copy(
                    state = AutomationState.WATCH_AD_FOUND,
                    lastDetectedTarget = TargetType.WATCH_ADS,
                    lastConfidence = result.confidence,
                    lastDetectionMethod = result.detectionMethod,
                    targetBounds = result.bounds,
                    statusSummary = "Watch Ads detected! Preparing click..."
                )
            }
        } else {
            // Check for timeout
            val elapsed = System.currentTimeMillis() - stateStartTime
            if (elapsed > config.watchAdsTimeoutMs && config.watchAdsTimeoutMs > 0) {
                SkipperLogger.d("AutomationController", "Watch Ads search timeout ($elapsed ms), continuing safe polling...")
                stateStartTime = System.currentTimeMillis()
            }
        }
    }

    private suspend fun handleWatchAdFound(config: SkipperConfig) {
        if (config.enforceSingleClickPerTarget && watchAdClickedThisCycle) {
            SkipperLogger.w("AutomationController", "Watch Ads button already clicked in this rotation. Skipping duplicate click.")
            _status.update {
                it.copy(
                    state = AutomationState.WAITING_FOR_AD,
                    statusSummary = "Watch Ads already clicked once. Transitioning to Ad screen..."
                )
            }
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastClickTime < config.clickCooldownMs) {
            delay(150)
            return
        }

        _status.update {
            it.copy(
                state = AutomationState.CLICKING_WATCH_AD,
                statusSummary = "Executing single tap on Watch Ads button"
            )
        }
    }

    private suspend fun handleClickingWatchAd(config: SkipperConfig) {
        if (config.enforceSingleClickPerTarget && watchAdClickedThisCycle) {
            SkipperLogger.w("AutomationController", "Watch Ads button already clicked. Moving to ad wait state.")
            _status.update {
                it.copy(
                    state = AutomationState.WAITING_FOR_AD,
                    statusSummary = "Watch Ads already clicked once."
                )
            }
            return
        }

        val bounds = _status.value.targetBounds
        val service = SkipperAccessibilityService.instance

        // Randomized gap between 1 to 5 seconds before pressing Watch Ads button
        val gapMs = if (config.randomizeWatchAdsDelay && config.maxWatchAdsDelayMs >= config.minWatchAdsDelayMs) {
            if (config.maxWatchAdsDelayMs == config.minWatchAdsDelayMs) {
                config.minWatchAdsDelayMs
            } else {
                kotlin.random.Random.nextLong(config.minWatchAdsDelayMs, config.maxWatchAdsDelayMs + 1)
            }
        } else {
            0L
        }

        if (gapMs > 0) {
            val seconds = String.format(Locale.US, "%.1fs", gapMs / 1000f)
            SkipperLogger.i("AutomationController", "Applying randomized gap of $seconds before tapping Watch Ads button")
            _status.update {
                it.copy(
                    statusSummary = "Waiting randomized gap ($seconds) before tapping Watch Ads..."
                )
            }
            delay(gapMs)
        }

        val clickX = bounds.centerX()
        val clickY = bounds.centerY()

        SkipperLogger.a("AutomationController", "Tapping Watch Ads button once at ($clickX, $clickY)")

        if (service != null && clickX > 0 && clickY > 0) {
            service.performClickAt(clickX, clickY)
        }

        watchAdClickedThisCycle = true
        lastClickTime = System.currentTimeMillis()
        lastClickedBounds = bounds
        stateStartTime = System.currentTimeMillis()

        _status.update {
            it.copy(
                state = AutomationState.WAITING_FOR_AD,
                watchAdsClickedCount = it.watchAdsClickedCount + 1,
                lastAction = "Tapped Watch Ads (1x)",
                lastActionTimestamp = getTimestamp(),
                statusSummary = "Tapped Watch Ads once. Waiting for ad to load..."
            )
        }

        // Screen transition delay
        delay(config.screenChangeDelayMs)
    }

    private suspend fun handleWaitingForAd(config: SkipperConfig) {
        delay(config.screenChangeDelayMs)
        stateStartTime = System.currentTimeMillis()
        closeFirstSeenTimestamp = 0L
        SkipperLogger.i("AutomationController", "Ad transition window elapsed. Searching for close button...")
        _status.update {
            it.copy(
                state = AutomationState.SEARCHING_CLOSE_BUTTON,
                statusSummary = "Searching for Close / X button on ad screen"
            )
        }
    }

    private suspend fun handleSearchingCloseButton(config: SkipperConfig) {
        incrementAttempts()

        val rootNode = SkipperAccessibilityService.instance?.getActiveRootNode()
        val screenshot = if (config.visualDetectionEnabled) ScreenCaptureManager.captureScreen() else null

        val result = detector.detect(TargetType.CLOSE_BUTTON, rootNode, screenshot, config)

        if (result.found) {
            if (closeFirstSeenTimestamp == 0L) {
                closeFirstSeenTimestamp = System.currentTimeMillis()
                SkipperLogger.i("AutomationController", "Close (X) button first appeared at $closeFirstSeenTimestamp. Starting 5s countdown.")
            }

            val elapsedSinceAppearance = System.currentTimeMillis() - closeFirstSeenTimestamp
            val remainingDelayMs = (config.closeAppearanceDelayMs - elapsedSinceAppearance).coerceAtLeast(0L)

            if (remainingDelayMs > 0L) {
                val remainingSec = String.format(Locale.US, "%.1fs", remainingDelayMs / 1000f)
                _status.update {
                    it.copy(
                        state = AutomationState.SEARCHING_CLOSE_BUTTON,
                        lastDetectedTarget = TargetType.CLOSE_BUTTON,
                        lastConfidence = result.confidence,
                        lastDetectionMethod = result.detectionMethod,
                        targetBounds = result.bounds,
                        statusSummary = "Close (X) detected! Waiting 5s appearance delay (${remainingSec} remaining)..."
                    )
                }
                delay(300L)
                return
            }

            SkipperLogger.i("AutomationController", "Close (X) button 5s delay elapsed with ${(result.confidence * 100).toInt()}% confidence (${result.detectionMethod.displayName})")
            _status.update {
                it.copy(
                    state = AutomationState.CLOSE_BUTTON_FOUND,
                    lastDetectedTarget = TargetType.CLOSE_BUTTON,
                    lastConfidence = result.confidence,
                    lastDetectionMethod = result.detectionMethod,
                    targetBounds = result.bounds,
                    statusSummary = "Close (X) 5s elapsed! Preparing single click..."
                )
            }
        } else {
            // If close button disappeared, reset appearance timer
            closeFirstSeenTimestamp = 0L

            val elapsed = System.currentTimeMillis() - stateStartTime
            if (elapsed > config.closeSearchTimeoutMs && config.closeSearchTimeoutMs > 0) {
                SkipperLogger.w("AutomationController", "Close button search timeout exceeded ($elapsed ms), re-verifying screen state...")
                stateStartTime = System.currentTimeMillis()
            }
        }
    }

    private suspend fun handleCloseButtonFound(config: SkipperConfig) {
        if (config.enforceSingleClickPerTarget && closeClickedThisCycle) {
            SkipperLogger.w("AutomationController", "Close button already clicked in this rotation. Skipping duplicate click.")
            _status.update {
                it.copy(
                    state = AutomationState.WAITING_FOR_NEXT_SCREEN,
                    statusSummary = "Close button already tapped once. Returning to main screen..."
                )
            }
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastClickTime < config.clickCooldownMs) {
            delay(150)
            return
        }

        _status.update {
            it.copy(
                state = AutomationState.CLICKING_CLOSE,
                statusSummary = "Executing single tap on Close button"
            )
        }
    }

    private suspend fun handleClickingClose(config: SkipperConfig) {
        if (config.enforceSingleClickPerTarget && closeClickedThisCycle) {
            SkipperLogger.w("AutomationController", "Close button already tapped. Advancing state.")
            _status.update {
                it.copy(
                    state = AutomationState.WAITING_FOR_NEXT_SCREEN,
                    statusSummary = "Close button already tapped once."
                )
            }
            return
        }

        val bounds = _status.value.targetBounds
        val service = SkipperAccessibilityService.instance

        val clickX = bounds.centerX()
        val clickY = bounds.centerY()

        SkipperLogger.a("AutomationController", "Tapping Close (X) button once at ($clickX, $clickY)")

        if (service != null && clickX > 0 && clickY > 0) {
            service.performClickAt(clickX, clickY)
        }

        closeClickedThisCycle = true
        lastClickTime = System.currentTimeMillis()
        lastClickedBounds = bounds
        stateStartTime = System.currentTimeMillis()

        _status.update {
            it.copy(
                state = AutomationState.WAITING_FOR_NEXT_SCREEN,
                closeClickedCount = it.closeClickedCount + 1,
                lastAction = "Tapped Close (1x)",
                lastActionTimestamp = getTimestamp(),
                statusSummary = "Tapped Close button once. Verifying completed rotation..."
            )
        }

        delay(config.screenChangeDelayMs)
    }

    private suspend fun handleWaitingForNextScreen(config: SkipperConfig) {
        delay(config.screenChangeDelayMs)
        stateStartTime = System.currentTimeMillis()

        val newCompletedRotations = _status.value.completedRotations + 1
        val newRotationsInBatch = _status.value.rotationsInCurrentBatch + 1

        SkipperLogger.i("AutomationController", "Completed rotation #$newCompletedRotations ($newRotationsInBatch/${config.rotationsPerBatch} in current batch)")

        if (newRotationsInBatch >= config.rotationsPerBatch) {
            // 10 rotations completed -> 1 minute gap
            SkipperLogger.a("AutomationController", "Reached ${config.rotationsPerBatch} rotations! Initiating 1 minute rest period.")
            val totalSeconds = (config.batchRestDurationMs / 1000L).toInt()

            for (secRemaining in totalSeconds downTo 1) {
                if (!_status.value.isRunning || _status.value.isPaused) break
                _status.update {
                    it.copy(
                        completedRotations = newCompletedRotations,
                        rotationsInCurrentBatch = 0,
                        restTimeRemainingSeconds = secRemaining,
                        statusSummary = "Batch of ${config.rotationsPerBatch} complete. Resting: ${secRemaining}s remaining..."
                    )
                }
                delay(1000L)
            }

            _status.update {
                it.copy(
                    completedRotations = newCompletedRotations,
                    rotationsInCurrentBatch = 0,
                    restTimeRemainingSeconds = 0,
                    state = AutomationState.SEARCHING_WATCH_AD,
                    lastAction = "1-Min Rest Completed",
                    lastActionTimestamp = getTimestamp(),
                    statusSummary = "Rest period complete. Resuming next batch..."
                )
            }
        } else {
            _status.update {
                it.copy(
                    completedRotations = newCompletedRotations,
                    rotationsInCurrentBatch = newRotationsInBatch,
                    restTimeRemainingSeconds = 0,
                    state = AutomationState.SEARCHING_WATCH_AD,
                    statusSummary = "Rotation #$newCompletedRotations complete ($newRotationsInBatch/${config.rotationsPerBatch}). Searching Watch Ads..."
                )
            }
        }
    }

    private fun incrementAttempts() {
        _status.update { it.copy(attemptsCount = it.attemptsCount + 1) }
    }

    private fun getTimestamp(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }

    /**
     * Simulated testbed injection for direct in-app interactive testing.
     */
    fun simulateTargetDetected(type: TargetType, bounds: Rect, confidence: Float = 0.95f) {
        SkipperLogger.i("AutomationController", "SIMULATION: Injected detected target: ${type.displayName}")
        _status.update {
            it.copy(
                lastDetectedTarget = type,
                lastConfidence = confidence,
                lastDetectionMethod = DetectionMethod.SIMULATION,
                targetBounds = bounds
            )
        }
    }
}
