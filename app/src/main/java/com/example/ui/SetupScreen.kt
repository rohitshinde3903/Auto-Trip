package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.accessibility.SkipperAccessibilityService
import com.example.automation.AutomationController
import com.example.overlay.SkipperOverlayService
import com.example.screen.ScreenCaptureManager
import com.example.ui.theme.SkipperBorder
import com.example.ui.theme.SkipperBorderGlow
import com.example.ui.theme.SkipperDanger
import com.example.ui.theme.SkipperPrimary
import com.example.ui.theme.SkipperPrimaryDark
import com.example.ui.theme.SkipperSuccess
import com.example.ui.theme.SkipperSurface
import com.example.ui.theme.SkipperSurfaceVariant
import com.example.ui.theme.SkipperTextMuted
import com.example.ui.theme.SkipperTextPrimary
import com.example.ui.theme.SkipperTextSecondary
import com.example.ui.theme.SkipperWarning

@Composable
fun SetupScreen(
    onRequestScreenCapture: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val context = LocalContext.current
    val isOverlayGranted = Settings.canDrawOverlays(context)
    val isAccessibilityGranted = SkipperAccessibilityService.isAccessibilityEnabled(context)
    val isScreenCaptureReady = ScreenCaptureManager.isScreenCaptureReady.value

    val allEssentialGranted = isOverlayGranted && isAccessibilityGranted

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Header
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(SkipperPrimary, SkipperPrimaryDark)
                    )
                )
                .border(2.dp, SkipperBorderGlow, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FastForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "SKIPPER SETUP",
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            color = SkipperTextPrimary,
            letterSpacing = 2.sp
        )

        Text(
            text = "Grant permissions below so Skipper can detect targets and assist you seamlessly over other apps.",
            fontSize = 14.sp,
            color = SkipperTextSecondary,
            modifier = Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp),
            lineHeight = 20.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Permission Card 1: Overlay
        PermissionCard(
            title = "Display Over Other Apps",
            subtitle = "Enables the floating Skipper control button on top of target applications.",
            icon = Icons.Default.Layers,
            isGranted = isOverlayGranted,
            onAction = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(intent)
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Permission Card 2: Accessibility
        PermissionCard(
            title = "Accessibility Service",
            subtitle = "Required to detect 'Watch Ads' & 'Close' buttons in the active UI hierarchy and perform taps.",
            icon = Icons.Default.AccessibilityNew,
            isGranted = isAccessibilityGranted,
            onAction = {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                context.startActivity(intent)
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Permission Card 3: Screen Capture (Visual detection)
        PermissionCard(
            title = "Screen Capture (Visual Matching)",
            subtitle = "Allows visual template matching for custom ad close buttons not exposed in accessibility trees.",
            icon = Icons.Default.Screenshot,
            isGranted = isScreenCaptureReady,
            optional = true,
            onAction = {
                onRequestScreenCapture()
            }
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Start / Launch Action
        Button(
            onClick = {
                if (allEssentialGranted) {
                    SkipperOverlayService.start(context)
                    AutomationController.start()
                    onNavigateToHome()
                }
            },
            enabled = allEssentialGranted,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SkipperPrimary,
                disabledContainerColor = SkipperSurfaceVariant
            )
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = if (allEssentialGranted) Color.Black else SkipperTextMuted)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (allEssentialGranted) "START SKIPPER & OVERLAY" else "ENABLE REQUIRED PERMISSIONS",
                color = if (allEssentialGranted) Color.Black else SkipperTextMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        if (!allEssentialGranted) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Please enable Overlay and Accessibility service above to activate automation.",
                color = SkipperWarning,
                fontSize = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun PermissionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isGranted: Boolean,
    optional: Boolean = false,
    onAction: () -> Unit
) {
    val borderColor by animateColorAsState(
        if (isGranted) SkipperSuccess.copy(alpha = 0.5f) else SkipperBorder,
        label = "border"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SkipperSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isGranted) SkipperSuccess.copy(alpha = 0.15f) else SkipperSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isGranted) SkipperSuccess else SkipperPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkipperTextPrimary
                    )
                    if (optional) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "OPTIONAL",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkipperTextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = SkipperTextSecondary,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isGranted) SkipperSuccess else SkipperWarning,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isGranted) "Enabled" else "Not Enabled",
                            color = if (isGranted) SkipperSuccess else SkipperWarning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (!isGranted) {
                        Button(
                            onClick = onAction,
                            colors = ButtonDefaults.buttonColors(containerColor = SkipperPrimaryDark),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Enable", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}
