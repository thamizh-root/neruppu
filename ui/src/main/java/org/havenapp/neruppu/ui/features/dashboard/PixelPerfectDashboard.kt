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
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

import androidx.compose.ui.tooling.preview.Preview
import org.havenapp.neruppu.core.ui.theme.NeruppuTheme
import org.havenapp.neruppu.core.ui.theme.*

/**
 * A pixel-perfect, real-time visualization dashboard inspired by Adafruit heatmaps.
 * Displays motion (Yellow), audio (Blue), and light (Green) waves on a grey background.
 */
@Composable
fun PixelPerfectDashboard(
    modifier: Modifier = Modifier,
    motionLevel: Float, // 0.0 to 100.0
    audioLevel: Float,  // Normalized 0.0 to 1.0
    lightLevel: Float,  // Normalized 0.0 to 1.0
    showAudio: Boolean = true,
    backgroundColor: Color = ChartBackground,
    historySize: Int = 100
) {
    val motionHistory = remember { mutableStateListOf<Float>().apply { repeat(historySize) { add(0f) } } }
    val audioHistory = remember { mutableStateListOf<Float>().apply { repeat(historySize) { add(0f) } } }
    val lightHistory = remember { mutableStateListOf<Float>().apply { repeat(historySize) { add(0f) } } }

    // Update history when new data arrives
    LaunchedEffect(motionLevel, audioLevel, lightLevel) {
        motionHistory.add(motionLevel / 100f)
        if (motionHistory.size > historySize) motionHistory.removeAt(0)

        audioHistory.add(audioLevel)
        if (audioHistory.size > historySize) audioHistory.removeAt(0)

        lightHistory.add(lightLevel)
        if (lightHistory.size > historySize) lightHistory.removeAt(0)
    }

    Canvas(modifier = modifier.background(backgroundColor)) {
        val width = size.width
        val height = size.height
        val barWidth = width / historySize
        val sectionHeight = height / 3

        // Colors
        val motionColor = ChartYellow
        val audioColor = ChartBlue
        val lightColor = ChartGreen

        // Draw Motion (Top)
        motionHistory.forEachIndexed { index, value ->
            val x = index * barWidth
            val h = value * sectionHeight
            drawRect(
                color = motionColor.copy(alpha = 0.8f),
                topLeft = Offset(x, sectionHeight - h),
                size = Size(barWidth, h)
            )
        }

        // Draw Audio (Middle)
        if (showAudio) {
            audioHistory.forEachIndexed { index, value ->
                val x = index * barWidth
                val h = value * sectionHeight
                drawRect(
                    color = audioColor.copy(alpha = 0.8f),
                    topLeft = Offset(x, (sectionHeight * 2) - h),
                    size = Size(barWidth, h)
                )
            }
        }

        // Draw Light (Bottom)
        lightHistory.forEachIndexed { index, value ->
            val x = index * barWidth
            val h = value * sectionHeight
            drawRect(
                color = lightColor.copy(alpha = 0.8f),
                topLeft = Offset(x, height - h),
                size = Size(barWidth, h)
            )
        }

        // Draw Grid Lines
        val gridColor = BackgroundPrimary.copy(alpha = 0.1f)
        drawLine(gridColor, Offset(0f, sectionHeight), Offset(width, sectionHeight), 1f)
        drawLine(gridColor, Offset(0f, sectionHeight * 2), Offset(width, sectionHeight * 2), 1f)
    }
}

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
            lightLevel = 0.3f
        )
    }
}
