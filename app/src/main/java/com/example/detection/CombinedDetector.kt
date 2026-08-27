package com.example.detection

import android.content.Context
import android.graphics.Bitmap
import android.view.accessibility.AccessibilityNodeInfo
import com.example.config.SkipperConfig
import com.example.utils.SkipperLogger

/**
 * Composite detector orchestrating Method 1 (Accessibility tree) and Method 2 (Visual screenshot).
 */
class CombinedDetector(context: Context? = null) : TargetDetector {

    private val accessibilityDetector = AccessibilityDetector()
    private val visualDetector = VisualDetector(context)

    override suspend fun detect(
        targetType: TargetType,
        rootNode: AccessibilityNodeInfo?,
        screenshot: Bitmap?,
        config: SkipperConfig
    ): DetectionResult {
        // 1. Accessibility detection (Method 1 - primary)
        if (config.accessibilityDetectionEnabled && rootNode != null) {
            val aResult = accessibilityDetector.detect(targetType, rootNode, screenshot, config)
            if (aResult.found && aResult.confidence >= when (targetType) {
                    TargetType.WATCH_ADS -> config.watchAdsThreshold
                    TargetType.CLOSE_BUTTON -> config.closeButtonThreshold
                    TargetType.NONE -> 0.5f
                }) {
                return aResult
            }
        }

        // 2. Visual template & feature detection (Method 2 - fallback / visual)
        if (config.visualDetectionEnabled && screenshot != null) {
            val vResult = visualDetector.detect(targetType, rootNode, screenshot, config)
            if (vResult.found && vResult.confidence >= when (targetType) {
                    TargetType.WATCH_ADS -> config.watchAdsThreshold
                    TargetType.CLOSE_BUTTON -> config.closeButtonThreshold
                    TargetType.NONE -> 0.5f
                }) {
                return vResult
            }
        }

        return DetectionResult.notFound(targetType, "Target not detected by Accessibility or Visual methods")
    }
}
