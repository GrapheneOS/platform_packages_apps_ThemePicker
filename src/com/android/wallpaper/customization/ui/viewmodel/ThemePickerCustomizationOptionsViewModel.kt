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

package com.android.wallpaper.customization.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityManager
import com.android.customization.packtheme.ui.viewmodel.PackThemeViewModel
import com.android.customization.picker.clock.ui.viewmodel.ClockPickerViewModel
import com.android.customization.picker.color.ui.viewmodel.ColorPickerViewModel
import com.android.customization.picker.grid.ui.viewmodel.GridPickerViewModel
import com.android.customization.picker.icon.ui.viewmodel.AppIconPickerViewModel
import com.android.customization.picker.mode.ui.viewmodel.DarkModeViewModel
import com.android.customization.picker.quickaffordance.ui.viewmodel.KeyguardQuickAffordancePickerViewModel2
import com.android.customization.picker.settings.ui.viewmodel.ColorContrastSectionViewModel2
import com.android.themepicker.R
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.customization.domain.interactor.ThemePickerCustomizationOptionsInteractor
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.APP_ICONS
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.COLORS
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.GRID
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerLockCustomizationOption.CLOCK
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerLockCustomizationOption.SHORTCUTS
import com.android.wallpaper.picker.common.preview.ui.viewmodel.WorkspacePreviewScreen
import com.android.wallpaper.picker.customization.ui.view.ApplyButton
import com.android.wallpaper.picker.customization.ui.view.ApplyButton.ApplyButtonState.APPLY_BUTTON_DISABLED
import com.android.wallpaper.picker.customization.ui.view.ApplyButton.ApplyButtonState.APPLY_BUTTON_ENABLED
import com.android.wallpaper.picker.customization.ui.view.ApplyButton.ApplyButtonState.APPLY_BUTTON_IN_PROGRESS
import com.android.wallpaper.picker.customization.ui.viewmodel.CustomizationOptionsData
import com.android.wallpaper.picker.customization.ui.viewmodel.CustomizationOptionsViewModel
import com.android.wallpaper.picker.customization.ui.viewmodel.CustomizationOptionsViewModelFactory
import com.android.wallpaper.picker.customization.ui.viewmodel.DefaultCustomizationOptionsViewModel
import com.android.wallpaper.picker.preview.ui.util.AccessibilityUtil
import com.android.wallpaper.util.ActivityUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ThemePickerCustomizationOptionsViewModel
@AssistedInject
constructor(
    @ApplicationContext private val appContext: Context,
    defaultCustomizationOptionsViewModelFactory: DefaultCustomizationOptionsViewModel.Factory,
    keyguardQuickAffordancePickerViewModel2Factory: KeyguardQuickAffordancePickerViewModel2.Factory,
    colorPickerViewModelFactory: ColorPickerViewModel.Factory,
    clockPickerViewModelFactory: ClockPickerViewModel.Factory,
    gridPickerViewModelFactory: GridPickerViewModel.Factory,
    appIconPickerViewModelFactory: AppIconPickerViewModel.Factory,
    val colorContrastSectionViewModel: ColorContrastSectionViewModel2,
    val darkModeViewModel: DarkModeViewModel,
    val packThemeViewModel: PackThemeViewModel,
    val themePickerCustomizationOptionsInteractor: ThemePickerCustomizationOptionsInteractor,
    @Assisted private val viewModelScope: CoroutineScope,
    @Assisted("destination") initialDeepLinkDestination: String?,
    @Assisted("shortcutSlotId") initialDeepLinkShortcutSlotId: String?,
) : CustomizationOptionsViewModel {

    private val defaultCustomizationOptionsViewModel =
        defaultCustomizationOptionsViewModelFactory.create(
            viewModelScope,
            initialDeepLinkDestination,
            initialDeepLinkShortcutSlotId,
        )

    override val wallpaperCarouselViewModel =
        defaultCustomizationOptionsViewModel.wallpaperCarouselViewModel

    val clockPickerViewModel = clockPickerViewModelFactory.create(viewModelScope = viewModelScope)
    val keyguardQuickAffordancePickerViewModel2 =
        keyguardQuickAffordancePickerViewModel2Factory.create(
            viewModelScope = viewModelScope,
            initialDeepLinkShortcutSlotId = initialDeepLinkShortcutSlotId,
        )
    val colorPickerViewModel2 = colorPickerViewModelFactory.create(viewModelScope = viewModelScope)
    val gridPickerViewModel = gridPickerViewModelFactory.create(viewModelScope = viewModelScope)
    val appIconPickerViewModel =
        appIconPickerViewModelFactory.create(viewModelScope = viewModelScope)

    override val customizationOptionsData: Flow<CustomizationOptionsData> =
        combine(
            gridPickerViewModel.isGridCustomizationAvailable,
            appIconPickerViewModel.isIconStyleAvailable,
            appIconPickerViewModel.isShapeOptionsAvailable,
        ) { isGridCustomizationAvailable, isIconStyleAvailable, isShapeOptionsAvailable ->
            ThemePickerCustomizationOptionsData(
                isGridCustomizationAvailable = isGridCustomizationAvailable,
                isIconStyleAvailable = isIconStyleAvailable,
                isShapeAvailable = isShapeOptionsAvailable,
                isColorCustomizationAvailable = !ActivityUtils.isSUWMode(appContext),
            )
        }

    private var onApplyJob: Job? = null

    override val selectedOption = defaultCustomizationOptionsViewModel.selectedOption

    private val loopCount = MutableSharedFlow<Int>(replay = 1).apply { onStart { emit(0) } }

    private val _isPreviewAnimPlaying = MutableStateFlow(true)
    val isPreviewAnimPlaying = _isPreviewAnimPlaying.asStateFlow()
    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage = _toastMessage.asSharedFlow()
    /** Options that need to show new label after the option entry title */
    val showNewLabelOptions = themePickerCustomizationOptionsInteractor.showNewLabelOptions

    fun setHasVisitedPackTheme() {
        themePickerCustomizationOptionsInteractor.setHasVisitedPackTheme()
    }

    /**
     * Continues the preview loop animation for an additional loop from when this function is
     * called, without cancelling the previous animation.
     */
    suspend fun restartPreviewLoopAnim() {
        loopCount.emit(0)
    }

    /** Pauses or plays the preview loop animation, depending on the current state */
    suspend fun togglePausePreviewAnim() {
        val isPlaying = _isPreviewAnimPlaying.value
        val updatedIsPlaying = !isPlaying
        _isPreviewAnimPlaying.value = updatedIsPlaying
        val animState =
            if (updatedIsPlaying) {
                appContext.resources.getString(R.string.anim_playing)
            } else {
                appContext.resources.getString(R.string.anim_paused)
            }
        val toastMessage =
            appContext.resources.getString(R.string.color_picker_preview_anim_toast, animState)
        _toastMessage.emit(toastMessage)
    }

    /**
     * In the color picker, each preview shows for [PREVIEW_LOOP_DURATION] before looping to the
     * next one, and stops after looping through all screens for [MAX_PREVIEW_LOOP_COUNT].
     * Otherwise, only the Launcher workspace is shown. The animation can be prolonged using
     * [restartPreviewLoopAnim] and paused using [togglePausePreviewAnim]
     */
    val workspacePreviewScreen = selectedOption.flatMapLatest {
        if (it == COLORS) {
            var loopPreviews: Job? = null
            var incrementLoopCount: Job? = null
            var loopIdx = 0
            var resumeIdx = 0
            var remainingDuration = PREVIEW_LOOP_DURATION
            var skipIncrementOnResume = false
            var startTime: Long? = null
            combine(loopCount, _isPreviewAnimPlaying, ::Pair).transformLatest { (count, isPlaying)
                ->
                val screenList = WorkspacePreviewScreen.entries
                // Loop count or play status was updated, cancel increment job that was started
                // previously
                val isIncrementLoopCountActive = incrementLoopCount?.isActive == true
                if (isIncrementLoopCountActive) {
                    incrementLoopCount.cancel()
                }
                if (isPlaying) {
                    // Complete the previous loop animation before the new iteration
                    loopPreviews?.join()
                    if (count < MAX_PREVIEW_LOOP_COUNT) {
                        loopPreviews = viewModelScope.launch {
                            for (i in resumeIdx..<screenList.size) {
                                loopIdx = i
                                startTime = System.currentTimeMillis()
                                emit(screenList[i])
                                delay(remainingDuration)
                                remainingDuration = PREVIEW_LOOP_DURATION
                            }
                            resumeIdx = 0
                        }
                        if (skipIncrementOnResume) {
                            // Loop animation one more time
                            restartPreviewLoopAnim()
                        } else {
                            incrementLoopCount = viewModelScope.launch {
                                loopPreviews.join()
                                loopCount.emit(count + 1)
                            }
                        }
                    } else {
                        loopIdx = 0
                        resumeIdx = 0
                        startTime = null
                        emit(WorkspacePreviewScreen.LAUNCHER)
                        remainingDuration = PREVIEW_LOOP_DURATION
                    }
                    skipIncrementOnResume = false
                } else {
                    loopPreviews?.cancel()
                    if (startTime != null) {
                        resumeIdx = loopIdx
                        remainingDuration =
                            PREVIEW_LOOP_DURATION -
                                (System.currentTimeMillis() - startTime!!).milliseconds
                        startTime = null
                    }
                    skipIncrementOnResume = !isIncrementLoopCountActive
                }
            }
        } else {
            flowOf(WorkspacePreviewScreen.LAUNCHER)
        }
    }

    override val discardChangesDialogViewModel =
        defaultCustomizationOptionsViewModel.discardChangesDialogViewModel

    override fun handleBackPressed(): Boolean {
        // Note we need to check isApplyInProgress since applyButtonState is a state flow that the
        // downstream value is calculated asynchronously and may not be up to date.
        if (applyButtonState.value == APPLY_BUTTON_ENABLED && !isApplyInProgress.value) {
            defaultCustomizationOptionsViewModel.showDiscardChangesDialogViewModel(
                // Hide the picker's clock when we start the transition back to the primary screen.
                onDiscard = { clockPickerViewModel.setShowPickerClockControllerView(false) }
            )
            return true
        }
        // Hide the picker's clock when we start the transition back to the primary screen.
        clockPickerViewModel.setShowPickerClockControllerView(false)
        return defaultCustomizationOptionsViewModel.handleBackPressed()
    }

    override fun resetPreview() {
        defaultCustomizationOptionsViewModel.resetPreview()

        keyguardQuickAffordancePickerViewModel2.resetPreview()
        gridPickerViewModel.resetPreview()
        appIconPickerViewModel.resetPreview()
        clockPickerViewModel.resetPreview()
        // resetPreview happens when transition back to the primary screen ends. Show the keyguard
        // preview renderer's smartspace and the clock.
        clockPickerViewModel.setShowKeyguardPreviewRendererSmartspace(true)
        colorPickerViewModel2.resetPreview()
        darkModeViewModel.resetPreview()
    }

    override fun onTransitionToSecondaryScreenComplete() {
        defaultCustomizationOptionsViewModel.onTransitionToSecondaryScreenComplete()
        if (selectedOption.value == CLOCK) {
            // Show the picker's clock when we complete the transition to land on the secondary
            // clock customization screen.
            clockPickerViewModel.setShowPickerClockControllerView(true)
        }
    }

    override fun refetchThemeInfo() {
        if (BaseFlags.get(appContext).isPackThemeEnabled()) {
            packThemeViewModel.refetchPackTheme()
        }
    }

    val onCustomizeClockClicked: Flow<(() -> Unit)?> = selectedOption.map {
        if (it == null) {
            {
                themePickerCustomizationOptionsInteractor.setHasVisitedClock()
                defaultCustomizationOptionsViewModel.selectOption(CLOCK)
                // When we are about to transition to the clock customization screen, hide the
                // keyguard preview renderer's smartspace as well as the clock. Because, we will
                // show the picker's clock controller view clock when the transition ends.
                // Please also see clockPickerViewModel.setShowPickerClockControllerView().
                clockPickerViewModel.setShowKeyguardPreviewRendererSmartspace(false)
            }
        } else {
            null
        }
    }

    val onCustomizeShortcutClicked: Flow<(() -> Unit)?> = selectedOption.map {
        if (it == null) {
            { defaultCustomizationOptionsViewModel.selectOption(SHORTCUTS) }
        } else {
            null
        }
    }

    val onCustomizeColorsClicked: Flow<(() -> Unit)?> = selectedOption.map {
        if (it == null) {
            {
                themePickerCustomizationOptionsInteractor.setHasVisitedColors()
                defaultCustomizationOptionsViewModel.selectOption(COLORS)
            }
        } else {
            null
        }
    }

    val onCustomizeIconsClicked: Flow<(() -> Unit)?> = selectedOption.map {
        if (it == null) {
            {
                themePickerCustomizationOptionsInteractor.setHasVisitedIcons()
                defaultCustomizationOptionsViewModel.selectOption(APP_ICONS)
            }
        } else {
            null
        }
    }

    val onCustomizeShapeGridClicked: Flow<(() -> Unit)?> = selectedOption.map {
        if (it == null) {
            { defaultCustomizationOptionsViewModel.selectOption(GRID) }
        } else {
            null
        }
    }
    private val isApplyInProgress: MutableStateFlow<Boolean> = MutableStateFlow(false)
    @OptIn(ExperimentalCoroutinesApi::class)
    val onApplyButtonClicked: Flow<((onComplete: () -> Unit) -> Unit)?> =
        selectedOption
            .flatMapLatest {
                when (it) {
                    CLOCK -> clockPickerViewModel.onApply
                    SHORTCUTS -> keyguardQuickAffordancePickerViewModel2.onApply
                    GRID -> gridPickerViewModel.onApply
                    APP_ICONS -> appIconPickerViewModel.iconStyleAndShapeOnApply
                    COLORS ->
                        combine(colorPickerViewModel2.onApply, darkModeViewModel.onApply) {
                            colorOnApply,
                            darkModeOnApply ->
                            if (colorOnApply == null && darkModeOnApply == null) {
                                null
                            } else {
                                {
                                    colorOnApply?.invoke()
                                    darkModeOnApply?.invoke()
                                }
                            }
                        }
                    else -> flow { emit(null) }
                }
            }
            .map { onApply ->
                if (onApply != null) {
                    fun(onComplete: () -> Unit) {
                        // Prevent double apply
                        if (onApplyJob?.isActive != true) {
                            onApplyJob = viewModelScope.launch {
                                isApplyInProgress.value = true
                                onApply()
                                onComplete()
                                isApplyInProgress.value = false
                                onApplyJob = null
                            }
                        }
                    }
                } else {
                    null
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val applyButtonState: StateFlow<ApplyButton.ApplyButtonState> =
        combine(isApplyInProgress, onApplyButtonClicked) { isApplyInProgress, onApplyButtonClicked
                ->
                if (isApplyInProgress) {
                    APPLY_BUTTON_IN_PROGRESS
                } else if (onApplyButtonClicked == null) {
                    APPLY_BUTTON_DISABLED
                } else {
                    APPLY_BUTTON_ENABLED
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), APPLY_BUTTON_DISABLED)

    val isApplyButtonVisible: Flow<Boolean> = selectedOption.map { it != null }

    fun isAccessibilityEnabled(context: Context): Boolean {
        return AccessibilityUtil.isAccessibilityEnabled(
            context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        )
    }

    val shouldShowToolbar =
        combine(selectedOption, colorPickerViewModel2.currentScreen) {
                selectedOption,
                colorPickerScreen ->
                val isInDrillDown =
                    selectedOption == COLORS &&
                        (colorPickerScreen == ColorPickerViewModel.Screen.VARIANT_PICKER ||
                            colorPickerScreen == ColorPickerViewModel.Screen.FREEFORM_PICKER)
                !isInDrillDown
            }
            .distinctUntilChanged()

    override fun onKeyguardQuickAffordanceActivityResult(intent: Intent?) {
        keyguardQuickAffordancePickerViewModel2.onActivityResult(intent)
    }

    @ViewModelScoped
    @AssistedFactory
    interface Factory : CustomizationOptionsViewModelFactory {
        override fun create(
            viewModelScope: CoroutineScope,
            @Assisted("destination") initialDeepLinkDestination: String?,
            @Assisted("shortcutSlotId") initialDeepLinkShortcutSlotId: String?,
        ): ThemePickerCustomizationOptionsViewModel
    }

    companion object {
        val PREVIEW_LOOP_DURATION = 3000.milliseconds
        const val MAX_PREVIEW_LOOP_COUNT = 1
    }
}
