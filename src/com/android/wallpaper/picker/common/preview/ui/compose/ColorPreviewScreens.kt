/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.wallpaper.picker.common.preview.ui.compose

import android.view.SurfaceControl
import android.view.SurfaceHolder
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.visible
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.compose.theme.PlatformTheme
import com.android.customization.model.color.ColorOption
import com.android.customization.picker.color.ui.compose.ColorPreviewTheme
import com.android.customization.picker.color.ui.compose.getColorScheme
import com.android.customization.picker.color.ui.viewmodel.ColorPickerViewModel
import com.android.customization.picker.mode.ui.viewmodel.DarkModeViewModel
import com.android.systemui.monet.ColorScheme
import com.android.wallpaper.customization.ui.viewmodel.ThemePickerCustomizationOptionsViewModel
import com.android.wallpaper.picker.common.preview.ui.binder.BasePreviewBinder.MEDIA_OVERLAY_SURFACE_LAYER
import com.android.wallpaper.picker.common.preview.ui.view.CustomizationSurfaceView
import com.android.wallpaper.picker.common.preview.ui.viewmodel.WorkspacePreviewScreen
import com.android.wallpaper.util.DisplayUtils
import kotlinx.coroutines.launch

/**
 * Displays the corresponding workspace screen based on the preview screen flow and enables UI color
 * preview, specifically used in the color picker to display alternating previews.
 */
@Composable
fun ColorPreviewScreens(
    optionsViewModel: ThemePickerCustomizationOptionsViewModel,
    colorPickerViewModel: ColorPickerViewModel,
    darkModeViewModel: DarkModeViewModel,
    displayUtils: DisplayUtils,
) {
    val selectedColorOption by
        colorPickerViewModel.selectedColorOption.collectAsStateWithLifecycle(initialValue = null)
    val overridingColorOption by
        colorPickerViewModel.overridingColorOption.collectAsStateWithLifecycle()
    val selectedStyle by
        colorPickerViewModel.selectedStyle.collectAsStateWithLifecycle(initialValue = null)
    val overridingStyle by
        colorPickerViewModel.overridingStyle.collectAsStateWithLifecycle(initialValue = null)
    val selectedHue by colorPickerViewModel.selectedHue.collectAsStateWithLifecycle()
    val overridingHue by
        colorPickerViewModel.overridingHue.collectAsStateWithLifecycle(initialValue = null)
    val currentScreen by colorPickerViewModel.currentScreen.collectAsStateWithLifecycle()

    val previewingColorOption: ColorOption? by remember {
        derivedStateOf {
            colorPickerViewModel.getCurrentScreenPreviewingColorOption(
                currentScreen = currentScreen,
                selectedHue = selectedHue,
                overridingHue = overridingHue,
                selectedColorOption = selectedColorOption,
                overridingColorOption = overridingColorOption,
            )
        }
    }
    val previewingStyle: Int? by remember {
        derivedStateOf {
            colorPickerViewModel.getPreviewingStyle(
                selectedStyle = selectedStyle,
                overridingStyle = overridingStyle,
                selectedColorOption = selectedColorOption,
                overridingColorOption = overridingColorOption,
            )
        }
    }

    val previewScreen by
        optionsViewModel.workspacePreviewScreen.collectAsStateWithLifecycle(
            initialValue = WorkspacePreviewScreen.LAUNCHER
        )
    val previewingIsDarkMode: Boolean by
        darkModeViewModel.previewingIsDarkMode.collectAsStateWithLifecycle(initialValue = false)

    val coroutineScope = rememberCoroutineScope()

    var onInit by remember { mutableStateOf(true) }
    LaunchedEffect(previewingColorOption, previewingIsDarkMode, previewingStyle) {
        // Skip default initial values
        if (!onInit) {
            optionsViewModel.restartPreviewLoopAnim()
        }
        onInit = false
    }

    PlatformTheme {
        val previewScheme =
            remember(previewingColorOption, previewingIsDarkMode, previewingStyle) {
                previewingColorOption?.let {
                    ColorScheme(it.seedColors, previewingIsDarkMode, previewingStyle ?: it.style)
                        .materialScheme
                }
            }
        val scheme = previewScheme?.let { getColorScheme(it) } ?: MaterialTheme.colorScheme

        ColorPreviewTheme(scheme) {
            val context = LocalContext.current
            val displaySize = remember(context) { displayUtils.getActiveDisplaySize(context) }
            val displayWidth = displaySize.x
            val displayHeight = displaySize.y
            val displayWidthDp = with(LocalDensity.current) { displayWidth.toDp() }
            val displayHeightDp = with(LocalDensity.current) { displayHeight.toDp() }

            Box(
                modifier =
                    Modifier.fillMaxSize()
                        // Capture tap directly without handling accessibility actions.
                        // Accessibility action is currently handled by parent preview card view
                        .pointerInput(Unit) {
                            detectTapGestures {
                                coroutineScope.launch { optionsViewModel.togglePausePreviewAnim() }
                            }
                        }
                        .clearAndSetSemantics { hideFromAccessibility() }
            ) {
                // Render content in full screen, then scale down to fit preview
                Layout(
                    content = {
                        Box(
                            modifier =
                                Modifier.size(width = displayWidthDp, height = displayHeightDp)
                        ) {
                            // Do not animate surface view since setting alpha does not work, only
                            // set visibility
                            AndroidView(
                                modifier =
                                    Modifier.fillMaxSize()
                                        .visible(
                                            previewScreen == WorkspacePreviewScreen.SHADE ||
                                                previewScreen ==
                                                    WorkspacePreviewScreen.WIDGET_PICKER
                                        ),
                                factory = { context ->
                                    CustomizationSurfaceView(context).apply {
                                        compositionOrder = MEDIA_OVERLAY_SURFACE_LAYER
                                        fun blur() {
                                            val sc = this.surfaceControl
                                            val t = SurfaceControl.Transaction()
                                            t.setBackgroundBlurRadius(sc, 100)
                                            t.apply()
                                        }
                                        holder.addCallback(
                                            object : SurfaceHolder.Callback {
                                                override fun surfaceCreated(holder: SurfaceHolder) {
                                                    blur()
                                                }

                                                override fun surfaceChanged(
                                                    p0: SurfaceHolder,
                                                    p1: Int,
                                                    p2: Int,
                                                    p3: Int,
                                                ) {}

                                                override fun surfaceDestroyed(
                                                    holder: SurfaceHolder
                                                ) {}
                                            }
                                        )
                                    }
                                },
                            )
                            AnimatedContent(
                                targetState = previewScreen,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                            ) { value ->
                                SkeletonShade(
                                    isDualShade = displayWidthDp > 600.dp,
                                    modifier =
                                        Modifier.visible(value == WorkspacePreviewScreen.SHADE),
                                )
                                SkeletonWidgetPicker(
                                    isTwoPane = displayWidthDp > 600.dp,
                                    modifier =
                                        Modifier.visible(
                                            value == WorkspacePreviewScreen.WIDGET_PICKER
                                        ),
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                ) { measurables, constraints ->
                    val placeable =
                        measurables.first().measure(Constraints.fixed(displayWidth, displayHeight))
                    val contentScale = constraints.maxWidth.toFloat() / displayWidth
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.placeWithLayer(
                            x = (constraints.maxWidth - displayWidth) / 2,
                            y = (constraints.maxHeight - displayHeight) / 2,
                        ) {
                            scaleX = contentScale
                            scaleY = contentScale
                        }
                    }
                }
            }
        }
    }
}
