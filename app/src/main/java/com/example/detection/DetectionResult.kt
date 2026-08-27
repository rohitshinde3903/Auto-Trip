package com.example.detection

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

enum class TargetType(val displayName: String) {
    NONE("None"),
    WATCH_ADS("Watch Ads Button"),
    CLOSE_BUTTON("Close (X) Button")
}

enum class DetectionMethod(val displayName: String) {
    ACCESSIBILITY("Accessibility Hierarchy"),
    VISUAL("Visual Template Matching"),
    SIMULATION("Simulation Testbed")
}

data class DetectionResult(
    val found: Boolean = false,
    val targetType: TargetType = TargetType.NONE,
    val centerX: Int = 0,
    val centerY: Int = 0,
    val bounds: Rect = Rect(),
    val confidence: Float = 0.0f,
    val detectionMethod: DetectionMethod = DetectionMethod.ACCESSIBILITY,
    val nodeInfo: AccessibilityNodeInfo? = null,
    val details: String = ""
) {
    companion object {
        fun notFound(targetType: TargetType, reason: String = ""): DetectionResult {
            return DetectionResult(
                found = false,
                targetType = targetType,
                confidence = 0f,
                details = reason
            )
        }
    }
}
