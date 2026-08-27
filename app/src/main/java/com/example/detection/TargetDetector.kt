package com.example.detection

import android.graphics.Bitmap
import android.view.accessibility.AccessibilityNodeInfo
import com.example.config.SkipperConfig

/**
 * Interface isolating target detection algorithms.
 * Implementations can detect via Accessibility hierarchy, Visual screenshot matching, or Simulation.
 */
interface TargetDetector {
    suspend fun detect(
        targetType: TargetType,
        rootNode: AccessibilityNodeInfo?,
        screenshot: Bitmap?,
        config: SkipperConfig
    ): DetectionResult
}
