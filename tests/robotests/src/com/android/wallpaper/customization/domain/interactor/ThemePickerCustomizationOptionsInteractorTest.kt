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

package com.android.wallpaper.customization.domain.interactor

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SmallTest
import com.android.customization.testing.TestDefaultCustomizationPreferences
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.customization.data.repository.ThemePickerCustomizationOptionsRepository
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
class ThemePickerCustomizationOptionsInteractorTest {

    @get:Rule var hiltRule = HiltAndroidRule(this)

    private lateinit var context: Context
    private lateinit var preferences: TestDefaultCustomizationPreferences
    private lateinit var flags: BaseFlags
    private lateinit var repository: ThemePickerCustomizationOptionsRepository
    private lateinit var underTest: ThemePickerCustomizationOptionsInteractor

    @Before
    fun setUp() {
        hiltRule.inject()
        context = ApplicationProvider.getApplicationContext()
        preferences = TestDefaultCustomizationPreferences()
        flags =
            object : BaseFlags() {
                override fun isAiClocksEnabled(context: Context): Boolean = true
            }
        repository =
            ThemePickerCustomizationOptionsRepository(
                appContext = context,
                flags = flags,
                preferences = preferences,
            )
        underTest = ThemePickerCustomizationOptionsInteractor(repository = repository)
    }

    @Test
    fun showNewLabelOptions_exposesRepositoryFlow() = runTest {
        val showNewLabelOptions = collectLastValue(underTest.showNewLabelOptions)

        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)
    }

    @Test
    fun setHasVisitedPackTheme_updatesShowNewLabelOptionsAndPreference() = runTest {
        val showNewLabelOptions = collectLastValue(underTest.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)

        underTest.setHasVisitedPackTheme()

        assertThat(showNewLabelOptions()).containsExactly(CLOCK, COLORS, APP_ICONS)
        assertThat(preferences.getPackThemeNewLabelVersion()).isEqualTo(PACK_THEME_VERSION)
    }

    @Test
    fun setHasVisitedClock_updatesShowNewLabelOptionsAndPreference() = runTest {
        val showNewLabelOptions = collectLastValue(underTest.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)

        underTest.setHasVisitedClock()

        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, COLORS, APP_ICONS)
        assertThat(preferences.getClockNewLabelVersion()).isEqualTo(CLOCK_VERSION)
    }

    @Test
    fun setHasVisitedColors_updatesShowNewLabelOptionsAndPreference() = runTest {
        val showNewLabelOptions = collectLastValue(underTest.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)

        underTest.setHasVisitedColors()

        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, APP_ICONS)
        assertThat(preferences.getColorsNewLabelVersion()).isEqualTo(COLORS_VERSION)
    }

    @Test
    fun setHasVisitedIcons_updatesShowNewLabelOptionsAndPreference() = runTest {
        val showNewLabelOptions = collectLastValue(underTest.showNewLabelOptions)
        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS, APP_ICONS)

        underTest.setHasVisitedIcons()

        assertThat(showNewLabelOptions()).containsExactly(PACK_THEME, CLOCK, COLORS)
        assertThat(preferences.getIconsNewLabelVersion()).isEqualTo(ICONS_VERSION)
    }
}
