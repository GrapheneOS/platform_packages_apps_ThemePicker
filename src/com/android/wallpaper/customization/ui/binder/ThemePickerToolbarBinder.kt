/*
 * Copyright (C) 2024 The Android Open Source Project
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

package com.android.wallpaper.customization.ui.binder

import android.text.TextUtils
import android.widget.TextView
import android.widget.Toolbar
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.animation.Animator
import androidx.core.animation.ValueAnimator
import androidx.core.graphics.ColorUtils
import androidx.core.view.doOnLayout
import androidx.core.view.isInvisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.android.themepicker.R as ThemePickerR
import com.android.wallpaper.R
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.APP_ICONS
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.COLORS
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.GRID
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerLockCustomizationOption.CLOCK
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerLockCustomizationOption.SHORTCUTS
import com.android.wallpaper.customization.ui.viewmodel.ThemePickerCustomizationOptionsViewModel
import com.android.wallpaper.picker.customization.ui.binder.ColorUpdateBinder
import com.android.wallpaper.picker.customization.ui.binder.DefaultToolbarBinder
import com.android.wallpaper.picker.customization.ui.binder.ToolbarBinder
import com.android.wallpaper.picker.customization.ui.view.ApplyButton
import com.android.wallpaper.picker.customization.ui.view.ApplyButton.ApplyButtonState.APPLY_BUTTON_DISABLED
import com.android.wallpaper.picker.customization.ui.view.ApplyButton.ApplyButtonState.APPLY_BUTTON_ENABLED
import com.android.wallpaper.picker.customization.ui.view.ApplyButton.ApplyButtonState.APPLY_BUTTON_IN_PROGRESS
import com.android.wallpaper.picker.customization.ui.viewmodel.ColorUpdateViewModel
import com.android.wallpaper.picker.customization.ui.viewmodel.CustomizationOptionsViewModel
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

@Singleton
class ThemePickerToolbarBinder
@Inject
constructor(
    private val defaultToolbarBinder: DefaultToolbarBinder,
    private val baseFlags: BaseFlags,
) : ToolbarBinder {

    override fun bind(
        toolbarContainer: ConstraintLayout,
        viewModel: CustomizationOptionsViewModel,
        colorUpdateViewModel: ColorUpdateViewModel,
        lifecycleOwner: LifecycleOwner,
        onNavBack: () -> Unit,
    ) {
        val toolbarHeightMutable: MutableStateFlow<Int?> = MutableStateFlow(null)
        val toolbarHeight: Flow<Int> = toolbarHeightMutable.asStateFlow().filterNotNull()

        defaultToolbarBinder.bind(
            toolbarContainer,
            viewModel,
            colorUpdateViewModel,
            lifecycleOwner,
            onNavBack,
        )

        val toolbar: Toolbar = toolbarContainer.requireViewById(R.id.toolbar)
        val applyButton: ApplyButton = toolbarContainer.requireViewById(R.id.apply_button)

        if (viewModel !is ThemePickerCustomizationOptionsViewModel) {
            throw IllegalArgumentException(
                "viewModel $viewModel is not a ThemePickerCustomizationOptionsViewModel."
            )
        }

        ColorUpdateBinder.bind(
            setColor = { color -> applyButton.setApplyButtonBackgroundColor(color) },
            color = colorUpdateViewModel.colorPrimary,
            shouldAnimate = { true },
            lifecycleOwner = lifecycleOwner,
        )

        ColorUpdateBinder.bind(
            setColor = { color ->
                applyButton.setApplyButtonTextColor(color)
                applyButton.setIndicatorColor(color)
            },
            color =
                combine(
                    viewModel.applyButtonState,
                    colorUpdateViewModel.colorOnPrimary,
                    colorUpdateViewModel.colorOnSurface,
                ) { state, onPrimary, onSurface ->
                    when (state) {
                        APPLY_BUTTON_ENABLED -> onPrimary
                        APPLY_BUTTON_DISABLED ->
                            ColorUtils.setAlphaComponent(onSurface, 97) // 97 for 38% transparent
                        APPLY_BUTTON_IN_PROGRESS -> onPrimary
                    }
                },
            shouldAnimate = { false },
            lifecycleOwner = lifecycleOwner,
        )

        toolbarContainer.doOnLayout {
            if (toolbarContainer.height > 0) {
                toolbarHeightMutable.value = toolbarContainer.height
            }
        }

        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.onApplyButtonClicked.collect { onApplyButtonClicked ->
                        applyButton.setOnClickListener { onApplyButtonClicked?.invoke(onNavBack) }
                    }
                }

                launch { viewModel.isApplyButtonVisible.collect { applyButton.isInvisible = !it } }

                launch {
                    viewModel.applyButtonState.collect { applyButton.setApplyButtonState(it) }
                }

                launch {
                    viewModel.selectedOption.collect {
                        val stringResId =
                            when (it) {
                                COLORS -> ThemePickerR.string.system_colors_title
                                GRID -> ThemePickerR.string.grid_layout
                                CLOCK -> ThemePickerR.string.clock_title
                                SHORTCUTS ->
                                    ThemePickerR.string.keyguard_quick_affordance_section_title
                                APP_ICONS -> ThemePickerR.string.app_icons_title
                                else -> R.string.app_name
                            }
                        toolbar.title = toolbar.resources.getString(stringResId)
                        for (i in 0 until toolbar.childCount) {
                            val child = toolbar.getChildAt(i)
                            if (child is TextView && child.text == toolbar.title) {
                                child.isAccessibilityHeading = true
                                child.ellipsize = TextUtils.TruncateAt.MARQUEE
                                child.marqueeRepeatLimit = -1
                                child.isSelected = true
                                break
                            }
                        }
                    }
                }

                if (baseFlags.isColorPickerUpdateEnabled()) {
                    launch {
                        var valueAnimator: ValueAnimator? = null
                        combine(toolbarHeight, viewModel.shouldShowToolbar) {
                                toolbarHeight,
                                shouldShowToolbar ->
                                toolbarHeight to shouldShowToolbar
                            }
                            .collect { (toolbarHeight, shouldShowToolbar) ->
                                val initialHeight = toolbarContainer.height
                                val targetHeight = if (shouldShowToolbar) toolbarHeight else 0
                                valueAnimator?.cancel()
                                val setFinalHeight = {
                                    if (shouldShowToolbar) {
                                        toolbarContainer.layoutParams.height = toolbarHeight
                                    } else {
                                        toolbarContainer.layoutParams.height = 0
                                    }
                                }

                                if (initialHeight != targetHeight) {
                                    valueAnimator =
                                        ValueAnimator.ofInt(initialHeight, targetHeight).apply {
                                            addUpdateListener { animation ->
                                                toolbarContainer.layoutParams.height =
                                                    (animation as ValueAnimator).animatedValue
                                                        as Int
                                            }
                                            addListener(
                                                object : Animator.AnimatorListener {
                                                    override fun onAnimationStart(
                                                        animation: Animator
                                                    ) {}

                                                    override fun onAnimationEnd(
                                                        animation: Animator
                                                    ) {
                                                        setFinalHeight()
                                                    }

                                                    override fun onAnimationCancel(
                                                        animation: Animator
                                                    ) {
                                                        setFinalHeight()
                                                    }

                                                    override fun onAnimationRepeat(
                                                        animation: Animator
                                                    ) {}
                                                }
                                            )
                                            duration = ANIMATION_DURATION
                                            start()
                                        }
                                }
                            }
                    }
                }
            }
        }
    }

    companion object {
        private const val ANIMATION_DURATION = 200L
    }
}
