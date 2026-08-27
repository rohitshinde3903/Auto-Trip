package com.example.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.automation.AutomationController
import com.example.automation.AutomationState
import com.example.detection.TargetType
import com.example.ui.theme.SkipperBorder
import com.example.ui.theme.SkipperBorderGlow
import com.example.ui.theme.SkipperDanger
import com.example.ui.theme.SkipperPrimary
import com.example.ui.theme.SkipperSecondary
import com.example.ui.theme.SkipperSuccess
import com.example.ui.theme.SkipperSurface
import com.example.ui.theme.SkipperSurfaceVariant
import com.example.ui.theme.SkipperTextMuted
import com.example.ui.theme.SkipperTextPrimary
import com.example.ui.theme.SkipperTextSecondary
import com.example.ui.theme.SkipperWarning
import com.example.utils.LogLevel
import com.example.utils.LogEvent
import com.example.utils.SkipperLogger

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugScreen(
    onBack: () -> Unit
) {
    val status by AutomationController.status.collectAsState()
    val logs by SkipperLogger.logs.collectAsState()
    val listState = rememberLazyListState()

    // Auto-scroll to bottom of logs on new event
    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.size - 1)
        }
    }

    val isRunning = status.isRunning && !status.isPaused

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    "Skipper Debug & Telemetry",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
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
            actions = {
                IconButton(onClick = { SkipperLogger.clear() }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Clear Logs",
                        tint = SkipperTextSecondary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SkipperSurface)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Live Inspector Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SkipperBorderGlow, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SkipperSurface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE ENGINE TELEMETRY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkipperTextSecondary,
                            letterSpacing = 1.sp
                        )

                        Surface(
                            color = if (isRunning) SkipperSuccess.copy(alpha = 0.2f) else SkipperDanger.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isRunning) "RUNNING" else if (status.isPaused) "PAUSED" else "OFF",
                                color = if (isRunning) SkipperSuccess else if (status.isPaused) SkipperWarning else SkipperDanger,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TelemetryGrid(status)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Live Event Logs Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REAL-TIME LOGS (${logs.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkipperTextSecondary,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "Auto-scrolling",
                    fontSize = 11.sp,
                    color = SkipperSecondary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Logs Console Window
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(1.dp, SkipperBorder, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF070B12)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    items(logs, key = { it.id }) { log ->
                        LogLineItem(log)
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryGrid(status: com.example.automation.AutomationStatusInfo) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TelemetryRow("Current State", status.state.name, highlight = true)
        TelemetryRow(
            "Last Detection",
            if (status.lastDetectedTarget != TargetType.NONE) status.lastDetectedTarget.displayName else "None"
        )
        TelemetryRow(
            "Confidence",
            if (status.lastConfidence > 0) "${(status.lastConfidence * 100).toInt()}%" else "--"
        )
        TelemetryRow("Last Action", status.lastAction)
        TelemetryRow("Last Action Time", status.lastActionTimestamp)
        TelemetryRow("Screen / Window", status.currentScreenName)
        TelemetryRow("Detection Attempts", "${status.attemptsCount}")
    }
}

@Composable
private fun TelemetryRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = SkipperTextSecondary)
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) SkipperPrimary else SkipperTextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun LogLineItem(log: LogEvent) {
    val levelColor = when (log.level) {
        LogLevel.DEBUG -> SkipperTextMuted
        LogLevel.INFO -> SkipperTextSecondary
        LogLevel.ACTION -> SkipperPrimary
        LogLevel.WARN -> SkipperWarning
        LogLevel.ERROR -> SkipperDanger
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = log.timestamp,
            color = SkipperTextMuted,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "[${log.level.name}]",
            color = levelColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = log.message,
            color = if (log.level == LogLevel.ACTION) SkipperPrimary else SkipperTextPrimary,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 15.sp,
            modifier = Modifier.weight(1f)
        )
    }
}
