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

package com.android.wallpaper.picker.common.preview.ui.binder

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.android.customization.picker.clock.ui.view.ClockViewFactory
import com.android.themepicker.R
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption
import com.android.wallpaper.customization.ui.viewmodel.ThemePickerCustomizationOptionsViewModel
import com.android.wallpaper.model.Screen
import com.android.wallpaper.model.wallpaper.DeviceDisplayType
import com.android.wallpaper.picker.common.preview.ui.compose.ColorPreviewScreens
import com.android.wallpaper.picker.customization.ui.viewmodel.ColorUpdateViewModel
import com.android.wallpaper.picker.customization.ui.viewmodel.CustomizationPickerViewModel2
import com.android.wallpaper.util.DisplayUtils
import com.google.android.material.snackbar.Snackbar
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@Singleton
class ThemePickerWorkspaceBinder
@Inject
constructor(
    private val defaultWorkspaceBinder: DefaultWorkspaceBinder,
    private val displayUtils: DisplayUtils,
    private val baseFlags: BaseFlags,
) : WorkspaceBinder {

    override fun bind(
        view: View,
        viewModel: CustomizationPickerViewModel2,
        colorUpdateViewModel: ColorUpdateViewModel,
        screen: Screen,
        deviceDisplayType: DeviceDisplayType,
        lifecycleOwner: LifecycleOwner,
        clockViewFactory: ClockViewFactory,
    ) {
        val alternativeWorkspaceView: ComposeView =
            view.requireViewById(com.android.wallpaper.R.id.alternative_workspace_view)
        // Bind workspace surface
        defaultWorkspaceBinder.bind(
            view = view,
            viewModel = viewModel,
            colorUpdateViewModel = colorUpdateViewModel,
            screen = screen,
            deviceDisplayType = deviceDisplayType,
            lifecycleOwner = lifecycleOwner,
            clockViewFactory = clockViewFactory,
        )
        // Bind compose view
        if (baseFlags.isColorPickerUpdateEnabled() && screen == Screen.HOME_SCREEN) {
            val optionsViewModel =
                viewModel.customizationOptionsViewModel as ThemePickerCustomizationOptionsViewModel
            alternativeWorkspaceView.apply {
                // Make sure Composable lifecycle aligns with fragment lifecycle
                setViewCompositionStrategy(
                    ViewCompositionStrategy.DisposeOnLifecycleDestroyed(lifecycleOwner)
                )
                setContent {
                    val selectedOption by
                        optionsViewModel.selectedOption.collectAsStateWithLifecycle()
                    val isColorsSelected =
                        selectedOption == ThemePickerHomeCustomizationOption.COLORS
                    alternativeWorkspaceView.visibility =
                        if (isColorsSelected) View.VISIBLE else View.GONE
                    if (isColorsSelected) {
                        ColorPreviewScreens(
                            optionsViewModel = optionsViewModel,
                            colorPickerViewModel = optionsViewModel.colorPickerViewModel2,
                            darkModeViewModel = optionsViewModel.darkModeViewModel,
                            displayUtils = displayUtils,
                        )
                    }
                }
            }
        } else {
            alternativeWorkspaceView.visibility = View.GONE
        }
        val optionsViewModel =
            viewModel.customizationOptionsViewModel as ThemePickerCustomizationOptionsViewModel
        if (baseFlags.isColorPickerUpdateEnabled() && screen == Screen.HOME_SCREEN) {
            lifecycleOwner.lifecycleScope.launch {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    launch {
                        combine(
                                optionsViewModel.isPreviewAnimPlaying,
                                optionsViewModel.selectedOption,
                                ::Pair,
                            )
                            .collect { (isPlaying, selectedOption) ->
                                val actionLabel =
                                    view.context.getString(
                                        if (isPlaying) {
                                            R.string.pause_preview_anim
                                        } else {
                                            R.string.play_preview_anim
                                        }
                                    )
                                if (selectedOption == ThemePickerHomeCustomizationOption.COLORS) {
                                    ViewCompat.replaceAccessibilityAction(
                                        view,
                                        AccessibilityNodeInfoCompat.AccessibilityActionCompat
                                            .ACTION_CLICK,
                                        actionLabel,
                                    ) { _, _ ->
                                        lifecycleOwner.lifecycleScope.launch {
                                            optionsViewModel.togglePausePreviewAnim()
                                        }
                                        true
                                    }
                                } else {
                                    ViewCompat.replaceAccessibilityAction(
                                        view,
                                        AccessibilityNodeInfoCompat.AccessibilityActionCompat
                                            .ACTION_CLICK,
                                        null,
                                        null,
                                    )
                                }
                            }
                    }
                    launch {
                        optionsViewModel.toastMessage.collect { message ->
                            Snackbar.make(view, message, Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
}
