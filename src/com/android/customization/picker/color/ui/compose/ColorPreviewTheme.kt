/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.customization.picker.color.ui.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.RippleDefaults.InsetFocusRingRippleThemeConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.picker.customization.ui.viewmodel.ColorUpdateViewModel
import com.google.ux.material.libmonet.dynamiccolor.DynamicScheme
import com.google.ux.material.libmonet.dynamiccolor.MaterialDynamicColors

@Immutable
data class CustomColorScheme(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val onPrimaryFixedVariant: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val secondaryFixedDim: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val tertiaryFixed: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val surfaceBright: Color,
    val surfaceDim: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color,
)

val defaultCustomColorScheme =
    CustomColorScheme(
        primary = Color.Transparent,
        onPrimary = Color.Transparent,
        primaryContainer = Color.Transparent,
        onPrimaryContainer = Color.Transparent,
        onPrimaryFixedVariant = Color.Transparent,
        secondary = Color.Transparent,
        onSecondary = Color.Transparent,
        secondaryContainer = Color.Transparent,
        onSecondaryContainer = Color.Transparent,
        secondaryFixedDim = Color.Transparent,
        tertiary = Color.Transparent,
        onTertiary = Color.Transparent,
        tertiaryContainer = Color.Transparent,
        onTertiaryContainer = Color.Transparent,
        tertiaryFixed = Color.Transparent,
        surface = Color.Transparent,
        onSurface = Color.Transparent,
        onSurfaceVariant = Color.Transparent,
        surfaceBright = Color.Transparent,
        surfaceDim = Color.Transparent,
        surfaceContainer = Color.Transparent,
        surfaceContainerHigh = Color.Transparent,
        surfaceContainerHighest = Color.Transparent,
        outline = Color.Transparent,
    )

val LocalAnimatedColorScheme = compositionLocalOf { defaultCustomColorScheme }

@Composable
fun ColorPreviewTheme(scheme: ColorScheme, content: @Composable () -> Unit) {
    val colorTransitionData = updateTransitionData(scheme)
    val context = LocalContext.current
    val isFocusRingsEnabled = remember { BaseFlags.get(context).isFocusRingsEnabled() }

    // Done at the root so that the whole content tree will receive the LocalAnimatedColorScheme.
    val providers =
        if (isFocusRingsEnabled) {
            arrayOf(
                LocalAnimatedColorScheme provides colorTransitionData,
                LocalRippleThemeConfiguration provides InsetFocusRingRippleThemeConfiguration,
            )
        } else {
            arrayOf(LocalAnimatedColorScheme provides colorTransitionData)
        }
    CompositionLocalProvider(values = providers, content = content)
}

@Composable
fun updateTransitionData(colorScheme: ColorScheme): CustomColorScheme {
    val targetScheme = colorScheme.toCustomColorScheme()
    var fromScheme by remember { mutableStateOf(targetScheme) }
    var toScheme by remember { mutableStateOf(targetScheme) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(targetScheme) {
        if (targetScheme != toScheme) {
            fromScheme = lerp(fromScheme, toScheme, progress.value)
            toScheme = targetScheme
            progress.snapTo(0f)
            progress.animateTo(
                1f,
                tween(
                    durationMillis = ColorUpdateViewModel.COLOR_ANIMATION_DURATION_MILLIS.toInt(),
                    easing = LinearEasing,
                ),
            )
        }
    }
    return lerp(fromScheme, toScheme, progress.value)
}

fun lerp(start: CustomColorScheme, stop: CustomColorScheme, fraction: Float): CustomColorScheme {
    return CustomColorScheme(
        primary = lerp(start.primary, stop.primary, fraction),
        onPrimary = lerp(start.onPrimary, stop.onPrimary, fraction),
        primaryContainer = lerp(start.primaryContainer, stop.primaryContainer, fraction),
        onPrimaryContainer = lerp(start.onPrimaryContainer, stop.onPrimaryContainer, fraction),
        onPrimaryFixedVariant =
            lerp(start.onPrimaryFixedVariant, stop.onPrimaryFixedVariant, fraction),
        secondary = lerp(start.secondary, stop.secondary, fraction),
        onSecondary = lerp(start.onSecondary, stop.onSecondary, fraction),
        secondaryContainer = lerp(start.secondaryContainer, stop.secondaryContainer, fraction),
        onSecondaryContainer =
            lerp(start.onSecondaryContainer, stop.onSecondaryContainer, fraction),
        secondaryFixedDim = lerp(start.secondaryFixedDim, stop.secondaryFixedDim, fraction),
        tertiary = lerp(start.tertiary, stop.tertiary, fraction),
        onTertiary = lerp(start.onTertiary, stop.onTertiary, fraction),
        tertiaryContainer = lerp(start.tertiaryContainer, stop.tertiaryContainer, fraction),
        onTertiaryContainer = lerp(start.onTertiaryContainer, stop.onTertiaryContainer, fraction),
        tertiaryFixed = lerp(start.tertiaryFixed, stop.tertiaryFixed, fraction),
        surface = lerp(start.surface, stop.surface, fraction),
        onSurface = lerp(start.onSurface, stop.onSurface, fraction),
        onSurfaceVariant = lerp(start.onSurfaceVariant, stop.onSurfaceVariant, fraction),
        surfaceBright = lerp(start.surfaceBright, stop.surfaceBright, fraction),
        surfaceDim = lerp(start.surfaceDim, stop.surfaceDim, fraction),
        surfaceContainer = lerp(start.surfaceContainer, stop.surfaceContainer, fraction),
        surfaceContainerHigh =
            lerp(start.surfaceContainerHigh, stop.surfaceContainerHigh, fraction),
        surfaceContainerHighest =
            lerp(start.surfaceContainerHighest, stop.surfaceContainerHighest, fraction),
        outline = lerp(start.outline, stop.outline, fraction),
    )
}

fun ColorScheme.toCustomColorScheme(): CustomColorScheme {
    return CustomColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        onPrimaryFixedVariant = onPrimaryFixedVariant,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        secondaryFixedDim = secondaryFixedDim,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        tertiaryFixed = tertiaryFixed,
        surface = surface,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        surfaceBright = surfaceBright,
        surfaceDim = surfaceDim,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
    )
}

