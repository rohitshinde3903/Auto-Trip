package com.example.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.automation.AutomationController
import com.example.utils.SkipperLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

class SkipperAccessibilityService : AccessibilityService() {

    companion object {
        var instance: SkipperAccessibilityService? = null
            private set

        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        fun isAccessibilityEnabled(context: Context): Boolean {
            val expectedServiceName = "${context.packageName}/${SkipperAccessibilityService::class.java.canonicalName}"
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val colonSplitter = TextUtils.SimpleStringSplitter(':')
            colonSplitter.setString(enabledServices)
            while (colonSplitter.hasNext()) {
                val componentName = colonSplitter.next()
                if (componentName.equals(expectedServiceName, ignoreCase = true)) {
                    return true
                }
            }
            return false
        }
    }

    private val screenshotExecutor = Executors.newSingleThreadExecutor()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isServiceConnected.value = true
        SkipperLogger.i("AccessibilityService", "Skipper Accessibility Service connected and active")
        AutomationController.notifyAccessibilityConnected(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val eventType = event.eventType
        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            val pkg = event.packageName?.toString().orEmpty()
            val cls = event.className?.toString().orEmpty()
            AutomationController.onWindowOrContentChanged(pkg, cls)
        }
    }

    override fun onInterrupt() {
        SkipperLogger.w("AccessibilityService", "Skipper Accessibility Service interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }
        _isServiceConnected.value = false
        SkipperLogger.i("AccessibilityService", "Skipper Accessibility Service destroyed")
    }

    fun getActiveRootNode(): AccessibilityNodeInfo? {
        return try {
            rootInActiveWindow
        } catch (e: Exception) {
            SkipperLogger.w("AccessibilityService", "Failed to retrieve rootInActiveWindow: ${e.message}")
            null
        }
    }

    fun performClickAt(x: Int, y: Int, onComplete: ((Boolean) -> Unit)? = null) {
        if (x <= 0 || y <= 0) {
            SkipperLogger.w("AccessibilityService", "Invalid coordinates for tap: ($x, $y)")
            onComplete?.invoke(false)
            return
        }

        try {
            val path = Path().apply {
                moveTo(x.toFloat(), y.toFloat())
            }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()

            val dispatched = dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        SkipperLogger.d("AccessibilityService", "Gesture tap completed at ($x, $y)")
                        onComplete?.invoke(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        SkipperLogger.w("AccessibilityService", "Gesture tap cancelled at ($x, $y)")
                        onComplete?.invoke(false)
                    }
                },
                null
            )

            if (!dispatched) {
                SkipperLogger.w("AccessibilityService", "Gesture could not be dispatched")
                onComplete?.invoke(false)
            }
        } catch (e: Exception) {
            SkipperLogger.e("AccessibilityService", "Error dispatching gesture click: ${e.message}", e)
            onComplete?.invoke(false)
        }
    }

    fun performNodeClick(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false

        var target: AccessibilityNodeInfo? = node
        while (target != null) {
            if (target.isClickable) {
                val success = target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                if (success) {
                    SkipperLogger.d("AccessibilityService", "Node ACTION_CLICK succeeded on ${target.className}")
                    return true
                }
            }
            target = target.parent
        }

        // If direct node click is not supported or failed, fall back to coordinate tap using bounds
        val bounds = android.graphics.Rect()
        node.getBoundsInScreen(bounds)
        if (bounds.width() > 0 && bounds.height() > 0) {
            performClickAt(bounds.centerX(), bounds.centerY())
            return true
        }

        return false
    }

    fun captureScreenshot(callback: (Bitmap?) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                takeScreenshot(
                    Display.DEFAULT_DISPLAY,
                    screenshotExecutor,
                    object : TakeScreenshotCallback {
                        override fun onSuccess(screenshot: ScreenshotResult) {
                            val hardwareBuffer = screenshot.hardwareBuffer
                            val colorSpace = screenshot.colorSpace
                            val bitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, colorSpace)
                            val softwareBitmap = bitmap?.copy(Bitmap.Config.ARGB_8888, false)
                            hardwareBuffer.close()
                            callback(softwareBitmap)
                        }

                        override fun onFailure(errorCode: Int) {
                            SkipperLogger.w("AccessibilityService", "takeScreenshot failed with error code $errorCode")
                            callback(null)
                        }
                    }
                )
            } catch (e: Exception) {
                SkipperLogger.w("AccessibilityService", "Screenshot capture failed: ${e.message}")
                callback(null)
            }
        } else {
            callback(null)
        }
    }
}
