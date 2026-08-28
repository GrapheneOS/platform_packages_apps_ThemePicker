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
package com.android.customization.picker.color.ui.viewmodel

import android.content.Context
import android.content.theming.ThemeStyle
import android.util.Log
import com.android.customization.model.color.ColorOption
import com.android.customization.model.color.ColorOptionImpl
import com.android.customization.model.color.ColorProviderUtil
import com.android.customization.model.color.ColorProviderUtil.COLOR_SOURCE_PRESET
import com.android.customization.model.color.ColorProviderUtil.hueToColorOption
import com.android.customization.module.logging.ThemesUserEventLogger
import com.android.customization.picker.color.domain.interactor.ColorPickerInteractor
import com.android.customization.picker.color.shared.model.ColorType
import com.android.themepicker.R
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.picker.common.icon.ui.viewmodel.Icon
import com.android.wallpaper.picker.common.text.ui.viewmodel.Text
import com.android.wallpaper.picker.customization.ui.viewmodel.ColorUpdateViewModel
import com.android.wallpaper.picker.customization.ui.viewmodel.FloatingToolbarTabViewModel
import com.android.wallpaper.picker.option.ui.viewmodel.OptionItemViewModel2
import com.android.wallpaper.util.DisplayUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/** Models UI state for a color picker experience. */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class ColorPickerViewModel
@AssistedInject
constructor(
    @ApplicationContext private val context: Context,
    private val colorUpdateViewModel: ColorUpdateViewModel,
    private val interactor: ColorPickerInteractor,
    private val logger: ThemesUserEventLogger,
    private val displayUtils: DisplayUtils,
    baseFlags: BaseFlags,
    @Assisted private val viewModelScope: CoroutineScope,
) {
    private val isColorPickerUpdateEnabled = baseFlags.isColorPickerUpdateEnabled()
    val selectedColorOption = interactor.selectedColorOption
    val selectedColorOptionKey = selectedColorOption.map { it?.getKey() }

    // The overriding color on the color picker landing screen
    private val _overridingColorOption = MutableStateFlow<ColorOption?>(null)
    // The overriding color on the color picker landing screen
    val overridingColorOption = _overridingColorOption.asStateFlow()
    // The color being previewed on the color picker landing screen
    val previewingColorOption =
        combine(overridingColorOption, selectedColorOption) { overriding, selected ->
                overriding ?: selected
            }
            .distinctUntilChanged()

    /**
     * Returns a key to uniquely identify the color option for equivalence. This function only
     * compares source and seed color, and is meant to be used in the color seed & variant picker.
     */
    private fun ColorOption.getKey(): String {
        return "${this.source}::${this.seedColors}"
    }

    /**
     * Returns whether UI color should be updated when the user previews a color option. For a large
     * screen or unfolded display, the picker is displayed with the settings side bar, which does
     * not adapt to color preview, therefore disable UI color preview in the picker.
     *
     * @param context Must be a context that is associated with a display, such as an Activity or a
     *   context created via createDisplayContext(android.view.Display).
     */
    fun isUiColorPreviewEnabled(context: Context) =
        !displayUtils.isLargeScreenOrUnfoldedDisplay(context)

    // Screen, used in updated variant & freeform picker
    enum class Screen {
        LANDING,
        VARIANT_PICKER,
        FREEFORM_PICKER,
    }

    private val _currentScreen = MutableStateFlow(Screen.LANDING)
    val currentScreen = _currentScreen.asStateFlow()

    private fun setScreen(screen: Screen) {
        _currentScreen.value = screen
    }

    fun navigateToLanding() {
        setScreen(Screen.LANDING)
    }

    // Slider values, used in freeform picker
    val selectedHue = interactor.freeformColorHue
    // Hue selected but not yet confirmed by user, this is reset to null if the user cancels
    private val _tempOverridingHue = MutableStateFlow<Float?>(null)
    private val _overridingHue = MutableStateFlow<Float?>(null)
    val overridingHue =
        combine(_overridingHue, _tempOverridingHue) { saved, temp -> temp ?: saved }
            .distinctUntilChanged()
    val hueSliderPosition =
        combine(selectedColorOption, overridingColorOption, selectedHue, overridingHue) {
            selectedColorOption,
            overridingColorOption,
            selectedHue,
            overridingHue ->
            getHueSliderPosition(
                selectedHue = selectedHue,
                overridingHue = overridingHue,
                selectedColorOption = selectedColorOption,
                overridingColorOption = overridingColorOption,
            )
        }
    // The overriding color across screens, including the freeform color screen
    val tempOverridingColorOption =
        combine(overridingColorOption, hueSliderPosition, currentScreen) {
            overridingColorOption,
            hue,
            currentScreen ->
            getCurrentScreenOverridingColorOption(
                currentScreen = currentScreen,
                hue = hue,
                overridingColorOption = overridingColorOption,
            )
        }
    // The color being previewed across screens, including the freeform color screen
    val tempPreviewingColorOption =
        combine(tempOverridingColorOption, selectedColorOption) { overriding, selected ->
                overriding ?: selected
            }
            .distinctUntilChanged()

    fun getPreviewingColorOptionKey(
        selectedColorOption: ColorOption?,
        overridingColorOption: ColorOption?,
    ): String? {
        val previewingColorOption = overridingColorOption ?: selectedColorOption
        return previewingColorOption?.getKey()
    }

    private fun getFreeformColorOptionKey(hue: Float): String {
        return "$COLOR_SOURCE_PRESET::${ColorProviderUtil.hueToColorSeeds(hue)}"
    }

    private fun getCurrentScreenOverridingColorOption(
        currentScreen: Screen,
        hue: Float,
        overridingColorOption: ColorOption?,
    ): ColorOption? {
        return if (currentScreen == Screen.FREEFORM_PICKER) {
            hueToColorOption(
                context = context,
                hue = hue,
                isUsingThemeService = interactor.isUsingThemeService,
                isColorPickerUpdateEnabled = isColorPickerUpdateEnabled,
            )
        } else {
            overridingColorOption
        }
    }

    fun getCurrentScreenPreviewingColorOption(
        currentScreen: Screen,
        selectedHue: Float?,
        overridingHue: Float?,
        selectedColorOption: ColorOption?,
        overridingColorOption: ColorOption?,
    ): ColorOption? {
        return getCurrentScreenOverridingColorOption(
            currentScreen = currentScreen,
            hue =
                getHueSliderPosition(
                    selectedHue = selectedHue,
                    overridingHue = overridingHue,
                    selectedColorOption = selectedColorOption,
                    overridingColorOption = overridingColorOption,
                ),
            overridingColorOption = overridingColorOption,
        ) ?: selectedColorOption
    }

    fun getHueSliderPosition(
        selectedHue: Float?,
        overridingHue: Float?,
        selectedColorOption: ColorOption?,
        overridingColorOption: ColorOption?,
    ): Float {
        return overridingHue
            ?: getInitialHue(selectedHue, selectedColorOption, overridingColorOption)
    }

    private fun getInitialHue(
        selectedHue: Float?,
        selectedColorOption: ColorOption?,
        overridingColorOption: ColorOption?,
    ): Float {
        val previewingColorOption = overridingColorOption ?: selectedColorOption
        val previewingColorOptionKey =
            getPreviewingColorOptionKey(selectedColorOption, overridingColorOption)
        val freeformColorOptionKey = selectedHue?.let { getFreeformColorOptionKey(it) }
        val isFreeformColorSelected = freeformColorOptionKey == previewingColorOptionKey

        val initialHue =
            if (isFreeformColorSelected) {
                selectedHue
            } else {
                val previewingColor = previewingColorOption?.seedColors?.get(0)
                previewingColor?.let { ColorProviderUtil.colorIntToHue(previewingColor).toFloat() }
            }
        return initialHue ?: HUE_INIT_VALUE
    }

    fun navigateToFreeformPicker() {
        val style = previewingStyle.value
        _tempOverridingStyle.value =
            if (styleOptions.contains(style)) style
            else ColorProviderUtil.DEFAULT_FREEFORM_COLOR_STYLE
        setScreen(Screen.FREEFORM_PICKER)
    }

    fun updateHue(hue: Float) {
        _tempOverridingHue.value = hue
    }

    fun cancelFreeformColor() {
        _tempOverridingStyle.value = null
        _tempOverridingHue.value = null
    }

    fun confirmFreeformColor() {
        val hue =
            _tempOverridingHue.value ?: if (selectedHue.value == null) HUE_INIT_VALUE else null
        hue?.let {
            interactor.updateFreeformColor(hue)
            _overridingHue.value = hue
            _tempOverridingHue.value = null
            // Keep style the same when applying freeform color
            var newStyle = _tempOverridingStyle.value
            if (newStyle == ColorProviderUtil.DEFAULT_FREEFORM_COLOR_STYLE) {
                newStyle = null
            }
            _overridingStyle.value = newStyle
            _tempOverridingStyle.value = null
            _overridingColorOption.value =
                hueToColorOption(
                    context = context,
                    hue = it,
                    isUsingThemeService = interactor.isUsingThemeService,
                    isColorPickerUpdateEnabled = isColorPickerUpdateEnabled,
                )
        }
    }

    // Style options, used in variant picker
    val styleOptions = interactor.styleList
    val selectedStyle = interactor.selectedStyle.distinctUntilChanged()
    private val _overridingStyle = MutableStateFlow<Int?>(null)
    // Style selected but not yet confirmed by user, this is reset to null if the user cancels
    private val _tempOverridingStyle = MutableStateFlow<Int?>(null)
    val overridingStyle =
        combine(_overridingStyle, _tempOverridingStyle) { saved, temp -> temp ?: saved }
            .distinctUntilChanged()
    val previewingStyle =
        combine(selectedStyle, overridingStyle, selectedColorOption, overridingColorOption) {
                selectedStyle,
                overridingStyle,
                selectedColor,
                overridingColor ->
                getPreviewingStyle(selectedStyle, overridingStyle, selectedColor, overridingColor)
            }
            .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = null)

    @ThemeStyle.Type
    fun getPreviewingStyle(
        @ThemeStyle.Type selectedStyle: Int?,
        @ThemeStyle.Type overridingStyle: Int?,
        selectedColorOption: ColorOption?,
        overridingColorOption: ColorOption?,
    ): Int? {
        // User selection takes precedence
        return overridingStyle
            // Otherwise, if the there is a different color option selected, use its style
            ?: if (
                overridingColorOption != null &&
                    !overridingColorOption.isEquivalent(selectedColorOption)
            ) {
                overridingColorOption.style
            } else {
                // Otherwise, use the system selected style
                selectedStyle
            }
    }

    fun navigateToVariantPicker() {
        setScreen(Screen.VARIANT_PICKER)
    }

    fun onStyleOptionClick(@ThemeStyle.Type style: Int) {
        _tempOverridingStyle.value = style
    }

    fun confirmStyleOptionSelection() {
        _tempOverridingStyle.value?.let { _overridingStyle.value = it }
        _tempOverridingStyle.value = null
    }

    fun cancelStyleOptionSelection() {
        _tempOverridingStyle.value = null
    }

    fun resetStyleOptionSelection() {
        _overridingStyle.value = null
        _tempOverridingStyle.value = null
    }

    val colorSeedOptions =
        interactor.colorOptions.map { colorOptions ->
            colorOptions.map { colorTypeToOptions ->
                colorTypeToOptions.first to
                    colorTypeToOptions.second.mapIndexed { index, colorOption ->
                        colorOption as ColorOptionImpl
                        ColorOptionViewModel(
                            icon = ColorOptionIconViewModel.fromColorOption(colorOption),
                            key = colorOption.getKey(),
                            onClick = {
                                viewModelScope.launch {
                                    _overridingColorOption.value = colorOption
                                    // Reset overriding style when a new option
                                    // is selected.
                                    resetStyleOptionSelection()
                                }
                            },
                            text =
                                Text.Loaded(colorOption.getContentDescription(context).toString()),
                            enableDrillDown = styleOptions.contains(colorOption.style),
                        )
                    }
            }
        }

    private val _overridingColorOptionIndex = MutableStateFlow<Int>(0)
    val overridingColorOptionIndex = _overridingColorOptionIndex.asStateFlow()

    private val selectedColorTypeTabId = MutableStateFlow<ColorType?>(null)

    /** View-models for each color tab. */
    val colorTypeTabs: Flow<List<FloatingToolbarTabViewModel>> =
        combine(interactor.colorOptions, selectedColorTypeTabId) {
            colorOptions,
            selectedColorTypeIdOrNull ->
            colorOptions.mapIndexedNotNull { index, colorTypeToOptions ->
                val colorType = colorTypeToOptions.first
                if (colorType != ColorType.WALLPAPER_COLOR && colorType != ColorType.PRESET_COLOR) {
                    return@mapIndexedNotNull null
                }
                val isSelected =
                    (selectedColorTypeIdOrNull == null && index == 0) ||
                        selectedColorTypeIdOrNull == colorType

                val name =
                    when (colorType) {
                        ColorType.WALLPAPER_COLOR ->
                            context.resources.getString(R.string.wallpaper_color_tab)
                        ColorType.PRESET_COLOR ->
                            context.resources.getString(R.string.preset_color_tab_2)
                        else -> ""
                    }

                FloatingToolbarTabViewModel(
                    Icon.Resource(
                        res =
                            when (colorType) {
                                ColorType.WALLPAPER_COLOR ->
                                    com.android.wallpaper.R.drawable.ic_baseline_wallpaper_24
                                ColorType.PRESET_COLOR -> R.drawable.ic_colors
                                else -> 0
                            },
                        contentDescription = Text.Loaded(name),
                    ),
                    name,
                    isSelected,
                ) {
                    if (!isSelected) {
                        this.selectedColorTypeTabId.value = colorType
                    }
                }
            }
        }

    /** View-models for each color tab subheader */
    val colorTypeTabSubheader: Flow<String> =
        selectedColorTypeTabId.mapNotNull { selectedColorTypeIdOrNull ->
            when (selectedColorTypeIdOrNull ?: ColorType.WALLPAPER_COLOR) {
                ColorType.WALLPAPER_COLOR ->
                    context.resources.getString(R.string.wallpaper_color_subheader)
                ColorType.PRESET_COLOR ->
                    context.resources.getString(R.string.preset_color_subheader)
                else -> null
            }
        }

    /** The list of all color options mapped by their color type */
    private val allColorOptions:
        Flow<List<Pair<ColorType, List<OptionItemViewModel2<ColorOptionIconViewModel>>>>> =
        interactor.colorOptions.map { colorOptions ->
            colorOptions.map { colorOptionEntry ->
                colorOptionEntry.first to
                    colorOptionEntry.second.mapIndexed { index, colorOption ->
                        colorOption as ColorOptionImpl
                        val isSelectedFlow: StateFlow<Boolean> =
                            combine(overridingColorOption, selectedColorOption) {
                                    overriding,
                                    selected ->
                                    overriding?.isEquivalent(colorOption)
                                        ?: selected?.isEquivalent(colorOption)
                                        ?: false
                                }
                                .stateIn(viewModelScope)
                        val key =
                            "${colorOption.type}::${colorOption.style}::${colorOption.serializedPackages}"
                        OptionItemViewModel2<ColorOptionIconViewModel>(
                            key = MutableStateFlow(key) as StateFlow<String>,
                            payload = ColorOptionIconViewModel.fromColorOption(colorOption),
                            text =
                                Text.Loaded(colorOption.getContentDescription(context).toString()),
                            isTextUserVisible = false,
                            isSelected = isSelectedFlow,
                            onClicked =
                                isSelectedFlow.map { isSelected ->
                                    if (isSelected) {
                                        null
                                    } else {
                                        {
                                            viewModelScope.launch {
                                                _overridingColorOption.value = colorOption
                                                _overridingColorOptionIndex.value = index
                                            }
                                        }
                                    }
                                },
                        )
                    }
            }
        }

    /**
     * This function suspends until onApplyComplete is called to accommodate for configuration
     * change updates, which are applied with a latency.
     */
    val onApply: Flow<(suspend () -> Unit)?> =
        if (isColorPickerUpdateEnabled) {
            combine(
                selectedColorOption,
                overridingColorOption,
                selectedStyle,
                overridingStyle,
                overridingHue,
            ) { selectedColor, overridingColor, selectedStyle, overridingStyle, overridingHue ->
                val colorNeedsUpdate =
                    overridingColor != null && !overridingColor.isEquivalent(selectedColor)
                val styleNeedsUpdate = overridingStyle != null && overridingStyle != selectedStyle
                val colorOption = overridingColor ?: selectedColor
                if ((colorNeedsUpdate || styleNeedsUpdate) && colorOption != null) {
                    val style = overridingStyle ?: colorOption.style
                    {
                        overridingHue?.let { interactor.saveFreeformColor(it) }
                        applyAndWaitForColorUpdate(
                            apply = { interactor.apply(colorOption, style) },
                            onSuccess = {
                                // TODO(b/488057749): consider updating logging for multiple seed
                                //  colors
                                logger.logThemeColorApplied(
                                    colorOption.sourceForLogging,
                                    // TODO(b/473022455): centralize logging in
                                    //  ThemesUserEventLogger
                                    ThemeStyle.toString(style).hashCode(),
                                    colorOption.seedColors[0],
                                )
                            },
                        )
                    }
                } else null
            }
        } else {
            combine(overridingColorOption, selectedColorOption) { previewing, selected ->
                previewing?.let {
                    if (previewing.isEquivalent(selected)) {
                        null
                    } else {
                        {
                            applyAndWaitForColorUpdate(
                                apply = { interactor.apply(it) },
                                onSuccess = {
                                    logger.logThemeColorApplied(
                                        it.sourceForLogging,
                                        it.styleForLogging,
                                        it.seedColors[0],
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

    private suspend fun applyAndWaitForColorUpdate(
        apply: suspend () -> Boolean,
        onSuccess: () -> Unit,
    ) {
        return coroutineScope {
            val waitForColorUpdateJob = launch {
                // Suspend until first color update, or time out after 3 seconds
                try {
                    withTimeout(COLOR_UPDATE_TIMEOUT_MILLIS) {
                        colorUpdateViewModel.systemColorsUpdatedNoReplay.take(1).collect {
                            return@collect
                        }
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.w(TAG, "Timed out waiting for color update", e)
                }
            }
            val success = apply()
            if (success) {
                onSuccess()
                waitForColorUpdateJob.join()
            } else {
                waitForColorUpdateJob.cancel()
            }
        }
    }

    fun resetPreview() {
        _overridingColorOption.value = null
        _overridingStyle.value = null
        _tempOverridingStyle.value = null
        _overridingHue.value = null
        _tempOverridingHue.value = null
        interactor.resetFreeformColor()
    }

    /** The list of all available color options for the selected Color Type. */
    val colorOptions: Flow<List<OptionItemViewModel2<ColorOptionIconViewModel>>> =
        combine(allColorOptions, selectedColorTypeTabId) {
            allColorOptions:
                List<Pair<ColorType, List<OptionItemViewModel2<ColorOptionIconViewModel>>>>,
            selectedColorTypeIdOrNull ->
            val selectedColorTypeId = selectedColorTypeIdOrNull ?: ColorType.WALLPAPER_COLOR
            allColorOptions.find { it.first == selectedColorTypeId }?.second ?: emptyList()
        }

    @ViewModelScoped
    @AssistedFactory
    interface Factory {
        fun create(viewModelScope: CoroutineScope): ColorPickerViewModel
    }

    companion object {
        const val TAG = "ColorPickerViewModel"
        const val COLOR_UPDATE_TIMEOUT_MILLIS = 3000L
        const val HUE_INIT_VALUE = 180f
    }
}
