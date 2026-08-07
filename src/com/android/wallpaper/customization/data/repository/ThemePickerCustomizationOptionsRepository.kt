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

package com.android.wallpaper.customization.data.repository

import android.content.Context
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.APP_ICONS
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.COLORS
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.PACK_THEME
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerLockCustomizationOption.CLOCK
import com.android.wallpaper.module.WallpaperPreferences
import com.android.wallpaper.picker.customization.ui.util.CustomizationOptionUtil.CustomizationOption
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class ThemePickerCustomizationOptionsRepository
@Inject
constructor(
    @ApplicationContext appContext: Context,
    flags: BaseFlags,
    private val preferences: WallpaperPreferences,
) {

    private val _showNewLabelOptions: MutableStateFlow<Set<CustomizationOption>> =
        MutableStateFlow(
            buildSet {
                if (preferences.getPackThemeNewLabelVersion() < PACK_THEME_VERSION) {
                    add(PACK_THEME)
                }
                if (
                    preferences.getClockNewLabelVersion() < CLOCK_VERSION &&
                        flags.isAiClocksEnabled(appContext)
                ) {
                    add(CLOCK)
                }
                if (preferences.getColorsNewLabelVersion() < COLORS_VERSION) {
                    add(COLORS)
                }
                if (preferences.getIconsNewLabelVersion() < ICONS_VERSION) {
                    add(APP_ICONS)
                }
            }
        )

    /** Options that need to show new label after the option entry title */
    val showNewLabelOptions = _showNewLabelOptions.asStateFlow()

    fun setHasVisitedPackTheme() {
        _showNewLabelOptions.update { it.toMutableSet().apply { remove(PACK_THEME) } }
        preferences.setPackThemeNewLabelVersion(PACK_THEME_VERSION)
    }

    fun setHasVisitedClock() {
        _showNewLabelOptions.update { it.toMutableSet().apply { remove(CLOCK) } }
        preferences.setClockNewLabelVersion(CLOCK_VERSION)
    }

    fun setHasVisitedColors() {
        _showNewLabelOptions.update { it.toMutableSet().apply { remove(COLORS) } }
        preferences.setColorsNewLabelVersion(COLORS_VERSION)
    }

    fun setHasVisitedIcons() {
        _showNewLabelOptions.update { it.toMutableSet().apply { remove(APP_ICONS) } }
        preferences.setIconsNewLabelVersion(ICONS_VERSION)
    }

    companion object {
        /** Bump the version number by 1 if we want to show the new label for a specific option. */
        const val PACK_THEME_VERSION = 1
        const val CLOCK_VERSION = 1
        const val COLORS_VERSION = 1
        const val ICONS_VERSION = 1
    }
}
