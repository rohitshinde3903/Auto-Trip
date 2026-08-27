package com.example.ui

import android.graphics.Rect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.automation.AutomationController
import com.example.detection.TargetType
import com.example.ui.theme.SkipperBorder
import com.example.ui.theme.SkipperPrimary
import com.example.ui.theme.SkipperSecondary
import com.example.ui.theme.SkipperSurface
import com.example.ui.theme.SkipperSurfaceVariant
import com.example.ui.theme.SkipperTextMuted
import com.example.ui.theme.SkipperTextPrimary
import com.example.ui.theme.SkipperTextSecondary

enum class SimScreen {
    SCREEN_1_WATCH_ADS,
    SCREEN_2_ADVERTISEMENT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulationScreen(
    onBack: () -> Unit
) {
    var currentSimScreen by remember { mutableStateOf(SimScreen.SCREEN_1_WATCH_ADS) }
    val status by AutomationController.status.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    "Target App Simulation Testbed",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = SkipperTextPrimary
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = SkipperTextPrimary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SkipperSurface)
        )

        // Banner
        Surface(
            color = SkipperSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = SkipperSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Active State: ${status.state.displayName} (${if (status.isRunning) "Running" else "Stopped"})",
                    fontSize = 12.sp,
                    color = SkipperTextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Live Simulated View Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(2.dp, SkipperBorder, RoundedCornerShape(20.dp))
        ) {
            AnimatedContent(
                targetState = currentSimScreen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "sim_transition"
            ) { targetScreen ->
                when (targetScreen) {
                    SimScreen.SCREEN_1_WATCH_ADS -> {
                        MockScreen1WatchAds(
                            onWatchAdsTapped = {
                                currentSimScreen = SimScreen.SCREEN_2_ADVERTISEMENT
                            }
                        )
                    }
                    SimScreen.SCREEN_2_ADVERTISEMENT -> {
                        MockScreen2Advertisement(
                            onCloseTapped = {
                                currentSimScreen = SimScreen.SCREEN_1_WATCH_ADS
                            }
                        )
                    }
                }
            }
        }

        // Manual Navigation Controls for the simulator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { currentSimScreen = SimScreen.SCREEN_1_WATCH_ADS },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (currentSimScreen == SimScreen.SCREEN_1_WATCH_ADS) SkipperPrimary else SkipperSurfaceVariant
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    "Show Screen 1 (Watch Ads)",
                    fontSize = 11.sp,
                    color = if (currentSimScreen == SimScreen.SCREEN_1_WATCH_ADS) Color.Black else SkipperTextPrimary
                )
            }

            Button(
                onClick = { currentSimScreen = SimScreen.SCREEN_2_ADVERTISEMENT },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (currentSimScreen == SimScreen.SCREEN_2_ADVERTISEMENT) SkipperPrimary else SkipperSurfaceVariant
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    "Show Screen 2 (Ad Close)",
                    fontSize = 11.sp,
                    color = if (currentSimScreen == SimScreen.SCREEN_2_ADVERTISEMENT) Color.Black else SkipperTextPrimary
                )
            }
        }
    }
}

/**
 * High-fidelity recreation of user's Screen 1 ("One Ai" with "Watch Ads →" button).
 */
@Composable
private fun MockScreen1WatchAds(
    onWatchAdsTapped: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF070B14),
                        Color(0xFF0F172A),
                        Color(0xFF030712)
                    )
                )
            )
    ) {
        // Decorative AI network lines in the background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerY = h * 0.38f

            val colors = listOf(
                Color(0xFF38BDF8),
                Color(0xFF60A5FA),
                Color(0xFFFBBF24),
                Color(0xFFF472B6)
            )

            colors.forEachIndexed { index, color ->
                val offset = (index - 1.5f) * 16f
                val path = Path().apply {
                    moveTo(0f, centerY + offset * 3)
                    cubicTo(
                        w * 0.25f, centerY + offset * 3,
                        w * 0.35f, centerY + offset,
                        w * 0.5f, centerY + offset
                    )
                    cubicTo(
                        w * 0.65f, centerY + offset,
                        w * 0.75f, centerY + offset * 3,
                        w, centerY + offset * 3
                    )
                }
                drawPath(path, color = color.copy(alpha = 0.7f), style = Stroke(width = 2.5f))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            // Title "One Ai"
            Row {
                Text(
                    text = "One ",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFCA5A5)
                )
                Text(
                    text = "Ai",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF38BDF8)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // The exact "Watch Ads →" Pill Button
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(58.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0x301E293B))
                    .border(
                        1.5.dp,
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFF472B6),
                                Color(0xFF60A5FA),
                                Color(0xFF38BDF8)
                            )
                        ),
                        RoundedCornerShape(30.dp)
                    )
                    .clickable { onWatchAdsTapped() }
                    .onGloballyPositioned { coordinates ->
                        val bounds = coordinates.boundsInRoot()
                        AutomationController.simulateTargetDetected(
                            TargetType.WATCH_ADS,
                            Rect(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt()),
                            confidence = 0.98f
                        )
                    }
                    .testTag("watch_ads_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Watch Ads  →",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // ID footer badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x401E293B))
                    .border(1.dp, Color(0x3064748B), RoundedCornerShape(20.dp))
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "ID · 800361465",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFCBD5E1),
                    letterSpacing = 2.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

/**
 * High-fidelity recreation of user's Screen 2 (Advertisement screen with circular 'X' Close button).
 */
@Composable
private fun MockScreen2Advertisement(
    onCloseTapped: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Top right circular close 'X' button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 24.dp, end = 20.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0x30FFFFFF))
                .border(2.dp, Color.White, CircleShape)
                .clickable { onCloseTapped() }
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInRoot()
                    AutomationController.simulateTargetDetected(
                        TargetType.CLOSE_BUTTON,
                        Rect(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt()),
                        confidence = 0.96f
                    )
                }
                .testTag("close_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close Ad",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        // Center ad placeholder
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Full Screen Advertisement",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF64748B)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap the 'X' button in top-right to close",
                fontSize = 13.sp,
                color = Color(0xFF475569)
            )
        }
    }
}
