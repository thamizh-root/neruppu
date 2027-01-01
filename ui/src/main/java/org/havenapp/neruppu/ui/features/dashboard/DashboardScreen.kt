/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.ui.features.dashboard


import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.havenapp.neruppu.core.ui.theme.*
import org.havenapp.neruppu.domain.model.SensorCapabilities
import org.havenapp.neruppu.domain.util.SensorSensitivity
import org.havenapp.neruppu.ui.R
import org.havenapp.neruppu.ui.components.BigButton
import org.havenapp.neruppu.ui.components.SensorCard
import kotlin.math.roundToInt

private const val AUDIO_MAX_RMS = 500f
private const val LIGHT_MAX_LUX = 1000f
private const val MS_PER_SECOND = 1000L
private const val MS_PER_MINUTE = 60_000L
private const val MS_PER_HOUR = 3_600_000L

@Composable
fun DashboardScreen(
    isMonitoring: Boolean,
    motionLevel: Double,
    audioLevel: Float,
    lightLevel: Float,
    lightDeltaLux: Float = 0f,
    lightThresholdLux: Float = SensorSensitivity.MIN_LIGHT_CHANGE_LUX,
    accelerometerRatio: Float = 0f,
    accelerometerThresholdReached: Boolean = false,
    onToggleMonitoring: () -> Unit,
    sessionStartTime: Long = 0L,
    lastGuardedTime: Long = 0L,
    // Camera integration
    useFrontCamera: Boolean = false,
    motionThresholdPercent: Float = 15f,
    audioThresholdRms: Float = 200f,
    capabilities: SensorCapabilities = SensorCapabilities(),
    motionEnabled: Boolean = true,
    soundEnabled: Boolean = true,
    lightEnabled: Boolean = true
) {
    val showMotion = capabilities.hasCamera && motionEnabled
    val showAudio = capabilities.hasMicrophone && soundEnabled
    val showLight = capabilities.hasLight && lightEnabled
    val showAccelerometer = capabilities.hasAccelerometer
    val lightRatio = if (lightThresholdLux > 0f) lightDeltaLux / lightThresholdLux else 0f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // Status Bar & Topbar
            DashboardTopbar()

            // Shield Hero Section
            ShieldHero(isMonitoring = isMonitoring, sessionStartTime = sessionStartTime, lastGuardedTime = lastGuardedTime)

            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = if (isMonitoring) 6.dp else 12.dp)
                    .weight(1f)
            ) {
                if (isMonitoring) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_live_sensors),
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        val audioChartMax = maxOf(AUDIO_MAX_RMS, audioThresholdRms * 1.2f)
                        if (showMotion || showAudio || showLight || showAccelerometer) {
                            PixelPerfectDashboard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (showAccelerometer) 140.dp else 112.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp)),
                                motionLevel = motionLevel.toFloat(),
                                audioLevel = (audioLevel / audioChartMax).coerceIn(0f, 1f),
                                lightLevel = (lightRatio / 2f).coerceIn(0f, 1f),
                                accelerometerLevel = (accelerometerRatio / 2f).coerceIn(0f, 1f),
                                showMotion = showMotion,
                                showAudio = showAudio,
                                showLight = showLight,
                                showAccelerometer = showAccelerometer,
                                motionThresholdFraction = (motionThresholdPercent / 100f).coerceIn(0f, 1f),
                                audioThresholdFraction = (audioThresholdRms / audioChartMax).coerceIn(0f, 1f),
                                lightThresholdFraction = 0.5f,
                                accelerometerThresholdFraction = 0.5f
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))

                        SensorGrid(
                            motionLevel = motionLevel,
                            audioLevel = audioLevel,
                            lightLevel = lightLevel,
                            lightDeltaLux = lightDeltaLux,
                            lightThresholdLux = lightThresholdLux,
                            accelerometerRatio = accelerometerRatio,
                            accelerometerThresholdReached = accelerometerThresholdReached,
                            motionThresholdPercent = motionThresholdPercent,
                            audioThresholdRms = audioThresholdRms,
                            capabilities = capabilities,
                            motionEnabled = motionEnabled,
                            soundEnabled = soundEnabled,
                            lightEnabled = lightEnabled
                        )
                    }
                } else {
                    // Space for starting the monitoring
                    Spacer(modifier = Modifier.weight(1f))
                }
                
                Spacer(modifier = Modifier.height(12.dp))

                BigButton(
                    text = if (isMonitoring) stringResource(R.string.dashboard_stop_monitoring) else stringResource(R.string.dashboard_start_guarding),
                    iconPainter = if (isMonitoring) null else painterResource(id = R.drawable.neruppu_brand_logo),
                    iconVector = if (isMonitoring) Icons.Default.Stop else null,
                    onClick = onToggleMonitoring,
                    secondary = isMonitoring,
                    backgroundColor = if (isMonitoring) BackgroundPrimary.copy(alpha = 0.8f) else null
                )
            }
        }
    }
}



