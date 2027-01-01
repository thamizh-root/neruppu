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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.ui.tooling.preview.Preview
import org.havenapp.neruppu.core.ui.theme.NeruppuTheme
import org.havenapp.neruppu.core.ui.theme.*

/**
 * A pixel-perfect, real-time visualization dashboard inspired by Adafruit heatmaps.
 * Displays motion (Yellow), audio (Blue), light (Green) and accelerometer (Purple) waves on a grey background.
 */
@Composable
fun PixelPerfectDashboard(
    modifier: Modifier = Modifier,
    motionLevel: Float, // 0.0 to 100.0
    audioLevel: Float,  // Normalized 0.0 to 1.0
    lightLevel: Float,  // Normalized 0.0 to 1.0 (ratio/2)
    accelerometerLevel: Float = 0f, // Normalized 0.0 to 1.0 (ratio/2)
    backgroundColor: Color = ChartBackground,
    historySize: Int = 100,
    showMotion: Boolean = true,
    showAudio: Boolean = true,
    showLight: Boolean = true,
    showAccelerometer: Boolean = false,
    motionThresholdFraction: Float? = null,
    audioThresholdFraction: Float? = null,
    lightThresholdFraction: Float? = null,
    accelerometerThresholdFraction: Float? = null
) {
    val motionHistory = remember { mutableStateListOf<Float>().apply { repeat(historySize) { add(0f) } } }
    val audioHistory = remember { mutableStateListOf<Float>().apply { repeat(historySize) { add(0f) } } }
    val lightHistory = remember { mutableStateListOf<Float>().apply { repeat(historySize) { add(0f) } } }
    val accelerometerHistory = remember { mutableStateListOf<Float>().apply { repeat(historySize) { add(0f) } } }

    // Update history when new data arrives
    LaunchedEffect(
        motionLevel,
        audioLevel,
        lightLevel,
        accelerometerLevel,
        showMotion,
        showAudio,
        showLight,
        showAccelerometer
    ) {
        motionHistory.add(motionLevel / 100f)
        if (motionHistory.size > historySize) motionHistory.removeAt(0)

        audioHistory.add(audioLevel)
        if (audioHistory.size > historySize) audioHistory.removeAt(0)

        lightHistory.add(lightLevel)
        if (lightHistory.size > historySize) lightHistory.removeAt(0)

        accelerometerHistory.add(accelerometerLevel)
        if (accelerometerHistory.size > historySize) accelerometerHistory.removeAt(0)
    }

    val bands = listOfNotNull(
        "Motion".takeIf { showMotion }?.let { SensorBand(it, NeruppuOrange) },
        "Sound".takeIf { showAudio }?.let { SensorBand(it, NeruppuBlue) },
        "Luminosity".takeIf { showLight }?.let { SensorBand(it, NeruppuAmber) },
        "Accelerometer".takeIf { showAccelerometer }?.let { SensorBand(it, NeruppuGreen) }
    )

    Box(modifier = modifier.background(backgroundColor)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val barWidth = width / historySize
            val visibleSections = bands.size.coerceAtLeast(1)
            val sectionHeight = height / visibleSections

            // Colors match the sensor card icons
            val motionColor = NeruppuOrange
            val audioColor = NeruppuBlue
            val lightColor = NeruppuAmber
            val accelerometerColor = NeruppuGreen
            val thresholdColor = Color.White.copy(alpha = 0.85f)
            val thresholdDash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
            var sectionIndex = 0

            if (showMotion) {
                val top = sectionIndex * sectionHeight
                val bottom = top + sectionHeight
                motionHistory.forEachIndexed { index, value ->
                    val x = index * barWidth
                    val h = value.coerceIn(0f, 1f) * sectionHeight
                    drawRect(
                        color = motionColor.copy(alpha = 0.9f),
                        topLeft = Offset(x, bottom - h),
                        size = Size(barWidth, h)
                    )
                }
                motionThresholdFraction?.let { fraction ->
                    val y = bottom - fraction.coerceIn(0f, 1f) * sectionHeight
                    drawLine(
                        color = thresholdColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.5f,
                        pathEffect = thresholdDash
                    )
                }
                sectionIndex++
            }

            if (showAudio) {
                val top = sectionIndex * sectionHeight
                val bottom = top + sectionHeight
                audioHistory.forEachIndexed { index, value ->
                    val x = index * barWidth
                    val h = value.coerceIn(0f, 1f) * sectionHeight
                    drawRect(
                        color = audioColor.copy(alpha = 0.9f),
                        topLeft = Offset(x, bottom - h),
                        size = Size(barWidth, h)
                    )
                }
                audioThresholdFraction?.let { fraction ->
                    val y = bottom - fraction.coerceIn(0f, 1f) * sectionHeight
                    drawLine(
                        color = thresholdColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.5f,
                        pathEffect = thresholdDash
                    )
                }
                sectionIndex++
            }

            if (showLight) {
                val top = sectionIndex * sectionHeight
                val bottom = top + sectionHeight
                lightHistory.forEachIndexed { index, value ->
                    val x = index * barWidth
                    val h = value.coerceIn(0f, 1f) * sectionHeight
                    drawRect(
                        color = lightColor.copy(alpha = 0.9f),
                        topLeft = Offset(x, bottom - h),
                        size = Size(barWidth, h)
                    )
                }
                lightThresholdFraction?.let { fraction ->
                    val y = bottom - fraction.coerceIn(0f, 1f) * sectionHeight
                    drawLine(
                        color = thresholdColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.5f,
                        pathEffect = thresholdDash
                    )
                }
                sectionIndex++
            }

            if (showAccelerometer) {
                val top = sectionIndex * sectionHeight
                val bottom = top + sectionHeight
                accelerometerHistory.forEachIndexed { index, value ->
                    val x = index * barWidth
                    val h = value.coerceIn(0f, 1f) * sectionHeight
                    drawRect(
                        color = accelerometerColor.copy(alpha = 0.9f),
                        topLeft = Offset(x, bottom - h),
                        size = Size(barWidth, h)
                    )
                }
                accelerometerThresholdFraction?.let { fraction ->
                    val y = bottom - fraction.coerceIn(0f, 1f) * sectionHeight
                    drawLine(
                        color = thresholdColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.5f,
                        pathEffect = thresholdDash
                    )
                }
            }

            // Draw Grid Lines
            val gridColor = BackgroundPrimary.copy(alpha = 0.1f)
            for (i in 1 until visibleSections) {
                val y = sectionHeight * i
                drawLine(gridColor, Offset(0f, y), Offset(width, y), 1f)
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            bands.forEach { band ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 6.dp, top = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(8.dp)
                                .background(band.color, RoundedCornerShape(1.dp))
                        )
                        Text(
                            text = band.label,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 8.sp,
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

private data class SensorBand(val label: String, val color: Color)

@Preview(showBackground = true)
@Composable
fun PixelPerfectDashboardPreview() {
    NeruppuTheme {
        PixelPerfectDashboard(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            motionLevel = 45f,
            audioLevel = 0.6f,
            lightLevel = 0.3f,
            accelerometerLevel = 0.4f,
            showAccelerometer = true,
            lightThresholdFraction = 0.5f,
            accelerometerThresholdFraction = 0.5f
        )
    }
}
