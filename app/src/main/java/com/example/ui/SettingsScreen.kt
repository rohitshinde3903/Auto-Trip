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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.config.ConfigManager
import com.example.config.SkipperConfig
import com.example.ui.theme.SkipperBorder
import com.example.ui.theme.SkipperPrimary
import com.example.ui.theme.SkipperSecondary
import com.example.ui.theme.SkipperSurface
import com.example.ui.theme.SkipperSurfaceVariant
import com.example.ui.theme.SkipperTextMuted
import com.example.ui.theme.SkipperTextPrimary
import com.example.ui.theme.SkipperTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    val config by ConfigManager.config.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    "Detection & Engine Settings",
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
                IconButton(onClick = { ConfigManager.resetToDefaults() }) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Reset Defaults",
                        tint = SkipperPrimary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SkipperSurface)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Confidence Thresholds Section
            SettingsCard(title = "CONFIDENCE THRESHOLDS") {
                ThresholdSlider(
                    label = "Watch Ads Threshold",
                    description = "Minimum confidence required before tapping Watch Ads button",
                    value = config.watchAdsThreshold,
                    onValueChange = { newVal ->
                        ConfigManager.updateConfig { it.copy(watchAdsThreshold = newVal) }
                    }
                )

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 12.dp))

                ThresholdSlider(
                    label = "Close (X) Button Threshold",
                    description = "Minimum confidence required before tapping Close button",
                    value = config.closeButtonThreshold,
                    onValueChange = { newVal ->
                        ConfigManager.updateConfig { it.copy(closeButtonThreshold = newVal) }
                    }
                )
            }

            // Timing & Debounce Section
            SettingsCard(title = "TIMING & SAFETY DELAYS") {
                ToggleOption(
                    title = "Strict Single Click Per Target",
                    description = "Guarantees Watch Ads and Close buttons are tapped exactly once per rotation",
                    checked = config.enforceSingleClickPerTarget,
                    onCheckedChange = { ConfigManager.updateConfig { c -> c.copy(enforceSingleClickPerTarget = it) } }
                )

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 12.dp))

                DurationSlider(
                    label = "Close (X) Button Appearance Delay",
                    description = "Wait 5s (or configured time) after close button appears before tapping",
                    valueMs = config.closeAppearanceDelayMs,
                    range = 1000L..15000L,
                    step = 1000L,
                    onValueChange = { ConfigManager.updateConfig { c -> c.copy(closeAppearanceDelayMs = it) } }
                )

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 12.dp))

                DurationSlider(
                    label = "Batch Rest Duration (after 10 rotations)",
                    description = "Rest duration (1 minute default) after completing every 10 ad rotations",
                    valueMs = config.batchRestDurationMs,
                    range = 10000L..180000L,
                    step = 10000L,
                    onValueChange = { ConfigManager.updateConfig { c -> c.copy(batchRestDurationMs = it) } }
                )

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 12.dp))

                ToggleOption(
                    title = "Randomized Watch Ads Gap (1s - 5s)",
                    description = "Adds a randomized natural pause before pressing the Watch Ads button",
                    checked = config.randomizeWatchAdsDelay,
                    onCheckedChange = { ConfigManager.updateConfig { c -> c.copy(randomizeWatchAdsDelay = it) } }
                )

                if (config.randomizeWatchAdsDelay) {
                    Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 12.dp))

                    DurationSlider(
                        label = "Minimum Watch Ads Gap",
                        description = "Minimum random pause before pressing Watch Ads button",
                        valueMs = config.minWatchAdsDelayMs,
                        range = 500L..4000L,
                        step = 250L,
                        onValueChange = { ConfigManager.updateConfig { c -> c.copy(minWatchAdsDelayMs = it) } }
                    )

                    Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 12.dp))

                    DurationSlider(
                        label = "Maximum Watch Ads Gap",
                        description = "Maximum random pause before pressing Watch Ads button",
                        valueMs = config.maxWatchAdsDelayMs,
                        range = 2000L..10000L,
                        step = 500L,
                        onValueChange = { ConfigManager.updateConfig { c -> c.copy(maxWatchAdsDelayMs = it) } }
                    )
                }

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 12.dp))

                DurationSlider(
                    label = "Click Cooldown",
                    description = "Prevents duplicate taps within this debounce window",
                    valueMs = config.clickCooldownMs,
                    range = 400L..3000L,
                    step = 100L,
                    onValueChange = { ConfigManager.updateConfig { c -> c.copy(clickCooldownMs = it) } }
                )

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 12.dp))

                DurationSlider(
                    label = "Screen Transition Delay",
                    description = "Waiting buffer after tapping for advertisement to load",
                    valueMs = config.screenChangeDelayMs,
                    range = 500L..4000L,
                    step = 250L,
                    onValueChange = { ConfigManager.updateConfig { c -> c.copy(screenChangeDelayMs = it) } }
                )

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 12.dp))

                DurationSlider(
                    label = "Close Search Timeout",
                    description = "Maximum time to search for Close button before re-verifying",
                    valueMs = config.closeSearchTimeoutMs,
                    range = 10000L..90000L,
                    step = 5000L,
                    onValueChange = { ConfigManager.updateConfig { c -> c.copy(closeSearchTimeoutMs = it) } }
                )
            }

            // Detection Methods Section
            SettingsCard(title = "DETECTION METHODS") {
                ToggleOption(
                    title = "Method 1: Accessibility Hierarchy",
                    description = "Inspect node text, descriptions, and bounds",
                    checked = config.accessibilityDetectionEnabled,
                    onCheckedChange = { ConfigManager.updateConfig { c -> c.copy(accessibilityDetectionEnabled = it) } }
                )

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 10.dp))

                ToggleOption(
                    title = "Method 2: Visual Template Matching",
                    description = "Compare screen screenshots with reference asset templates",
                    checked = config.visualDetectionEnabled,
                    onCheckedChange = { ConfigManager.updateConfig { c -> c.copy(visualDetectionEnabled = it) } }
                )
            }

            // Debug & Developer Overlay Section
            SettingsCard(title = "DEBUGGING & OVERLAYS") {
                ToggleOption(
                    title = "Detection Target Box Overlay",
                    description = "Draw bounding rectangle & confidence over detected buttons",
                    checked = config.showDebugOverlay,
                    onCheckedChange = { ConfigManager.updateConfig { c -> c.copy(showDebugOverlay = it) } }
                )

                Divider(color = SkipperBorder, modifier = Modifier.padding(vertical = 10.dp))

                ToggleOption(
                    title = "Verbose Logging Mode",
                    description = "Emit state transitions and candidate bounds to logcat & debug tab",
                    checked = config.debugMode,
                    onCheckedChange = { ConfigManager.updateConfig { c -> c.copy(debugMode = it) } }
                )
            }

            // Reset Button
            OutlinedButton(
                onClick = { ConfigManager.resetToDefaults() },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = SkipperTextMuted)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reset All Settings to Default", color = SkipperTextMuted)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SkipperBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SkipperSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SkipperTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun ThresholdSlider(
    label: String,
    description: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = SkipperTextPrimary)
            Text(
                "${(value * 100).toInt()}%",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SkipperPrimary
            )
        }
        Text(description, fontSize = 11.sp, color = SkipperTextSecondary, modifier = Modifier.padding(top = 2.dp))

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0.50f..0.98f,
            steps = 24,
            colors = SliderDefaults.colors(
                thumbColor = SkipperPrimary,
                activeTrackColor = SkipperPrimary,
                inactiveTrackColor = SkipperSurfaceVariant
            )
        )
    }
}

@Composable
private fun DurationSlider(
    label: String,
    description: String,
    valueMs: Long,
    range: ClosedRange<Long>,
    step: Long,
    onValueChange: (Long) -> Unit
) {
    val displayValue = if (valueMs >= 1000L) String.format("%.1fs", valueMs / 1000f) else "${valueMs}ms"

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = SkipperTextPrimary)
            Text(displayValue, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SkipperSecondary)
        }
        Text(description, fontSize = 11.sp, color = SkipperTextSecondary, modifier = Modifier.padding(top = 2.dp))

        Slider(
            value = valueMs.toFloat(),
            onValueChange = { onValueChange(it.toLong()) },
            valueRange = range.start.toFloat()..range.endInclusive.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = SkipperSecondary,
                activeTrackColor = SkipperSecondary,
                inactiveTrackColor = SkipperSurfaceVariant
            )
        )
    }
}

@Composable
private fun ToggleOption(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = SkipperTextPrimary)
            Text(description, fontSize = 11.sp, color = SkipperTextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SkipperPrimary
            )
        )
    }
}
