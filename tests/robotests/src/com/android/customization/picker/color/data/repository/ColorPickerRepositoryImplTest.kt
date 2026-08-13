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

package com.android.customization.picker.color.data.repository

import android.Manifest.permission
import android.app.ThemeManager
import android.app.WallpaperColors
import android.content.Context
import android.content.theming.ThemeSettings
import android.content.theming.ThemeStyle
import android.graphics.Color
import android.platform.test.annotations.EnableFlags
import android.platform.test.flag.junit.SetFlagsRule
import android.server.Flags.FLAG_ENABLE_THEME_SERVICE
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SmallTest
import androidx.test.platform.app.InstrumentationRegistry
import com.android.customization.model.FakeResourcesApkProvider
import com.android.customization.model.ResourceConstants.COLOR_BUNDLES_ARRAY_NAME
import com.android.customization.model.ResourceConstants.COLOR_BUNDLES_HARDWARE_ARRAY_NAME
import com.android.customization.model.color.ColorCustomizationManager
import com.android.customization.model.color.ColorOptionImpl
import com.android.customization.model.color.ColorProvider
import com.android.customization.model.color.ColorProviderUtil
import com.android.customization.picker.color.shared.model.ColorType
import com.android.customization.testing.TestDefaultCustomizationPreferences
import com.android.wallpaper.Flags.FLAG_COLOR_PICKER_UPDATE_FLAG
import com.android.wallpaper.config.BaseFlags
import com.android.wallpaper.testing.FakeWallpaperClient
import com.android.wallpaper.testing.collectLastValue
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.concurrent.Executor
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner

@HiltAndroidTest
@SmallTest
@RunWith(RobolectricTestRunner::class)
@EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG, FLAG_ENABLE_THEME_SERVICE)
class ColorPickerRepositoryImplTest {
    @get:Rule var hiltRule = HiltAndroidRule(this)
    @get:Rule val setFlagsRule = SetFlagsRule()

    private lateinit var resourcesApkProvider: FakeResourcesApkProvider
    @Mock private lateinit var colorManager: ColorCustomizationManager
    @Mock private lateinit var themeManager: ThemeManager

    private lateinit var context: Context
    private lateinit var colorProvider: ColorProvider
    private lateinit var wallpaperClient: FakeWallpaperClient
    private lateinit var wallpaperPreferences: TestDefaultCustomizationPreferences
    private lateinit var testScope: TestScope
    private lateinit var testDispatcher: TestDispatcher
    @Inject lateinit var baseFlags: BaseFlags

    private lateinit var underTest: ColorPickerRepositoryImpl

    @Before
    fun setUp() {
        hiltRule.inject()
        MockitoAnnotations.initMocks(this)

        context = InstrumentationRegistry.getInstrumentation().targetContext
        resourcesApkProvider = FakeResourcesApkProvider()
        colorProvider =
            ColorProvider(
                context = context,
                resourcesApkProvider = resourcesApkProvider,
                monetEnabled = true,
            )
        org.robolectric.Shadows.shadowOf(
                ApplicationProvider.getApplicationContext<android.app.Application>()
            )
            .grantPermissions(permission.UPDATE_THEME_SETTINGS)

        wallpaperClient = FakeWallpaperClient()
        wallpaperPreferences = TestDefaultCustomizationPreferences()
        testDispatcher = StandardTestDispatcher()
        testScope = TestScope(testDispatcher)

        underTest =
            ColorPickerRepositoryImpl(
                appContext = context,
                scope = testScope.backgroundScope,
                backgroundDispatcher = testDispatcher,
                colorManager = colorManager,
                themeManager = themeManager,
                wallpaperPreferences = wallpaperPreferences,
                client = wallpaperClient,
                baseFlags = baseFlags,
                colorProvider = colorProvider,
            )
    }

    @Test
    fun apply_usesThemeService() = testScope.runTest {
        val themeSettingsCaptor = argumentCaptor<ThemeSettings>()
        whenever(themeManager.updateThemeSettings(themeSettingsCaptor.capture())).thenReturn(true)

        val colorOption =
            ColorOptionImpl.buildSimplifiedSeedOption(
                title = "Test",
                source = ColorProviderUtil.COLOR_SOURCE_HOME,
                seedColors = listOf(Color.RED),
                defaultStyle = ThemeStyle.VIBRANT,
                type = ColorType.WALLPAPER_COLOR,
            )

        val result = underTest.apply(colorOption)

        assertThat(result).isTrue()
        val appliedSettings = themeSettingsCaptor.firstValue
        assertThat(appliedSettings.isWallpaperSeed).isEqualTo(true)
        assertThat(appliedSettings.themeStyle()).isEqualTo(ThemeStyle.VIBRANT)
        assertThat(appliedSettings.seedColors()[0].toArgb()).isEqualTo(Color.RED)
    }

