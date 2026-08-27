package com.example.automation

import android.graphics.Rect
import com.example.detection.DetectionMethod
import com.example.detection.TargetType

enum class AutomationState(val displayName: String) {
    IDLE("Idle"),
    SEARCHING_WATCH_AD("Searching Watch Ads"),
    WATCH_AD_FOUND("Watch Ads Found"),
    CLICKING_WATCH_AD("Tapping Watch Ads"),
    WAITING_FOR_AD("Waiting for Advertisement"),
    SEARCHING_CLOSE_BUTTON("Searching Close (X) Button"),
    CLOSE_BUTTON_FOUND("Close Button Found"),
    CLICKING_CLOSE("Tapping Close Button"),
    WAITING_FOR_NEXT_SCREEN("Waiting for Next Screen"),
    PAUSED("Paused"),
    STOPPED("Stopped")
}

data class AutomationStatusInfo(
    val state: AutomationState = AutomationState.IDLE,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val attemptsCount: Long = 0L,
    val watchAdsClickedCount: Int = 0,
    val closeClickedCount: Int = 0,
    val completedRotations: Int = 0,
    val rotationsInCurrentBatch: Int = 0,
    val restTimeRemainingSeconds: Int = 0,
    val lastAction: String = "None",
    val lastActionTimestamp: String = "--:--:--",
    val lastDetectedTarget: TargetType = TargetType.NONE,
    val lastConfidence: Float = 0.0f,
    val lastDetectionMethod: DetectionMethod = DetectionMethod.ACCESSIBILITY,
    val targetBounds: Rect = Rect(),
    val currentScreenName: String = "Unknown Screen",
    val statusSummary: String = "Ready to start"
)
