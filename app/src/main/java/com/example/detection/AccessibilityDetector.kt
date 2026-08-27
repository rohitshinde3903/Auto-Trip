package com.example.detection

import android.graphics.Bitmap
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.example.config.SkipperConfig
import com.example.utils.SkipperLogger

class AccessibilityDetector : TargetDetector {

    override suspend fun detect(
        targetType: TargetType,
        rootNode: AccessibilityNodeInfo?,
        screenshot: Bitmap?,
        config: SkipperConfig
    ): DetectionResult {
        if (rootNode == null) {
            return DetectionResult.notFound(targetType, "No accessibility root node available")
        }

        val candidates = mutableListOf<NodeCandidate>()
        traverseNode(rootNode, candidates)

        if (candidates.isEmpty()) {
            return DetectionResult.notFound(targetType, "No interactive nodes in accessibility tree")
        }

        return when (targetType) {
            TargetType.WATCH_ADS -> evaluateWatchAdsCandidates(candidates, config)
            TargetType.CLOSE_BUTTON -> evaluateCloseButtonCandidates(candidates, config)
            TargetType.NONE -> DetectionResult.notFound(TargetType.NONE)
        }
    }

    private fun traverseNode(node: AccessibilityNodeInfo?, list: MutableList<NodeCandidate>) {
        if (node == null) return

        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        val viewId = node.viewIdResourceName.orEmpty()
        val className = node.className?.toString().orEmpty()
        val isClickable = node.isClickable
        val isVisible = node.isVisibleToUser

        val rect = Rect()
        node.getBoundsInScreen(rect)

        // Only consider non-empty bounds on visible screen
        if (rect.width() > 0 && rect.height() > 0) {
            list.add(
                NodeCandidate(
                    node = node,
                    text = text,
                    contentDescription = desc,
                    viewId = viewId,
                    className = className,
                    isClickable = isClickable,
                    isVisible = isVisible,
                    bounds = rect
                )
            )
        }

        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i)
            if (child != null) {
                traverseNode(child, list)
            }
        }
    }

    private fun evaluateWatchAdsCandidates(
        candidates: List<NodeCandidate>,
        config: SkipperConfig
    ): DetectionResult {
        var bestCandidate: NodeCandidate? = null
        var maxConfidence = 0.0f
        var matchDetail = ""

        for (candidate in candidates) {
            val combinedText = "${candidate.text} ${candidate.contentDescription}".lowercase()
            var confidence = 0.0f
            var reason = ""

            when {
                // Exact / High confidence matches for Watch Ads
                combinedText.contains("watch ads") || combinedText.contains("watch ad") -> {
                    confidence = 0.98f
                    reason = "Direct match: 'Watch Ads' found in accessibility text"
                }
                combinedText.matches(Regex(".*watch\\s*ads?\\s*→?.*")) -> {
                    confidence = 0.96f
                    reason = "Regex match: 'Watch Ads →' pattern found"
                }
                combinedText.contains("watch video") || combinedText.contains("watch & earn") -> {
                    confidence = 0.90f
                    reason = "Contextual match: '${candidate.text}'"
                }
                candidate.viewId.lowercase().contains("watch_ad") || candidate.viewId.lowercase().contains("btn_watch") -> {
                    confidence = 0.92f
                    reason = "Resource ID match: '${candidate.viewId}'"
                }
                combinedText == "watch" && (candidate.isClickable || candidate.className.contains("Button")) -> {
                    confidence = 0.85f
                    reason = "Button text 'watch'"
                }
            }

            if (confidence > maxConfidence) {
                maxConfidence = confidence
                bestCandidate = candidate
                matchDetail = reason
            }
        }

        if (bestCandidate != null && maxConfidence >= config.watchAdsThreshold) {
            val bounds = bestCandidate.bounds
            return DetectionResult(
                found = true,
                targetType = TargetType.WATCH_ADS,
                centerX = bounds.centerX(),
                centerY = bounds.centerY(),
                bounds = bounds,
                confidence = maxConfidence,
                detectionMethod = DetectionMethod.ACCESSIBILITY,
                nodeInfo = bestCandidate.node,
                details = matchDetail
            )
        }

        return DetectionResult.notFound(
            TargetType.WATCH_ADS,
            "No Watch Ads element matched threshold (max confidence: ${(maxConfidence * 100).toInt()}%)"
        )
    }

    private fun evaluateCloseButtonCandidates(
        candidates: List<NodeCandidate>,
        config: SkipperConfig
    ): DetectionResult {
        var bestCandidate: NodeCandidate? = null
        var maxConfidence = 0.0f
        var matchDetail = ""

        for (candidate in candidates) {
            val text = candidate.text.trim().lowercase()
            val desc = candidate.contentDescription.trim().lowercase()
            val viewId = candidate.viewId.lowercase()
            val bounds = candidate.bounds

            var confidence = 0.0f
            var reason = ""

            // Close button symbols or texts
            val isExplicitClose = text in listOf("x", "×", "✕", "✖", "close", "dismiss", "skip", "skip ad") ||
                    desc in listOf("close", "close ad", "close button", "dismiss", "skip", "skip ad", "x", "×")

            val isCloseId = viewId.contains("close") || viewId.contains("dismiss") || viewId.contains("skip") || viewId.contains("btn_x")

            // Top-bar ad close button location heuristics (upper 25% of screen, usually top-right or top-left)
            val isTopZone = bounds.top < 500 && (bounds.left > 700 || bounds.right < 400)
            val isSmallIconSize = bounds.width() in 30..300 && bounds.height() in 30..300

            when {
                isExplicitClose -> {
                    confidence = 0.98f
                    reason = "Explicit close text/description: '${if (text.isNotEmpty()) text else desc}'"
                }
                isCloseId -> {
                    confidence = 0.95f
                    reason = "Resource ID match: '$viewId'"
                }
                (text == "x" || text == "×" || text == "✕") && isTopZone -> {
                    confidence = 0.99f
                    reason = "Top-corner 'X' close symbol"
                }
                candidate.isClickable && isTopZone && isSmallIconSize && desc.isEmpty() && text.isEmpty() -> {
                    // Possible unlabeled X button in top right corner of full screen ad
                    confidence = 0.82f
                    reason = "Top-corner interactive icon button (unlabeled)"
                }
            }

            if (confidence > maxConfidence) {
                maxConfidence = confidence
                bestCandidate = candidate
                matchDetail = reason
            }
        }

        if (bestCandidate != null && maxConfidence >= config.closeButtonThreshold) {
            val bounds = bestCandidate.bounds
            return DetectionResult(
                found = true,
                targetType = TargetType.CLOSE_BUTTON,
                centerX = bounds.centerX(),
                centerY = bounds.centerY(),
                bounds = bounds,
                confidence = maxConfidence,
                detectionMethod = DetectionMethod.ACCESSIBILITY,
                nodeInfo = bestCandidate.node,
                details = matchDetail
            )
        }

        return DetectionResult.notFound(
            TargetType.CLOSE_BUTTON,
            "No Close element matched threshold (max confidence: ${(maxConfidence * 100).toInt()}%)"
        )
    }

    private data class NodeCandidate(
        val node: AccessibilityNodeInfo,
        val text: String,
        val contentDescription: String,
        val viewId: String,
        val className: String,
        val isClickable: Boolean,
        val isVisible: Boolean,
        val bounds: Rect
    )
}