    @Test
    fun applyWithStyle_usesThemeService() = testScope.runTest {
        val themeSettingsCaptor = argumentCaptor<ThemeSettings>()
        whenever(themeManager.updateThemeSettings(themeSettingsCaptor.capture())).thenReturn(true)

        val colorOption =
            ColorOptionImpl.buildSimplifiedSeedOption(
                title = "Test",
                source = ColorProviderUtil.COLOR_SOURCE_HOME,
                seedColors = listOf(Color.RED),
                defaultStyle = ThemeStyle.VIBRANT,
                type = ColorType.WALLPAPER_COLOR,
            )

        val result = underTest.apply(colorOption, ThemeStyle.TONAL_SPOT)

        assertThat(result).isTrue()
        val appliedSettings = themeSettingsCaptor.firstValue
        assertThat(appliedSettings.isWallpaperSeed).isEqualTo(true)
        assertThat(appliedSettings.themeStyle()).isEqualTo(ThemeStyle.TONAL_SPOT)
        assertThat(appliedSettings.seedColors()[0].toArgb()).isEqualTo(Color.RED)
    }

    @Test
    fun apply_invalidStyle_defaultsToTonalSpot() = testScope.runTest {
        val themeSettingsCaptor = argumentCaptor<ThemeSettings>()
        whenever(themeManager.updateThemeSettings(themeSettingsCaptor.capture())).thenReturn(true)

        val colorOption =
            ColorOptionImpl.Builder()
                .apply {
                    title = "Test"
                    source = ColorProviderUtil.COLOR_SOURCE_HOME
                    seedColors = listOf(Color.RED)
                    style = -1
                    type = ColorType.WALLPAPER_COLOR
                }
                .build()

        val result = underTest.apply(colorOption)

        assertThat(result).isTrue()
        val appliedSettings = themeSettingsCaptor.firstValue
        assertThat(appliedSettings.isWallpaperSeed).isEqualTo(true)
        assertThat(appliedSettings.themeStyle()).isEqualTo(ThemeStyle.TONAL_SPOT)
        assertThat(appliedSettings.seedColors()[0].toArgb()).isEqualTo(Color.RED)
    }

    @Test
    fun selectedColorOption_fromThemeManager() = testScope.runTest {
        val callbackCaptor = argumentCaptor<ThemeManager.OnThemeSettingsChangedListener>()
        val selectedOption = collectLastValue(underTest.selectedColorOption)
        val themeSettings =
            ThemeSettings.builder().fruitSalad().buildPreset(Color.valueOf(Color.BLUE))
        whenever(themeManager.themeSettingsOrDefault).thenReturn(themeSettings)

        // Make sure selected option reflects theme settings
        val option = selectedOption()
        assertThat(option?.source).isEqualTo(ColorProviderUtil.COLOR_SOURCE_PRESET)
        assertThat(option?.style).isEqualTo(ThemeStyle.FRUIT_SALAD)
        assertThat(option?.seedColors?.get(0)).isEqualTo(Color.BLUE)

        verify(themeManager)
            .addOnThemeSettingsChangedListener(
                argumentCaptor<Executor>().capture(),
                callbackCaptor.capture(),
            )
        val newThemeSettings =
            ThemeSettings.builder().expressive().buildFromWallpaper(Color.valueOf(Color.GREEN))
        callbackCaptor.firstValue.onThemeSettingsChanged(themeSettings, newThemeSettings)

        // Make sure selected option updates when theme settings is updated
        val updatedOption = selectedOption()
        assertThat(updatedOption?.source).isEqualTo(ColorProviderUtil.COLOR_SOURCE_HOME)
        assertThat(updatedOption?.style).isEqualTo(ThemeStyle.EXPRESSIVE)
        assertThat(updatedOption?.seedColors?.get(0)).isEqualTo(Color.GREEN)
    }

