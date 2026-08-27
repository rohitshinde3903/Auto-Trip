package com.example.screen

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import com.example.accessibility.SkipperAccessibilityService
import com.example.utils.SkipperLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

object ScreenCaptureManager {

    private var mediaProjection: MediaProjection? = null
    private var imageReader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null

    private val _isScreenCaptureReady = MutableStateFlow(false)
    val isScreenCaptureReady: StateFlow<Boolean> = _isScreenCaptureReady.asStateFlow()

    private var screenWidth = 1080
    private var screenHeight = 2400
    private var screenDensity = 420

    fun initDisplayMetrics(context: Context) {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        screenDensity = metrics.densityDpi
    }

    fun onMediaProjectionResult(context: Context, resultCode: Int, data: Intent) {
        if (resultCode != Activity.RESULT_OK) {
            SkipperLogger.w("ScreenCapture", "Media projection permission was denied")
            return
        }

        try {
            val mpManager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = mpManager.getMediaProjection(resultCode, data)

            initDisplayMetrics(context)
            setupImageReader()
            _isScreenCaptureReady.value = true
            SkipperLogger.i("ScreenCapture", "Screen Capture engine initialized ($screenWidth x $screenHeight)")
        } catch (e: Exception) {
            SkipperLogger.e("ScreenCapture", "Failed to start MediaProjection: ${e.message}", e)
        }
    }

    private fun setupImageReader() {
        imageReader?.close()
        virtualDisplay?.release()

        // Downscale capture resolution for fast template matching performance
        val captureWidth = screenWidth / 2
        val captureHeight = screenHeight / 2

        imageReader = ImageReader.newInstance(captureWidth, captureHeight, PixelFormat.RGBA_8888, 2)
        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "SkipperCapture",
            captureWidth,
            captureHeight,
            screenDensity,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            Handler(Looper.getMainLooper())
        )
    }

    suspend fun captureScreen(): Bitmap? = withContext(Dispatchers.Default) {
        // Priority 1: MediaProjection ImageReader
        val reader = imageReader
        if (reader != null) {
            val image = reader.acquireLatestImage()
            if (image != null) {
                try {
                    val planes = image.planes
                    val buffer = planes[0].buffer
                    val pixelStride = planes[0].pixelStride
                    val rowStride = planes[0].rowStride
                    val rowPadding = rowStride - pixelStride * image.width

                    val bitmap = Bitmap.createBitmap(
                        image.width + rowPadding / pixelStride,
                        image.height,
                        Bitmap.Config.ARGB_8888
                    )
                    bitmap.copyPixelsFromBuffer(buffer)
                    return@withContext Bitmap.createBitmap(bitmap, 0, 0, image.width, image.height)
                } catch (e: Exception) {
                    SkipperLogger.w("ScreenCapture", "ImageReader parsing error: ${e.message}")
                } finally {
                    image.close()
                }
            }
        }

        // Priority 2: AccessibilityService takeScreenshot (Android 11+)
        val service = SkipperAccessibilityService.instance
        if (service != null) {
            val bmp = suspendCancellableCoroutine<Bitmap?> { cont ->
                service.captureScreenshot { bitmap ->
                    if (cont.isActive) cont.resume(bitmap)
                }
            }
            if (bmp != null) return@withContext bmp
        }

        return@withContext null
    }

    fun release() {
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        mediaProjection?.stop()
        mediaProjection = null
        _isScreenCaptureReady.value = false
    }
}