// Convert DynamicScheme to Compose ColorScheme
// TODO (b/450071500): use dynamiccolors library to get Compose ColorScheme when it is ready
fun getColorScheme(scheme: DynamicScheme): ColorScheme {
    val materialColors = MaterialDynamicColors()
    return ColorScheme(
        primary = Color(materialColors.primary().getArgb(scheme)),
        onPrimary = Color(materialColors.onPrimary().getArgb(scheme)),
        primaryContainer = Color(materialColors.primaryContainer().getArgb(scheme)),
        onPrimaryContainer = Color(materialColors.onPrimaryContainer().getArgb(scheme)),
        inversePrimary = Color(materialColors.inversePrimary().getArgb(scheme)),
        secondary = Color(materialColors.secondary().getArgb(scheme)),
        onSecondary = Color(materialColors.onSecondary().getArgb(scheme)),
        secondaryContainer = Color(materialColors.secondaryContainer().getArgb(scheme)),
        onSecondaryContainer = Color(materialColors.onSecondaryContainer().getArgb(scheme)),
        tertiary = Color(materialColors.tertiary().getArgb(scheme)),
        onTertiary = Color(materialColors.onTertiary().getArgb(scheme)),
        tertiaryContainer = Color(materialColors.tertiaryContainer().getArgb(scheme)),
        onTertiaryContainer = Color(materialColors.onTertiaryContainer().getArgb(scheme)),
        background = Color(materialColors.background().getArgb(scheme)),
        onBackground = Color(materialColors.onBackground().getArgb(scheme)),
        surface = Color(materialColors.surface().getArgb(scheme)),
        onSurface = Color(materialColors.onSurface().getArgb(scheme)),
        surfaceVariant = Color(materialColors.surfaceVariant().getArgb(scheme)),
        onSurfaceVariant = Color(materialColors.onSurfaceVariant().getArgb(scheme)),
        surfaceTint = Color(materialColors.surfaceTint().getArgb(scheme)),
        inverseSurface = Color(materialColors.inverseSurface().getArgb(scheme)),
        inverseOnSurface = Color(materialColors.inverseOnSurface().getArgb(scheme)),
        error = Color(materialColors.error().getArgb(scheme)),
        onError = Color(materialColors.onError().getArgb(scheme)),
        errorContainer = Color(materialColors.errorContainer().getArgb(scheme)),
        onErrorContainer = Color(materialColors.onErrorContainer().getArgb(scheme)),
        outline = Color(materialColors.outline().getArgb(scheme)),
        outlineVariant = Color(materialColors.outlineVariant().getArgb(scheme)),
        scrim = Color(materialColors.scrim().getArgb(scheme)),
        surfaceBright = Color(materialColors.surfaceBright().getArgb(scheme)),
        surfaceDim = Color(materialColors.surfaceDim().getArgb(scheme)),
        surfaceContainer = Color(materialColors.surfaceContainer().getArgb(scheme)),
        surfaceContainerHigh = Color(materialColors.surfaceContainerHigh().getArgb(scheme)),
        surfaceContainerHighest = Color(materialColors.surfaceContainerHighest().getArgb(scheme)),
        surfaceContainerLow = Color(materialColors.surfaceContainerLow().getArgb(scheme)),
        surfaceContainerLowest = Color(materialColors.surfaceContainerLowest().getArgb(scheme)),
        primaryFixed = Color(materialColors.primaryFixed().getArgb(scheme)),
        primaryFixedDim = Color(materialColors.primaryFixedDim().getArgb(scheme)),
        onPrimaryFixed = Color(materialColors.onPrimaryFixed().getArgb(scheme)),
        onPrimaryFixedVariant = Color(materialColors.onPrimaryFixedVariant().getArgb(scheme)),
        secondaryFixed = Color(materialColors.secondaryFixed().getArgb(scheme)),
        secondaryFixedDim = Color(materialColors.secondaryFixedDim().getArgb(scheme)),
        onSecondaryFixed = Color(materialColors.onSecondaryFixed().getArgb(scheme)),
        onSecondaryFixedVariant = Color(materialColors.onSecondaryFixedVariant().getArgb(scheme)),
        tertiaryFixed = Color(materialColors.tertiaryFixed().getArgb(scheme)),
        tertiaryFixedDim = Color(materialColors.tertiaryFixedDim().getArgb(scheme)),
        onTertiaryFixed = Color(materialColors.onTertiaryFixed().getArgb(scheme)),
        onTertiaryFixedVariant = Color(materialColors.onTertiaryFixedVariant().getArgb(scheme)),
    )
}