    @Test
    fun selectedStyle_fromThemeManager() = testScope.runTest {
        val callbackCaptor = argumentCaptor<ThemeManager.OnThemeSettingsChangedListener>()
        val selectedStyle = collectLastValue(underTest.selectedStyle)
        val themeSettings =
            ThemeSettings.builder().fruitSalad().buildPreset(Color.valueOf(Color.BLUE))
        whenever(themeManager.themeSettingsOrDefault).thenReturn(themeSettings)

        // Make sure selected style reflects theme settings
        assertThat(selectedStyle()).isEqualTo(ThemeStyle.FRUIT_SALAD)

        verify(themeManager)
            .addOnThemeSettingsChangedListener(
                argumentCaptor<Executor>().capture(),
                callbackCaptor.capture(),
            )
        val newThemeSettings =
            ThemeSettings.builder().expressive().buildFromWallpaper(Color.valueOf(Color.GREEN))
        callbackCaptor.firstValue.onThemeSettingsChanged(themeSettings, newThemeSettings)

        // Make sure selected style updates when theme settings is updated
        assertThat(selectedStyle()).isEqualTo(ThemeStyle.EXPRESSIVE)
    }

    @Test
    fun colorOptions_fetchesHardwareAndPresetColors() = testScope.runTest {
        val itemsMap =
            mapOf(
                COLOR_BUNDLES_HARDWARE_ARRAY_NAME to arrayOf("hardware1"),
                COLOR_BUNDLES_ARRAY_NAME to arrayOf("seed1", "seed2"),
            )
        resourcesApkProvider.setItems(itemsMap)
        val stringMap =
            mapOf(
                "bundle_name_hardware1" to "Hardware 1",
                "bundle_name_seed1" to "Seed 1",
                "bundle_name_seed2" to "Seed 2",
                "color_style_hardware1" to "MONOCHROMATIC",
                "color_style_seed1" to "TONAL_SPOT",
                "color_style_seed2" to "VIBRANT",
            )
        resourcesApkProvider.setStrings(stringMap)
        val colorsMap =
            mapOf(
                "color_primary_hardware1" to 11111,
                "color_secondary_hardware1" to 11111,
                "color_primary_seed1" to 12345,
                "color_secondary_seed1" to 12345,
                "color_primary_seed2" to 54321,
                "color_secondary_seed2" to 54321,
            )
        resourcesApkProvider.setColors(colorsMap)
        val options = underTest.colorOptions.first()

        assertThat(options).isNotNull()
        // verify there are two pairs: HARDWARE_COLOR and PRESET_COLOR
        assertThat(options.size).isEqualTo(2)
        assertThat(options[0].first).isEqualTo(ColorType.HARDWARE_COLOR)
        assertThat(options[1].first).isEqualTo(ColorType.PRESET_COLOR)
    }

    @Test
    fun colorOptions_fetchesWallpaperColors() = testScope.runTest {
        val wallpaperColors = WallpaperColors(Color.valueOf(Color.RED), null, null)
        wallpaperClient.setWallpaperColors(wallpaperColors)

        val options = underTest.colorOptions.first()

        assertThat(options).isNotNull()
        assertThat(options.size).isEqualTo(1)
        assertThat(options[0].first).isEqualTo(ColorType.WALLPAPER_COLOR)
    }

    @Test
    fun updateFreeformColor() = testScope.runTest {
        val hue = collectLastValue(underTest.freeformColorHue)
        assertThat(hue()).isNull()

        underTest.updateFreeformColor(123.4f)

        assertThat(hue()).isEqualTo(123.4f)
    }

    @Test
    fun saveFreeformColor_savesToWallpaperPreferences() = testScope.runTest {
        wallpaperPreferences.setFreeformColorHue(432.1f)

        underTest.saveFreeformColor(123.4f)

        assertThat(wallpaperPreferences.getFreeformColorHue()).isEqualTo(123.4f)
    }

    @Test
    fun resetFreeformColor_resetsToPreviousWallpaperPreferences() = testScope.runTest {
        wallpaperPreferences.setFreeformColorHue(432.1f)

        underTest.updateFreeformColor(123.4f)
        underTest.resetFreeformColor()

        assertThat(wallpaperPreferences.getFreeformColorHue()).isEqualTo(432.1f)
    }

    @Test
    fun colorOptions_withFreeformColor() = testScope.runTest {
        underTest.updateFreeformColor(123.4f)

        val options = underTest.colorOptions.first()
        assertThat(options).isNotNull()
        assertThat(options.size).isEqualTo(1)
        assertThat(options[0].first).isEqualTo(ColorType.FREEFORM_COLOR)
        assertThat(options[0].second.first().seedColors).isNotEmpty()
    }
}