@Composable
fun DashboardTopbar() {
    Column {
        // Topbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = R.drawable.neruppu_brand_logo),
                    contentDescription = null,
                    tint = NeruppuOrange,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.dashboard_brand_neru),
                    color = BackgroundPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = stringResource(R.string.dashboard_brand_ppu),
                    color = NeruppuOrange,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun ShieldHero(isMonitoring: Boolean, sessionStartTime: Long, lastGuardedTime: Long) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val compact = isMonitoring
    val pulseSize = if (compact) 76.dp else 108.dp
    val shieldSize = if (compact) 56.dp else 80.dp
    val shieldIconSize = if (compact) 28.dp else 40.dp

    val currentTime = System.currentTimeMillis()
    val timeText = when {
        isMonitoring && sessionStartTime > 0 -> {
            val elapsedMs = currentTime - sessionStartTime
            val hours = (elapsedMs / MS_PER_HOUR).toInt()
            val minutes = ((elapsedMs / MS_PER_MINUTE) % 60).toInt()
            val startTime = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(sessionStartTime))
            "$startTime \u00b7 ${hours}h ${minutes}m active"
        }
        !isMonitoring && lastGuardedTime > 0 -> {
            val elapsedMs = currentTime - lastGuardedTime
            val hours = (elapsedMs / MS_PER_HOUR).toInt()
            val minutes = ((elapsedMs / MS_PER_MINUTE) % 60).toInt()
            if (hours > 0) stringResource(R.string.dashboard_last_guarded, hours, minutes) else stringResource(R.string.dashboard_last_guarded_minutes, minutes)
        }
        else -> stringResource(R.string.dashboard_never_guarded)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (compact) 8.dp else 20.dp, bottom = if (compact) 8.dp else 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Pulse Ring
            if (isMonitoring) {
                Box(
                    modifier = Modifier
                        .size(pulseSize)
                        .border(1.dp, NeruppuOrange.copy(alpha = 0.18f * pulseAlpha), CircleShape)
                )
            }
            
            // Shield Ring
            Box(
                modifier = Modifier
                    .size(shieldSize)
                    .border(3.dp, if (isMonitoring) NeruppuOrange else IdleBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.neruppu_brand_logo),
                    contentDescription = null,
                    tint = if (isMonitoring) NeruppuOrange else IdleIcon,
                    modifier = Modifier.size(shieldIconSize)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(if (compact) 6.dp else 12.dp))
        Text(stringResource(R.string.dashboard_device_is), color = TextTertiary, style = MaterialTheme.typography.bodyMedium)
        Text(
            if (isMonitoring) stringResource(R.string.dashboard_guarding) else stringResource(R.string.dashboard_idle),
            color = if (isMonitoring) BackgroundPrimary else TextSecondary,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium
        )
        Text(
            timeText,
            color = TextSecondary,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(bottom = if (compact) 8.dp else 16.dp)
        )

        Row(
            modifier = Modifier
                .background(
                    if (isMonitoring) NeruppuGreen.copy(alpha = 0.15f) else TextSecondary.copy(alpha = 0.12f),
                    CircleShape
                )
                .border(
                    0.5.dp,
                    if (isMonitoring) NeruppuGreen.copy(alpha = 0.3f) else BorderTertiary,
                    CircleShape
                )
                .padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(if (isMonitoring) NeruppuGreen else TextSecondary, CircleShape)
            )
            Text(
                if (isMonitoring) stringResource(R.string.dashboard_all_sensors_live) else stringResource(R.string.dashboard_monitoring_off),
                color = if (isMonitoring) NeruppuGreen else TextSecondary,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun SensorGrid(
    motionLevel: Double,
    audioLevel: Float,
    lightLevel: Float,
    lightDeltaLux: Float = 0f,
    lightThresholdLux: Float = SensorSensitivity.MIN_LIGHT_CHANGE_LUX,
    accelerometerRatio: Float = 0f,
    accelerometerThresholdReached: Boolean = false,
    motionThresholdPercent: Float = 15f,
    audioThresholdRms: Float = 200f,
    capabilities: SensorCapabilities = SensorCapabilities(),
    motionEnabled: Boolean = true,
    soundEnabled: Boolean = true,
    lightEnabled: Boolean = true
) {
    val showMotion = capabilities.hasCamera && motionEnabled
    val showAudio = capabilities.hasMicrophone && soundEnabled
    val showLight = capabilities.hasLight && lightEnabled
    val motionRatio = if (motionThresholdPercent > 0f) motionLevel.toFloat() / motionThresholdPercent else 0f
    val audioRatio = if (audioThresholdRms > 0f) audioLevel / audioThresholdRms else 0f
    val lightRatio = if (lightThresholdLux > 0f) lightDeltaLux / lightThresholdLux else 0f

    val cards = buildList {
        if (capabilities.hasCamera && motionEnabled) {
            add(
                SensorCardModel(
                    icon = Icons.Default.CameraAlt,
                    name = "Motion",
                    value = thresholdValueText(motionRatio),
                    progress = (motionRatio / 2f).coerceIn(0f, 1f),
                    color = NeruppuOrange,
                    thresholdFraction = 0.5f
                )
            )
        }
        if (capabilities.hasMicrophone && soundEnabled) {
            add(
                SensorCardModel(
                    icon = Icons.Default.Mic,
                    name = "Sound",
                    value = thresholdValueText(audioRatio),
                    progress = (audioRatio / 2f).coerceIn(0f, 1f),
                    color = NeruppuBlue,
                    thresholdFraction = 0.5f
                )
            )
        }
        if (capabilities.hasLight && lightEnabled) {
            add(
                SensorCardModel(
                    icon = Icons.Default.WbSunny,
                    name = "Luminosity",
                    value = lightThresholdText(lightRatio),
                    progress = (lightRatio / 2f).coerceIn(0f, 1f),
                    color = NeruppuAmber,
                    thresholdFraction = 0.5f
                )
            )
        }
        if (capabilities.hasAccelerometer) {
            add(
                SensorCardModel(
                    icon = Icons.Default.OpenWith,
                    name = "Accelerometer",
                    value = if (accelerometerThresholdReached) "Threshold reached" else thresholdValueText(accelerometerRatio),
                    progress = (accelerometerRatio / 2f).coerceIn(0f, 1f),
                    color = NeruppuGreen,
                    thresholdFraction = 0.5f
                )
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cards.chunked(2).forEach { rowCards ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowCards.forEach { card ->
                    SensorCard(
                        icon = card.icon,
                        name = card.name,
                        value = card.value,
                        progress = card.progress,
                        color = card.color,
                        thresholdFraction = card.thresholdFraction,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowCards.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private data class SensorCardModel(
    val icon: ImageVector,
    val name: String,
    val value: String,
    val progress: Float,
    val color: Color,
    val thresholdFraction: Float? = null
)

private fun thresholdValueText(ratio: Float): String =
    if (ratio >= 1f) "Threshold reached" else "${(ratio * 100f).roundToInt()}% of threshold"

private fun lightThresholdText(ratio: Float): String = when {
    ratio >= 1f -> "Threshold reached"
    ratio <= 0.01f -> "Stable"
    else -> "${(ratio * 100f).roundToInt()}% of threshold"
}

@Preview(showBackground = true)
@Composable
fun DashboardIdlePreview() {
    NeruppuTheme {
        DashboardScreen(
            isMonitoring = false,
            motionLevel = 0.0,
            audioLevel = 0f,
            lightLevel = 300f,
            accelerometerRatio = 0f,
            accelerometerThresholdReached = false,
            onToggleMonitoring = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardGuardingPreview() {
    NeruppuTheme {
        DashboardScreen(
            isMonitoring = true,
            motionLevel = 18.0,
            audioLevel = 42f,
            lightLevel = 310f,
            accelerometerRatio = 1.3f,
            accelerometerThresholdReached = true,
            onToggleMonitoring = {}
        )
    }
}
