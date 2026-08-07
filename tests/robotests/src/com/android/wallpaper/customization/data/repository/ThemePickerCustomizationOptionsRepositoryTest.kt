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
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SmallTest
import com.android.customization.testing.TestDefaultCustomizationPreferences
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.customization.data.repository.ThemePickerCustomizationOptionsRepository.Companion.CLOCK_VERSION
import com.android.wallpaper.customization.data.repository.ThemePickerCustomizationOptionsRepository.Companion.COLORS_VERSION
import com.android.wallpaper.customization.data.repository.ThemePickerCustomizationOptionsRepository.Companion.ICONS_VERSION
import com.android.wallpaper.customization.data.repository.ThemePickerCustomizationOptionsRepository.Companion.PACK_THEME_VERSION
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.APP_ICONS
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.COLORS
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerHomeCustomizationOption.PACK_THEME
import com.android.wallpaper.customization.ui.util.ThemePickerCustomizationOptionUtil.ThemePickerLockCustomizationOption.CLOCK
import com.android.wallpaper.testing.collectLastValue
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@HiltAndroidTest
@SmallTest
@RunWith(RobolectricTestRunner::class)
class ThemePickerCustomizationOptionsRepositoryTest {

    @get:Rule var hiltRule = HiltAndroidRule(this)

    private lateinit var context: Context
    private lateinit var preferences: TestDefaultCustomizationPreferences
    private lateinit var flags: TestBaseFlags

    private class TestBaseFlags(var aiClocksEnabled: Boolean = true) : BaseFlags() {
        override fun isAiClocksEnabled(context: Context): Boolean = aiClocksEnabled
    }

    @Before
    fun setUp() {
        hiltRule.inject()
        context = ApplicationProvider.getApplicationContext()
        preferences = TestDefaultCustomizationPreferences()
        flags = TestBaseFlags(aiClocksEnabled = true)
    }

    @Test
    fun init_allVersionsZero_aiClocksEnabled_showsAllNewLabels() = runTest {
        val repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )

        val showNewLabelOptions = collectLastValue(repository.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)
    }

    @Test
    fun init_aiClocksDisabled_doesNotShowClockNewLabel() = runTest {
        flags.aiClocksEnabled = false
        val repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )

        val showNewLabelOptions = collectLastValue(repository.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, COLORS, APP_ICONS)
    }

    @Test
    fun init_allVersionsCurrent_showsNoNewLabels() = runTest {
        preferences.setPackThemeNewLabelVersion(PACK_THEME_VERSION)
        preferences.setClockNewLabelVersion(CLOCK_VERSION)
        preferences.setColorsNewLabelVersion(COLORS_VERSION)
        preferences.setIconsNewLabelVersion(ICONS_VERSION)

        val repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )

        val showNewLabelOptions = collectLastValue(repository.showNewLabelOptions)
        assertThat(showNewLabelOptions()).isEmpty()
    }

    @Test
    fun init_partialVersionsCurrent_showsOnlyOutdatedNewLabels() = runTest {
        preferences.setPackThemeNewLabelVersion(PACK_THEME_VERSION)
        preferences.setIconsNewLabelVersion(ICONS_VERSION)

        val repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )

        val showNewLabelOptions = collectLastValue(repository.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(CLOCK, COLORS)
    }

    @Test
    fun setHasVisitedPackTheme_removesPackThemeAndUpdatesPreference() = runTest {
        val repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )
        val showNewLabelOptions = collectLastValue(repository.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)

        repository.setHasVisitedPackTheme()

        assertThat(showNewLabelOptions()).containsExactly(CLOCK, COLORS, APP_ICONS)
        assertThat(preferences.getPackThemeNewLabelVersion()).isEqualTo(PACK_THEME_VERSION)
        assertThat(preferences.getClockNewLabelVersion()).isEqualTo(0)
        assertThat(preferences.getColorsNewLabelVersion()).isEqualTo(0)
        assertThat(preferences.getIconsNewLabelVersion()).isEqualTo(0)
    }

    @Test
    fun setHasVisitedClock_removesClockAndUpdatesPreference() = runTest {
        val repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )
        val showNewLabelOptions = collectLastValue(repository.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)

        repository.setHasVisitedClock()

        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, COLORS, APP_ICONS)
        assertThat(preferences.getClockNewLabelVersion()).isEqualTo(CLOCK_VERSION)
        assertThat(preferences.getPackThemeNewLabelVersion()).isEqualTo(0)
        assertThat(preferences.getColorsNewLabelVersion()).isEqualTo(0)
        assertThat(preferences.getIconsNewLabelVersion()).isEqualTo(0)
    }

    @Test
    fun setHasVisitedColors_removesColorsAndUpdatesPreference() = runTest {
        val repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )
        val showNewLabelOptions = collectLastValue(repository.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)

        repository.setHasVisitedColors()

        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, APP_ICONS)
        assertThat(preferences.getColorsNewLabelVersion()).isEqualTo(COLORS_VERSION)
        assertThat(preferences.getPackThemeNewLabelVersion()).isEqualTo(0)
        assertThat(preferences.getClockNewLabelVersion()).isEqualTo(0)
        assertThat(preferences.getIconsNewLabelVersion()).isEqualTo(0)
    }

    @Test
    fun setHasVisitedIcons_removesIconsAndUpdatesPreference() = runTest {
        val repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )
        val showNewLabelOptions = collectLastValue(repository.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)

        repository.setHasVisitedIcons()

        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS)
        assertThat(preferences.getIconsNewLabelVersion()).isEqualTo(ICONS_VERSION)
        assertThat(preferences.getPackThemeNewLabelVersion()).isEqualTo(0)
        assertThat(preferences.getClockNewLabelVersion()).isEqualTo(0)
        assertThat(preferences.getColorsNewLabelVersion()).isEqualTo(0)
    }

    @Test
    fun setHasVisitedAll_leavesEmptySetAndUpdatesAllPreferences() = runTest {
        val repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )
        val showNewLabelOptions = collectLastValue(repository.showNewLabelOptions)

        repository.setHasVisitedPackTheme()
        repository.setHasVisitedClock()
        repository.setHasVisitedColors()
        repository.setHasVisitedIcons()

        assertThat(showNewLabelOptions()).isEmpty()
        assertThat(preferences.getPackThemeNewLabelVersion()).isEqualTo(PACK_THEME_VERSION)
        assertThat(preferences.getClockNewLabelVersion()).isEqualTo(CLOCK_VERSION)
        assertThat(preferences.getColorsNewLabelVersion()).isEqualTo(COLORS_VERSION)
        assertThat(preferences.getIconsNewLabelVersion()).isEqualTo(ICONS_VERSION)
    }
}
