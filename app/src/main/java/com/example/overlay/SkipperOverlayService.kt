package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.automation.AutomationController
import com.example.automation.AutomationState
import com.example.config.ConfigManager
import com.example.detection.TargetType
import com.example.utils.SkipperLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

class SkipperOverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    companion object {
        const val ACTION_START_OVERLAY = "com.example.skipper.ACTION_START_OVERLAY"
        const val ACTION_STOP_OVERLAY = "com.example.skipper.ACTION_STOP_OVERLAY"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "skipper_overlay_channel"

        private val _isOverlayActive = MutableStateFlow(false)
        val isOverlayActive = _isOverlayActive.asStateFlow()

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, SkipperOverlayService::class.java).apply {
                action = ACTION_START_OVERLAY
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SkipperOverlayService::class.java).apply {
                action = ACTION_STOP_OVERLAY
            }
            context.stopService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private var windowManager: WindowManager? = null
    private var floatingRootView: FrameLayout? = null
    private var debugOverlayView: DebugCanvasView? = null
    private var floatingParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("Skipper Overlay Ready"))

        _isOverlayActive.value = true
        SkipperLogger.i("OverlayService", "Skipper Overlay Service created")

        setupFloatingView()
        setupDebugOverlayView()
        observeAutomationForDebug()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_OVERLAY) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Skipper Overlay Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Foreground notification for Skipper floating overlay"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Skipper Active")
            .setContentText(statusText)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupFloatingView() {
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        floatingParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 30
            y = 350
        }

        val frame = FrameLayout(this)
        frame.setViewTreeLifecycleOwner(this)
        frame.setViewTreeSavedStateRegistryOwner(this)

        val composeView = ComposeView(this).apply {
            setContent {
                FloatingSkipperContent(
                    onCloseService = { stopSelf() }
                )
            }
        }

        frame.addView(composeView)
        floatingRootView = frame

        // Dragging & gesture handler
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isMoving = false

        frame.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = floatingParams?.x ?: 0
                    initialY = floatingParams?.y ?: 0
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isMoving = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaX = (event.rawX - initialTouchX).toInt()
                    val deltaY = (event.rawY - initialTouchY).toInt()
                    if (abs(deltaX) > 10 || abs(deltaY) > 10 || isMoving) {
                        isMoving = true
                        floatingParams?.x = initialX + deltaX
                        floatingParams?.y = initialY + deltaY
                        windowManager?.updateViewLayout(floatingRootView, floatingParams)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isMoving) {
                        // Click event handled by Compose internal state
                        frame.performClick()
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager?.addView(floatingRootView, floatingParams)
        } catch (e: Exception) {
            SkipperLogger.e("OverlayService", "Failed to add floating view: ${e.message}", e)
        }
    }

    private fun setupDebugOverlayView() {
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val debugParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        debugOverlayView = DebugCanvasView(this)
        try {
            windowManager?.addView(debugOverlayView, debugParams)
        } catch (e: Exception) {
            SkipperLogger.w("OverlayService", "Could not add debug overlay view: ${e.message}")
        }
    }

    private fun observeAutomationForDebug() {
        serviceScope.launch {
            AutomationController.status.collect { status ->
                val config = ConfigManager.current()
                if (config.debugMode && config.showDebugOverlay && status.lastDetectedTarget != TargetType.NONE) {
                    debugOverlayView?.updateTarget(
                        targetType = status.lastDetectedTarget,
                        bounds = status.targetBounds,
                        confidence = status.lastConfidence
                    )
                } else {
                    debugOverlayView?.clear()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        serviceScope.cancel()

        floatingRootView?.let { windowManager?.removeView(it) }
        debugOverlayView?.let { windowManager?.removeView(it) }
        floatingRootView = null
        debugOverlayView = null

        _isOverlayActive.value = false
        SkipperLogger.i("OverlayService", "Skipper Overlay Service destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Transparent canvas overlay to draw bounding rectangles and confidence info on detected targets.
     */
    private class DebugCanvasView(context: Context) : View(context) {
        private val rectPaint = Paint().apply {
            color = Color.parseColor("#38BDF8")
            style = Paint.Style.STROKE
            strokeWidth = 6f
            isAntiAlias = true
        }

        private val fillPaint = Paint().apply {
            color = Color.parseColor("#3038BDF8")
            style = Paint.Style.FILL
        }

        private val textPaint = Paint().apply {
            color = Color.WHITE
            textSize = 36f
            isAntiAlias = true
            setShadowLayer(4f, 0f, 0f, Color.BLACK)
        }

        private var targetType: TargetType = TargetType.NONE
        private var bounds: Rect = Rect()
        private var confidence: Float = 0.0f
        private var hasTarget = false

        fun updateTarget(targetType: TargetType, bounds: Rect, confidence: Float) {
            this.targetType = targetType
            this.bounds = bounds
            this.confidence = confidence
            this.hasTarget = bounds.width() > 0 && bounds.height() > 0
            postInvalidate()
        }

        fun clear() {
            hasTarget = false
            postInvalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (!hasTarget) return

            canvas.drawRect(bounds, fillPaint)
            canvas.drawRect(bounds, rectPaint)

            val text = "${targetType.displayName} (${(confidence * 100).toInt()}%)"
            val textY = if (bounds.top > 50) (bounds.top - 12).toFloat() else (bounds.bottom + 40).toFloat()
            canvas.drawText(text, bounds.left.toFloat(), textY, textPaint)
        }
    }
}

@Composable
private fun FloatingSkipperContent(
    onCloseService: () -> Unit
) {
    val status by AutomationController.status.collectAsState()
    var isExpanded by remember { mutableStateOf(false) }

    val isRunning = status.isRunning && !status.isPaused
    val isPaused = status.isPaused

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating Bubble
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(12.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = if (isRunning) {
                            listOf(androidx.compose.ui.graphics.Color(0xFF4F378B), androidx.compose.ui.graphics.Color(0xFF1A1C1E))
                        } else if (isPaused) {
                            listOf(androidx.compose.ui.graphics.Color(0xFF8C6B00), androidx.compose.ui.graphics.Color(0xFF1A1C1E))
                        } else {
                            listOf(androidx.compose.ui.graphics.Color(0xFF383A3E), androidx.compose.ui.graphics.Color(0xFF1A1C1E))
                        }
                    )
                )
                .border(
                    width = 2.dp,
                    color = if (isRunning) androidx.compose.ui.graphics.Color(0xFFD0BCFF) else androidx.compose.ui.graphics.Color(0xFF44474A),
                    shape = CircleShape
                )
                .clickable { isExpanded = !isExpanded },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FastForward,
                contentDescription = "Skipper Floating Icon",
                tint = androidx.compose.ui.graphics.Color(0xFFE2E2E6),
                modifier = Modifier.size(28.dp)
            )
        }

        // Expanded Control Panel
        AnimatedVisibility(visible = isExpanded) {
            Card(
                modifier = Modifier
                    .width(260.dp)
                    .padding(top = 8.dp)
                    .shadow(16.dp, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = androidx.compose.ui.graphics.Color(0xFF222427).copy(alpha = 0.96f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    androidx.compose.ui.graphics.Color(0xFFD0BCFF).copy(alpha = 0.35f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isRunning) androidx.compose.ui.graphics.Color(0xFFA6D39F)
                                        else if (isPaused) androidx.compose.ui.graphics.Color(0xFFFFD56B)
                                        else androidx.compose.ui.graphics.Color(0xFFF2B8B5)
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Skipper",
                                color = androidx.compose.ui.graphics.Color(0xFFE2E2E6),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }

                        IconButton(
                            onClick = { isExpanded = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Menu",
                                tint = androidx.compose.ui.graphics.Color(0xFFC4C6D0),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Status Pill
                    Surface(
                        color = androidx.compose.ui.graphics.Color(0xFF2F3033),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "STATUS: ${if (isRunning) "RUNNING" else if (isPaused) "PAUSED" else "OFF"}",
                                color = if (isRunning) androidx.compose.ui.graphics.Color(0xFFD0BCFF)
                                else if (isPaused) androidx.compose.ui.graphics.Color(0xFFFFD56B)
                                else androidx.compose.ui.graphics.Color(0xFF8E9099),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = status.state.displayName,
                                color = androidx.compose.ui.graphics.Color(0xFFE2E2E6),
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isRunning && !isPaused) {
                            Button(
                                onClick = { AutomationController.start() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = androidx.compose.ui.graphics.Color(0xFFD0BCFF),
                                    contentColor = androidx.compose.ui.graphics.Color(0xFF381E72)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("START", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            if (isRunning) {
                                Button(
                                    onClick = { AutomationController.pause() },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = androidx.compose.ui.graphics.Color(0xFF4A4458),
                                        contentColor = androidx.compose.ui.graphics.Color(0xFFFFD56B)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("PAUSE", fontSize = 11.sp)
                                }
                            } else {
                                Button(
                                    onClick = { AutomationController.resume() },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = androidx.compose.ui.graphics.Color(0xFFD0BCFF),
                                        contentColor = androidx.compose.ui.graphics.Color(0xFF381E72)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("RESUME", fontSize = 11.sp)
                                }
                            }

                            Button(
                                onClick = { AutomationController.stop() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = androidx.compose.ui.graphics.Color(0xFF8C1D18),
                                    contentColor = androidx.compose.ui.graphics.Color(0xFFF9DEDC)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("STOP", fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Secondary dismiss overlay
                    OutlinedButton(
                        onClick = onCloseService,
                        modifier = Modifier.fillMaxWidth().height(32.dp),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Hide Floating Icon", color = androidx.compose.ui.graphics.Color(0xFF8E9099), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
