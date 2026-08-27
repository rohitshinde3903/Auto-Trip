package com.example.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.accessibility.SkipperAccessibilityService
import com.example.automation.AutomationController
import com.example.automation.AutomationState
import com.example.config.ConfigManager
import com.example.overlay.SkipperOverlayService
import com.example.screen.ScreenCaptureManager
import com.example.ui.theme.SkipperBorder
import com.example.ui.theme.SkipperBorderGlow
import com.example.ui.theme.SkipperDanger
import com.example.ui.theme.SkipperPrimary
import com.example.ui.theme.SkipperPrimaryDark
import com.example.ui.theme.SkipperSecondary
import com.example.ui.theme.SkipperSuccess
import com.example.ui.theme.SkipperSurface
import com.example.ui.theme.SkipperSurfaceElevated
import com.example.ui.theme.SkipperSurfaceVariant
import com.example.ui.theme.SkipperTextMuted
import com.example.ui.theme.SkipperTextPrimary
import com.example.ui.theme.SkipperTextSecondary
import com.example.ui.theme.SkipperWarning

@Composable
fun HomeScreen(
    onOpenSetup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDebug: () -> Unit,
    onOpenSimulation: () -> Unit
) {
    val context = LocalContext.current
    val status by AutomationController.status.collectAsState()
    val config by ConfigManager.config.collectAsState()
    val isOverlayServiceRunning by SkipperOverlayService.isOverlayActive.collectAsState()

    val isOverlayGranted = Settings.canDrawOverlays(context)
    val isAccessibilityGranted = SkipperAccessibilityService.isAccessibilityEnabled(context)
    val isScreenCaptureGranted = ScreenCaptureManager.isScreenCaptureReady.collectAsState().value

    val isRunning = status.isRunning && !status.isPaused
    val isPaused = status.isPaused

    val statusColor by animateColorAsState(
        when {
            isRunning -> SkipperSuccess
            isPaused -> SkipperWarning
            else -> SkipperDanger
        },
        label = "status_color"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        // App Bar / Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(SkipperPrimary, SkipperPrimaryDark))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "SKIPPER",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = SkipperTextPrimary,
                        letterSpacing = 1.5.sp
                    )
                }
                Text(
                    text = "Automation Assistant",
                    fontSize = 13.sp,
                    color = SkipperTextSecondary,
                    modifier = Modifier.padding(start = 42.dp)
                )
            }

            Row {
                IconButton(
                    onClick = onOpenSimulation,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SkipperSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "Simulation Testbed",
                        tint = SkipperSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SkipperSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Settings",
                        tint = SkipperPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Status Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SkipperBorderGlow, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SkipperSurface)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STATUS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkipperTextSecondary,
                        letterSpacing = 1.sp
                    )

                    Surface(
                        color = statusColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRunning) "RUNNING" else if (isPaused) "PAUSED" else "OFF",
                                color = statusColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = status.state.displayName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkipperTextPrimary
                )

                Text(
                    text = status.statusSummary,
                    fontSize = 13.sp,
                    color = SkipperTextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Stats row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SkipperSurfaceVariant)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatBadge("Watch Ads", "${status.watchAdsClickedCount} taps (1x)")
                    StatBadge("Close (X)", "${status.closeClickedCount} taps (1x)")
                    StatBadge("Rotations", "${status.completedRotations} (${status.rotationsInCurrentBatch}/10)")
                }

                if (status.restTimeRemainingSeconds > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = SkipperWarning.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SkipperWarning.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⏳ 1-Minute Batch Pause Active: ${status.restTimeRemainingSeconds}s remaining",
                                color = SkipperWarning,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Automation Controls
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SkipperBorder, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SkipperSurface)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "AUTOMATION CONTROLS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkipperTextSecondary,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (!isRunning && !isPaused) {
                    Button(
                        onClick = {
                            if (!isOverlayGranted || !isAccessibilityGranted) {
                                onOpenSetup()
                            } else {
                                if (!isOverlayServiceRunning) {
                                    SkipperOverlayService.start(context)
                                }
                                AutomationController.start()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SkipperPrimary)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Skipper", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isRunning) {
                            Button(
                                onClick = { AutomationController.pause() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SkipperWarning)
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = null, tint = Color.Black)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pause", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { AutomationController.resume() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SkipperPrimary)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Resume", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = { AutomationController.stop() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SkipperDanger)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Stop", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Floating Button Overlay Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Layers,
                            contentDescription = null,
                            tint = SkipperPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Floating Skipper Icon",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = SkipperTextPrimary
                            )
                            Text(
                                text = "Keep floating control over other apps",
                                fontSize = 11.sp,
                                color = SkipperTextSecondary
                            )
                        }
                    }

                    Switch(
                        checked = isOverlayServiceRunning,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (isOverlayGranted) {
                                    SkipperOverlayService.start(context)
                                } else {
                                    onOpenSetup()
                                }
                            } else {
                                SkipperOverlayService.stop(context)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SkipperPrimary
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Required Permissions Status summary
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SkipperBorder, RoundedCornerShape(16.dp))
                .clickable { onOpenSetup() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SkipperSurface)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "REQUIRED PERMISSIONS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkipperTextSecondary,
                        letterSpacing = 1.sp
                    )

                    Text(
                        text = "Configure →",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkipperPrimary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                PermissionRow("Overlay Permission", isOverlayGranted)
                PermissionRow("Accessibility Service", isAccessibilityGranted)
                PermissionRow("Screen Capture (Visual)", isScreenCaptureGranted)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Detection Settings Overview
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SkipperBorder, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SkipperSurface)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DETECTION TARGETS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkipperTextSecondary,
                        letterSpacing = 1.sp
                    )

                    Text(
                        text = "Thresholds →",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkipperPrimary,
                        modifier = Modifier.clickable { onOpenSettings() }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                TargetToggleRow(
                    title = "Screen 1: Watch Ads Button",
                    subtitle = "Detects 'Watch Ads →' button and triggers tap",
                    enabled = config.watchAdsEnabled,
                    onToggle = { checked ->
                        ConfigManager.updateConfig { it.copy(watchAdsEnabled = checked) }
                    }
                )

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 10.dp))

                TargetToggleRow(
                    title = "Screen 2: Close (X) Button",
                    subtitle = "Detects X/Close button on ad screens and closes",
                    enabled = config.closeButtonEnabled,
                    onToggle = { checked ->
                        ConfigManager.updateConfig { it.copy(closeButtonEnabled = checked) }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Bottom Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenDebug,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Debug & Logs", fontSize = 13.sp, color = SkipperPrimary)
            }

            OutlinedButton(
                onClick = onOpenSimulation,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Test Simulation", fontSize = 13.sp, color = SkipperSecondary)
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SkipperTextPrimary)
        Text(text = label, fontSize = 11.sp, color = SkipperTextMuted)
    }
}

@Composable
private fun PermissionRow(name: String, granted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = name, fontSize = 13.sp, color = SkipperTextPrimary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (granted) SkipperSuccess else SkipperWarning,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (granted) "✓ Enabled" else "Not Enabled",
                fontSize = 12.sp,
                color = if (granted) SkipperSuccess else SkipperWarning,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TargetToggleRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = SkipperTextPrimary)
            Text(text = subtitle, fontSize = 11.sp, color = SkipperTextSecondary)
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SkipperPrimary
            )
        )
    }
}
