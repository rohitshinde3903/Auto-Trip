package com.example.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import com.example.config.SkipperConfig
import com.example.utils.SkipperLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Visual screenshot-based detector that uses template matching and visual feature heuristics.
 * Supports loading external PNG reference images from assets (e.g. assets/watch_ads_reference.png, assets/close_reference.png).
 */
class VisualDetector(private val context: Context? = null) : TargetDetector {

    private var watchAdsTemplate: Bitmap? = null
    private var closeTemplate: Bitmap? = null
    private var templatesLoaded = false

    init {
        loadTemplates()
    }

    private fun loadTemplates() {
        if (context == null || templatesLoaded) return
        try {
            val assetManager = context.assets
            watchAdsTemplate = loadBitmapFromAsset(assetManager, "watch_ads_reference.png")
            closeTemplate = loadBitmapFromAsset(assetManager, "close_reference.png")
            templatesLoaded = true
            if (watchAdsTemplate != null || closeTemplate != null) {
                SkipperLogger.i("VisualDetector", "Loaded reference template images from assets")
            }
        } catch (e: Exception) {
            SkipperLogger.w("VisualDetector", "Could not load assets templates: ${e.message}")
        }
    }

    private fun loadBitmapFromAsset(assetManager: android.content.res.AssetManager, filename: String): Bitmap? {
        return try {
            val isStream: InputStream = assetManager.open(filename)
            val bmp = BitmapFactory.decodeStream(isStream)
            isStream.close()
            bmp
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun detect(
        targetType: TargetType,
        rootNode: android.view.accessibility.AccessibilityNodeInfo?,
        screenshot: Bitmap?,
        config: SkipperConfig
    ): DetectionResult = withContext(Dispatchers.Default) {
        if (screenshot == null) {
            return@withContext DetectionResult.notFound(targetType, "Screenshot bitmap is null")
        }

        loadTemplates()

        when (targetType) {
            TargetType.WATCH_ADS -> detectWatchAdsVisual(screenshot, config)
            TargetType.CLOSE_BUTTON -> detectCloseButtonVisual(screenshot, config)
            TargetType.NONE -> DetectionResult.notFound(TargetType.NONE)
        }
    }

    private fun detectWatchAdsVisual(screenshot: Bitmap, config: SkipperConfig): DetectionResult {
        // If reference template image is available, run template matching
        val template = watchAdsTemplate
        if (template != null && !template.isRecycled) {
            val match = matchTemplate(screenshot, template, searchRegion = Rect(0, screenshot.height / 3, screenshot.width, screenshot.height))
            if (match.confidence >= config.watchAdsThreshold) {
                return DetectionResult(
                    found = true,
                    targetType = TargetType.WATCH_ADS,
                    centerX = match.bounds.centerX(),
                    centerY = match.bounds.centerY(),
                    bounds = match.bounds,
                    confidence = match.confidence,
                    detectionMethod = DetectionMethod.VISUAL,
                    details = "Template matched with ${(match.confidence * 100).toInt()}% confidence"
                )
            }
        }

        // Fallback: visual feature detection for pill button centered around middle-bottom
        val result = searchPillButtonFeature(screenshot, config.watchAdsThreshold)
        return result
    }

    private fun detectCloseButtonVisual(screenshot: Bitmap, config: SkipperConfig): DetectionResult {
        // If reference template image is available, run template matching
        val template = closeTemplate
        if (template != null && !template.isRecycled) {
            // Close buttons are predominantly in the top 30% of screen
            val topRegion = Rect(0, 0, screenshot.width, (screenshot.height * 0.35f).toInt())
            val match = matchTemplate(screenshot, template, searchRegion = topRegion)
            if (match.confidence >= config.closeButtonThreshold) {
                return DetectionResult(
                    found = true,
                    targetType = TargetType.CLOSE_BUTTON,
                    centerX = match.bounds.centerX(),
                    centerY = match.bounds.centerY(),
                    bounds = match.bounds,
                    confidence = match.confidence,
                    detectionMethod = DetectionMethod.VISUAL,
                    details = "Close template matched with ${(match.confidence * 100).toInt()}% confidence"
                )
            }
        }

        // Fallback: search for high-contrast circular 'X' button in top right / left corners
        return searchCloseButtonFeature(screenshot, config.closeButtonThreshold)
    }

    /**
     * Normalized 2D template matching with multi-scale downsampling for performance.
     */
    private fun matchTemplate(source: Bitmap, template: Bitmap, searchRegion: Rect): MatchCandidate {
        val sW = source.width
        val sH = source.height
        val tW = template.width
        val tH = template.height

        if (tW > sW || tH > sH) {
            return MatchCandidate(Rect(), 0.0f)
        }

        // Search within searchRegion boundaries
        val startX = max(0, searchRegion.left)
        val endX = min(sW - tW, searchRegion.right)
        val startY = max(0, searchRegion.top)
        val endY = min(sH - tH, searchRegion.bottom)

        val step = max(4, min(tW, tH) / 10)
        var bestX = startX
        var bestY = startY
        var bestScore = 0.0f

        // Fast coarse grid search
        for (y in startY until endY step step) {
            for (x in startX until endX step step) {
                val score = computeNormalizedCrossCorrelation(source, template, x, y, sampleStep = 3)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        // Fine grid refinement around best point
        val refineStartX = max(startX, bestX - step)
        val refineEndX = min(endX, bestX + step)
        val refineStartY = max(startY, bestY - step)
        val refineEndY = min(endY, bestY + step)

        for (y in refineStartY until refineEndY) {
            for (x in refineStartX until refineEndX) {
                val score = computeNormalizedCrossCorrelation(source, template, x, y, sampleStep = 1)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        return MatchCandidate(
            bounds = Rect(bestX, bestY, bestX + tW, bestY + tH),
            confidence = bestScore
        )
    }

    private fun computeNormalizedCrossCorrelation(
        source: Bitmap,
        template: Bitmap,
        startX: Int,
        startY: Int,
        sampleStep: Int = 2
    ): Float {
        var sumT = 0.0
        var sumS = 0.0
        var sumTS = 0.0
        var sumSqT = 0.0
        var sumSqS = 0.0
        var count = 0

        val tW = template.width
        val tH = template.height

        for (ty in 0 until tH step sampleStep) {
            for (tx in 0 until tW step sampleStep) {
                val tp = template.getPixel(tx, ty)
                val sp = source.getPixel(startX + tx, startY + ty)

                // Luminance calculation
                val tLum = (Color.red(tp) * 0.299 + Color.green(tp) * 0.587 + Color.blue(tp) * 0.114)
                val sLum = (Color.red(sp) * 0.299 + Color.green(sp) * 0.587 + Color.blue(sp) * 0.114)

                sumT += tLum
                sumS += sLum
                sumTS += (tLum * sLum)
                sumSqT += (tLum * tLum)
                sumSqS += (sLum * sLum)
                count++
            }
        }

        if (count == 0) return 0f

        val numerator = sumTS - (sumT * sumS / count)
        val denomT = sumSqT - (sumT * sumT / count)
        val denomS = sumSqS - (sumS * sumS / count)
        val denom = sqrt(max(0.0, denomT * denomS))

        return if (denom > 0.0001) {
            val corr = (numerator / denom).toFloat()
            max(0.0f, corr)
        } else {
            0.0f
        }
    }

    /**
     * Visual feature heuristic for "Watch Ads" pill button:
     * Scans the 40%-80% vertical region for horizontal high-contrast rounded rect outline or bright text.
     */
    private fun searchPillButtonFeature(screenshot: Bitmap, threshold: Float): DetectionResult {
        val width = screenshot.width
        val height = screenshot.height

        val yMin = (height * 0.45f).toInt()
        val yMax = (height * 0.85f).toInt()
        val xCenter = width / 2
        val searchRadiusX = (width * 0.35f).toInt()

        var bestY = -1
        var bestContrast = 0.0f

        for (y in yMin until yMax step 10) {
            val centerPixel = screenshot.getPixel(xCenter, y)
            val leftPixel = screenshot.getPixel(max(0, xCenter - searchRadiusX), y)
            val rightPixel = screenshot.getPixel(min(width - 1, xCenter + searchRadiusX), y)

            val centerLum = getLuminance(centerPixel)
            val leftLum = getLuminance(leftPixel)
            val rightLum = getLuminance(rightPixel)

            // Look for button container contrast
            val diff = abs(centerLum - leftLum) + abs(centerLum - rightLum)
            if (diff > bestContrast) {
                bestContrast = diff
                bestY = y
            }
        }

        val estimatedConfidence = min(0.92f, (bestContrast / 300.0f))
        if (bestY != -1 && estimatedConfidence >= threshold) {
            val buttonWidth = (width * 0.55f).toInt()
            val buttonHeight = (height * 0.07f).toInt()
            val bounds = Rect(
                xCenter - buttonWidth / 2,
                bestY - buttonHeight / 2,
                xCenter + buttonWidth / 2,
                bestY + buttonHeight / 2
            )
            return DetectionResult(
                found = true,
                targetType = TargetType.WATCH_ADS,
                centerX = xCenter,
                centerY = bestY,
                bounds = bounds,
                confidence = estimatedConfidence,
                detectionMethod = DetectionMethod.VISUAL,
                details = "Detected pill button structure visually at ($xCenter, $bestY)"
            )
        }

        return DetectionResult.notFound(TargetType.WATCH_ADS, "Visual pill button search below confidence threshold")
    }

    /**
     * Visual feature heuristic for circular 'X' Close button in top right corner.
     */
    private fun searchCloseButtonFeature(screenshot: Bitmap, threshold: Float): DetectionResult {
        val width = screenshot.width
        val height = screenshot.height

        // Top right quadrant search zone (e.g. 70%-98% X, 3%-18% Y)
        val xMin = (width * 0.72f).toInt()
        val xMax = (width * 0.96f).toInt()
        val yMin = (height * 0.03f).toInt()
        val yMax = (height * 0.18f).toInt()

        var maxCircleContrast = 0.0f
        var bestX = -1
        var bestY = -1
        val radius = max(20, (width * 0.06f).toInt())

        for (y in yMin + radius until yMax - radius step 8) {
            for (x in xMin + radius until xMax - radius step 8) {
                val centerPixel = screenshot.getPixel(x, y)
                val topPixel = screenshot.getPixel(x, y - radius)
                val botPixel = screenshot.getPixel(x, y + radius)
                val leftPixel = screenshot.getPixel(x - radius, y)
                val rightPixel = screenshot.getPixel(x + radius, y)

                val cLum = getLuminance(centerPixel)
                val ringLum = (getLuminance(topPixel) + getLuminance(botPixel) + getLuminance(leftPixel) + getLuminance(rightPixel)) / 4.0f
                val contrast = abs(ringLum - cLum)

                if (contrast > maxCircleContrast) {
                    maxCircleContrast = contrast
                    bestX = x
                    bestY = y
                }
            }
        }

        val estimatedConfidence = min(0.95f, (maxCircleContrast / 150.0f))
        if (bestX != -1 && estimatedConfidence >= threshold) {
            val bounds = Rect(bestX - radius, bestY - radius, bestX + radius, bestY + radius)
            return DetectionResult(
                found = true,
                targetType = TargetType.CLOSE_BUTTON,
                centerX = bestX,
                centerY = bestY,
                bounds = bounds,
                confidence = estimatedConfidence,
                detectionMethod = DetectionMethod.VISUAL,
                details = "Detected circular Close (X) button feature at ($bestX, $bestY)"
            )
        }

        return DetectionResult.notFound(TargetType.CLOSE_BUTTON, "Visual Close button search below confidence threshold")
    }

    private fun getLuminance(pixel: Int): Float {
        return (Color.red(pixel) * 0.299f + Color.green(pixel) * 0.587f + Color.blue(pixel) * 0.114f)
    }

    private data class MatchCandidate(val bounds: Rect, val confidence: Float)
}
