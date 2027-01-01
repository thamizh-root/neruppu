/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class NeruppuColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceMuted: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val orange: Color,
    val orangeSoft: Color,
    val orangeBorder: Color,
    val onOrange: Color,
    val blue: Color,
    val blueSoft: Color,
    val onBlue: Color,
    val green: Color,
    val greenSoft: Color,
    val onGreen: Color,
    val amber: Color,
    val amberSoft: Color,
    val onAmber: Color,
    val red: Color,
    val redSoft: Color,
    val onRed: Color,
    val idleBorder: Color,
    val idleIcon: Color,
    val chartBackground: Color,
    val chartGrid: Color,
    val chartThreshold: Color,
    val chartMotion: Color,
    val chartSound: Color,
    val chartLight: Color,
    val mediaBackground: Color
)

val LightNeruppuColors = NeruppuColors(
    background = Color(0xFFF6F3EE),
    surface = Color(0xFFFFFDF9),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFEFE9E1),
    border = Color(0xFFE5DDD2),
    textPrimary = Color(0xFF1C1612),
    textSecondary = Color(0xFF6D6258),
    textTertiary = Color(0xFF9B8F84),
    orange = Color(0xFFD94A0B),
    orangeSoft = Color(0xFFFBE8DC),
    orangeBorder = Color(0xFFF3B497),
    onOrange = Color(0xFFFFFFFF),
    blue = Color(0xFF1D5F9E),
    blueSoft = Color(0xFFE3EFF9),
    onBlue = Color(0xFFFFFFFF),
    green = Color(0xFF147A5C),
    greenSoft = Color(0xFFDDF2EA),
    onGreen = Color(0xFFFFFFFF),
    amber = Color(0xFFA86406),
    amberSoft = Color(0xFFF7EBD3),
    onAmber = Color(0xFFFFFFFF),
    red = Color(0xFFC63B3A),
    redSoft = Color(0xFFF8E0DF),
    onRed = Color(0xFFFFFFFF),
    idleBorder = Color(0xFFC9C0B6),
    idleIcon = Color(0xFF9B8F84),
    chartBackground = Color(0xFFE9E3DC),
    chartGrid = Color(0xFFD8CFC5),
    chartThreshold = Color(0x8C1C1612),
    chartMotion = Color(0xFFD94A0B),
    chartSound = Color(0xFF1D5F9E),
    chartLight = Color(0xFFA86406),
    mediaBackground = Color(0xFF2A241F)
)

val DarkNeruppuColors = NeruppuColors(
    background = Color(0xFF12100E),
    surface = Color(0xFF1A1613),
    surfaceElevated = Color(0xFF221D19),
    surfaceMuted = Color(0xFF2A241F),
    border = Color(0xFF352E27),
    textPrimary = Color(0xFFF5EFE9),
    textSecondary = Color(0xFFB5A89D),
    textTertiary = Color(0xFF877B71),
    orange = Color(0xFFFF7A38),
    orangeSoft = Color(0xFF3A1E11),
    orangeBorder = Color(0xFF6B3A22),
    onOrange = Color(0xFF1C0F08),
    blue = Color(0xFF73B8FF),
    blueSoft = Color(0xFF152A3D),
    onBlue = Color(0xFF0E2030),
    green = Color(0xFF46C99B),
    greenSoft = Color(0xFF12342B),
    onGreen = Color(0xFF06231A),
    amber = Color(0xFFF0B24C),
    amberSoft = Color(0xFF3B2B12),
    onAmber = Color(0xFF2A1B00),
    red = Color(0xFFFF7B78),
    redSoft = Color(0xFF3E1B1B),
    onRed = Color(0xFF2B0808),
    idleBorder = Color(0xFF4A4037),
    idleIcon = Color(0xFF877B71),
    chartBackground = Color(0xFF1D1916),
    chartGrid = Color(0xFF2C2621),
    chartThreshold = Color(0xB3F5EFE9),
    chartMotion = Color(0xFFFF7A38),
    chartSound = Color(0xFF73B8FF),
    chartLight = Color(0xFFF0B24C),
    mediaBackground = Color(0xFF151210)
)

val LocalNeruppuColors = staticCompositionLocalOf { LightNeruppuColors }

object Neruppu {
    val colors: NeruppuColors
        @Composable
        @ReadOnlyComposable
        get() = LocalNeruppuColors.current
}
