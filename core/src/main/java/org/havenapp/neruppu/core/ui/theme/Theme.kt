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

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private fun NeruppuColors.toMaterialScheme(dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = orange,
        onPrimary = onOrange,
        primaryContainer = orangeSoft,
        onPrimaryContainer = textPrimary,
        secondary = blue,
        onSecondary = onBlue,
        secondaryContainer = blueSoft,
        onSecondaryContainer = textPrimary,
        tertiary = amber,
        onTertiary = onAmber,
        tertiaryContainer = amberSoft,
        onTertiaryContainer = textPrimary,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceMuted,
        onSurfaceVariant = textSecondary,
        outline = border,
        outlineVariant = border,
        error = red,
        onError = onRed,
        errorContainer = redSoft,
        onErrorContainer = textPrimary,
        surfaceTint = orange
    )
} else {
    lightColorScheme(
        primary = orange,
        onPrimary = onOrange,
        primaryContainer = orangeSoft,
        onPrimaryContainer = textPrimary,
        secondary = blue,
        onSecondary = onBlue,
        secondaryContainer = blueSoft,
        onSecondaryContainer = textPrimary,
        tertiary = amber,
        onTertiary = onAmber,
        tertiaryContainer = amberSoft,
        onTertiaryContainer = textPrimary,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceMuted,
        onSurfaceVariant = textSecondary,
        outline = border,
        outlineVariant = border,
        error = red,
        onError = onRed,
        errorContainer = redSoft,
        onErrorContainer = textPrimary,
        surfaceTint = orange
    )
}

@Composable
fun NeruppuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkNeruppuColors else LightNeruppuColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = palette.background.toArgb()
            window.navigationBarColor = palette.surface.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(LocalNeruppuColors provides palette) {
        MaterialTheme(
            colorScheme = palette.toMaterialScheme(darkTheme),
            typography = Typography,
            content = content
        )
    }
}
