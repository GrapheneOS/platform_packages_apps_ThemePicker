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
package com.android.customization.model.color

import android.app.WallpaperColors
import android.content.Context
import android.graphics.Color
import android.platform.test.annotations.DisableFlags
import android.platform.test.annotations.EnableFlags
import android.platform.test.flag.junit.SetFlagsRule
import android.server.Flags.FLAG_ENABLE_THEME_SERVICE
import androidx.concurrent.futures.await
import androidx.test.core.app.ApplicationProvider
import com.android.customization.model.CustomizationManager
import com.android.customization.model.ResourceConstants
import com.android.customization.model.ResourceConstants.OVERLAY_CATEGORY_SYSTEM_PALETTE
import com.android.customization.model.ResourcesApkProvider
import com.android.customization.picker.color.shared.model.ColorType
import com.android.wallpaper.Flags.FLAG_COLOR_PICKER_UPDATE_FLAG
import com.google.common.truth.Truth.assertThat
import com.google.common.util.concurrent.SettableFuture
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations
import org.mockito.junit.MockitoJUnit
import org.mockito.junit.MockitoRule
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@HiltAndroidTest
class ColorProviderTest {
    @get:Rule var hiltRule = HiltAndroidRule(this)
    @get:Rule val setFlagsRule = SetFlagsRule()
    @get:Rule val rule: MockitoRule = MockitoJUnit.rule()

    @Mock private lateinit var resourcesApkProvider: ResourcesApkProvider

    private lateinit var context: Context
    private lateinit var mockitoCloseable: AutoCloseable
    private lateinit var colorProvider: ColorProvider
    private lateinit var optionsResult: SettableFuture<List<ColorOption>?>
    private lateinit var listener: CustomizationManager.OptionsFetchedListener<ColorOption>

    private class TestColorProvider(
        context: Context,
        stubPackageName: String,
        override val resourcesApkProvider: ResourcesApkProvider,
        override val monetEnabled: Boolean,
    ) : ColorProvider(context, stubPackageName)

    @Before
    fun setUp() {
        hiltRule.inject()
        val testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        mockitoCloseable = MockitoAnnotations.openMocks(this)
        context = ApplicationProvider.getApplicationContext()
        colorProvider =
            TestColorProvider(
                context = context,
                stubPackageName = "com.android.customization.resources.test",
                resourcesApkProvider = resourcesApkProvider,
                monetEnabled = true,
            )
        optionsResult = SettableFuture.create()
        listener =
            object : CustomizationManager.OptionsFetchedListener<ColorOption> {
                override fun onOptionsLoaded(options: MutableList<ColorOption>?) {
                    options?.let { optionsResult.set(it) }
                }

                override fun onError(throwable: Throwable?) {
                    optionsResult.setException(throwable ?: RuntimeException("Fetch failed"))
                }
            }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        mockitoCloseable.close()
    }

    @Test
    @DisableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_nullWallpaperColors_updateFlagOff() =
        fetch_nullWallpaperColors_noWallpaperColorOptions()

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_nullWallpaperColors_updateFlagOn() =
        fetch_nullWallpaperColors_noWallpaperColorOptions()

    private fun fetch_nullWallpaperColors_noWallpaperColorOptions() = runTest {
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(emptyArray())

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = null)

        assertThat(optionsResult.await()?.filter { it.source == "home_wallpaper" }).isEmpty()
    }

    @Test
    @DisableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG, FLAG_ENABLE_THEME_SERVICE)
    fun fetch_wallpaperColors_generatesWallpaperColorOptions() = runTest {
        val wallpaperColors =
            WallpaperColors(Color.valueOf(Color.RED), Color.valueOf(Color.YELLOW), null)
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(emptyArray())

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = wallpaperColors)

        val wallpaperOptions = optionsResult.await()?.filter { it.source == "home_wallpaper" }
        // Flag isColorPickerUpdateEnabled is off, so we expect 4 options each seed, 1 per style.
        assertThat(wallpaperOptions).isNotNull()
        assertThat(wallpaperOptions!!).hasSize(8)
        // The index should be based on the color seed, starting with 1
        assertThat(wallpaperOptions[0].index).isEqualTo(1)
        assertThat(wallpaperOptions[1].index).isEqualTo(1)
        assertThat(wallpaperOptions[2].index).isEqualTo(1)
        assertThat(wallpaperOptions[3].index).isEqualTo(1)
        assertThat(wallpaperOptions[4].index).isEqualTo(2)
        assertThat(wallpaperOptions[5].index).isEqualTo(2)
        assertThat(wallpaperOptions[6].index).isEqualTo(2)
        assertThat(wallpaperOptions[7].index).isEqualTo(2)
        // Color options that are based on the first color seed should be set to default
        assertThat(wallpaperOptions[0].isDefault).isEqualTo(true)
        assertThat(wallpaperOptions[1].isDefault).isEqualTo(true)
        assertThat(wallpaperOptions[4].isDefault).isEqualTo(false)
        // Flag enableThemeService is off, so default seed package should not contain system_palette
        assertThat(wallpaperOptions[0].packagesByCategory).isEmpty()
        assertThat(wallpaperOptions[1].packagesByCategory).isEmpty()
        assertThat(wallpaperOptions[4].packagesByCategory)
            .containsKey(OVERLAY_CATEGORY_SYSTEM_PALETTE)
    }

    @Test
    @DisableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    @EnableFlags(FLAG_ENABLE_THEME_SERVICE)
    fun fetch_wallpaperColors_themeServiceEnabled_packageIncludesColorSeed() = runTest {
        val wallpaperColors =
            WallpaperColors(Color.valueOf(Color.RED), Color.valueOf(Color.YELLOW), null)
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(emptyArray())

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = wallpaperColors)

        val wallpaperOptions = optionsResult.await()?.filter { it.source == "home_wallpaper" }
        // Flag isColorPickerUpdateEnabled is off, so we expect 4 options each seed, 1 per style.
        assertThat(wallpaperOptions).isNotNull()
        assertThat(wallpaperOptions!!).hasSize(8)
        // The index should be based on the color seed, starting with 1
        assertThat(wallpaperOptions[0].index).isEqualTo(1)
        assertThat(wallpaperOptions[1].index).isEqualTo(1)
        assertThat(wallpaperOptions[2].index).isEqualTo(1)
        assertThat(wallpaperOptions[3].index).isEqualTo(1)
        assertThat(wallpaperOptions[4].index).isEqualTo(2)
        assertThat(wallpaperOptions[5].index).isEqualTo(2)
        assertThat(wallpaperOptions[6].index).isEqualTo(2)
        assertThat(wallpaperOptions[7].index).isEqualTo(2)
        // Color options that are based on the first color seed should be set to default
        assertThat(wallpaperOptions[0].isDefault).isEqualTo(true)
        assertThat(wallpaperOptions[1].isDefault).isEqualTo(true)
        assertThat(wallpaperOptions[4].isDefault).isEqualTo(false)
        // Flag enableThemeService is on, so packagesByCategory should always contain system_palette
        assertThat(wallpaperOptions[0].packagesByCategory)
            .containsKey(OVERLAY_CATEGORY_SYSTEM_PALETTE)
        assertThat(wallpaperOptions[1].packagesByCategory)
            .containsKey(OVERLAY_CATEGORY_SYSTEM_PALETTE)
        assertThat(wallpaperOptions[4].packagesByCategory)
            .containsKey(OVERLAY_CATEGORY_SYSTEM_PALETTE)
    }

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    @DisableFlags(FLAG_ENABLE_THEME_SERVICE)
    fun fetch_wallpaperColors_colorPickerUpdateEnabled_generatesSeedColorOptions() = runTest {
        val wallpaperColors =
            WallpaperColors(Color.valueOf(Color.RED), Color.valueOf(Color.YELLOW), null)
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(emptyArray())

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = wallpaperColors)

        val wallpaperOptions = optionsResult.await()?.filter { it.source == "home_wallpaper" }
        // Flag isColorPickerUpdateEnabled is on, so we would expect 1 option for each seed.
        assertThat(wallpaperOptions).isNotNull()
        assertThat(wallpaperOptions!!).hasSize(2)
        // The index should be based on the color seed, starting with 1
        assertThat(wallpaperOptions[0].index).isEqualTo(1)
        assertThat(wallpaperOptions[1].index).isEqualTo(2)
        // Color options that are based on the first color seed should be set to default
        assertThat(wallpaperOptions[0].isDefault).isEqualTo(true)
        assertThat(wallpaperOptions[1].isDefault).isEqualTo(false)
        // Flag enableThemeService is off, so default seed package should not contain system_palette
        assertThat(wallpaperOptions[0].packagesByCategory).isEmpty()
        assertThat(wallpaperOptions[1].packagesByCategory)
            .containsKey(OVERLAY_CATEGORY_SYSTEM_PALETTE)
    }

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG, FLAG_ENABLE_THEME_SERVICE)
    fun fetch_wallpaperColors_updateAndThemeServiceEnabled_packageIncludesColorSeed() = runTest {
        val wallpaperColors =
            WallpaperColors(Color.valueOf(Color.RED), Color.valueOf(Color.YELLOW), null)
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(emptyArray())

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = wallpaperColors)

        val wallpaperOptions = optionsResult.await()?.filter { it.source == "home_wallpaper" }
        // Flag isColorPickerUpdateEnabled is on, so we would expect 1 option for each seed.
        assertThat(wallpaperOptions).isNotNull()
        assertThat(wallpaperOptions!!).hasSize(2)
        // The index should be based on the color seed, starting with 1
        assertThat(wallpaperOptions[0].index).isEqualTo(1)
        assertThat(wallpaperOptions[1].index).isEqualTo(2)
        // Color options that are based on the first color seed should be set to default
        assertThat(wallpaperOptions[0].isDefault).isEqualTo(true)
        assertThat(wallpaperOptions[1].isDefault).isEqualTo(false)
        // Flag enableThemeService is on, so packagesByCategory should always contain system_palette
        assertThat(wallpaperOptions[0].packagesByCategory)
            .containsKey(OVERLAY_CATEGORY_SYSTEM_PALETTE)
        assertThat(wallpaperOptions[1].packagesByCategory)
            .containsKey(OVERLAY_CATEGORY_SYSTEM_PALETTE)
    }

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG, FLAG_ENABLE_THEME_SERVICE)
    fun fetchThemeServiceCompatibleOptions_wallpaperColors() = runTest {
        val wallpaperColors =
            WallpaperColors(Color.valueOf(Color.RED), Color.valueOf(Color.YELLOW), null)
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(emptyArray())

        val wallpaperOptions =
            colorProvider.fetchThemeServiceCompatibleOptions(homeWallpaperColors = wallpaperColors)

        // Flag isColorPickerUpdateEnabled is on, so we would expect 1 option for each seed.
        assertThat(wallpaperOptions).isNotNull()
        assertThat(wallpaperOptions).hasSize(2)
        assertThat(wallpaperOptions[0].seedColors[0]).isEqualTo(Color.RED)
        assertThat(wallpaperOptions[1].seedColors[0]).isEqualTo(Color.YELLOW)
        // packagesByCategory is not used in Theme Service
        assertThat(wallpaperOptions[0].packagesByCategory).isEmpty()
        assertThat(wallpaperOptions[1].packagesByCategory).isEmpty()
        // index is not used in Theme Service
        assertThat(wallpaperOptions[0].index).isEqualTo(-1)
        assertThat(wallpaperOptions[1].index).isEqualTo(-1)
        // isDefault is not used in Theme Service
        assertThat(wallpaperOptions[0].isDefault).isEqualTo(false)
        assertThat(wallpaperOptions[1].isDefault).isEqualTo(false)
    }

    @Test
    @DisableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_presetColors_updateFlagOff() = fetch_presetColors()

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_presetColors_updateFlagOn() = fetch_presetColors()

    private fun fetch_presetColors() = runTest {
        val bundleNames = arrayOf("preset_1", "preset_2")
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(bundleNames)
        // Preset 1: blue
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn("Preset 1")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn(Color.BLUE)
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_SECONDARY_COLOR_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn(Color.BLUE)
        // Preset 2: green and red
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "preset_2",
                )
            )
            .thenReturn("Preset 2")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "preset_2",
                )
            )
            .thenReturn(Color.GREEN)
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_SECONDARY_COLOR_PREFIX,
                    "preset_2",
                )
            )
            .thenReturn(Color.RED)

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = null)

        val presetOptions =
            optionsResult.await()?.filter { (it as ColorOptionImpl).type == ColorType.PRESET_COLOR }
        assertThat(presetOptions).isNotNull()
        assertThat(presetOptions!!).hasSize(2)
        assertThat(presetOptions[0].title).isEqualTo("Preset 1")
        assertThat(presetOptions[1].title).isEqualTo("Preset 2")
        assertThat(presetOptions[0].index).isEqualTo(1)
        assertThat(presetOptions[1].index).isEqualTo(2)
        assertThat(presetOptions[0].seedColors).isEqualTo(listOf(Color.BLUE))
        assertThat(presetOptions[1].seedColors).isEqualTo(listOf(Color.GREEN, Color.RED))
    }

    @Test
    @DisableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_presetColors_updateFlagOff_insertsMonochromeWallpaperOption() = runTest {
        val wallpaperColors = WallpaperColors(Color.valueOf(Color.RED), null, null)
        val bundleNames = arrayOf("monochrome")
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(bundleNames)
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn("Monochrome")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn(Color.BLACK)
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_SECONDARY_COLOR_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn(Color.BLACK)
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_STYLE_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn("MONOCHROMATIC")

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = wallpaperColors)

        val wallpaperOptions =
            optionsResult.await()?.filter {
                (it as ColorOptionImpl).type == ColorType.WALLPAPER_COLOR
            }
        assertThat(wallpaperOptions).isNotNull()
        assertThat(wallpaperOptions!!).hasSize(5) // 4 wallpaper + 1 monochrome
        assertThat(wallpaperOptions[1].title).isEqualTo("Monochrome")
        assertThat(wallpaperOptions[1].seedColors).isEqualTo(listOf(Color.BLACK))
    }

    @Test
    @DisableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_presetColors_updateFlagOff_insertMonochromeFallback() = runTest {
        val wallpaperColors = WallpaperColors(Color.valueOf(Color.RED), null, null)
        val bundleNames = arrayOf("monochrome")
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(bundleNames)
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn("Monochrome")
        // No primary color defined -> should fallback to secondary
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn(null)
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_SECONDARY_COLOR_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn(Color.BLACK)
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_STYLE_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn("MONOCHROMATIC")

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = wallpaperColors)

        val wallpaperOptions =
            optionsResult.await()?.filter {
                (it as ColorOptionImpl).type == ColorType.WALLPAPER_COLOR
            }
        assertThat(wallpaperOptions).isNotNull()
        assertThat(wallpaperOptions!!).hasSize(5) // 4 wallpaper + 1 monochrome
        assertThat(wallpaperOptions[1].title).isEqualTo("Monochrome")
        assertThat(wallpaperOptions[1].seedColors).isEqualTo(listOf(Color.BLACK))
    }

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_presetColors_updateFlagOn_doesNotInsertMonochromeWallpaperOption() = runTest {
        val wallpaperColors = WallpaperColors(Color.valueOf(Color.RED), null, null)
        val bundleNames = arrayOf("monochrome")
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(bundleNames)
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn("Monochrome")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn(Color.BLACK)
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_STYLE_PREFIX,
                    "monochrome",
                )
            )
            .thenReturn("MONOCHROMATIC")

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = wallpaperColors)

        val wallpaperOptions =
            optionsResult.await()?.filter {
                (it as ColorOptionImpl).type == ColorType.WALLPAPER_COLOR
            }
        assertThat(wallpaperOptions).isNotNull()
        assertThat(wallpaperOptions!!).hasSize(1)
    }

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG, FLAG_ENABLE_THEME_SERVICE)
    fun fetchThemeServiceCompatibleOptions_presetColors() = runTest {
        val bundleNames = arrayOf("preset_1", "preset_2")
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(bundleNames)
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn("Preset 1")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn(Color.BLUE)
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "preset_2",
                )
            )
            .thenReturn("Preset 2")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "preset_2",
                )
            )
            .thenReturn(Color.GREEN)

        val presetOptions =
            colorProvider.fetchThemeServiceCompatibleOptions(homeWallpaperColors = null)

        assertThat(presetOptions).isNotNull()
        assertThat(presetOptions).hasSize(2)
        assertThat(presetOptions[0].title).isEqualTo("Preset 1")
        assertThat(presetOptions[1].title).isEqualTo("Preset 2")
        // packagesByCategory is not used in Theme Service
        assertThat(presetOptions[0].packagesByCategory).isEmpty()
        assertThat(presetOptions[1].packagesByCategory).isEmpty()
        // index is not used in Theme Service
        assertThat(presetOptions[0].index).isEqualTo(-1)
        assertThat(presetOptions[1].index).isEqualTo(-1)
    }

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_hardwareColors_updateFlagOn_generatesHardwareColorOptions() = runTest {
        val hardwareBundleNames = arrayOf("hardware_1")
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(
                resourcesApkProvider.getItemsFromStub(
                    ResourceConstants.COLOR_BUNDLES_HARDWARE_ARRAY_NAME
                )
            )
            .thenReturn(hardwareBundleNames)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(emptyArray())

        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "hardware_1",
                )
            )
            .thenReturn("Hardware 1")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "hardware_1",
                )
            )
            .thenReturn(Color.RED)

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = null)

        val hardwareOptions =
            optionsResult.await()?.filter {
                (it as ColorOptionImpl).type == ColorType.HARDWARE_COLOR
            }
        assertThat(hardwareOptions).isNotNull()
        assertThat(hardwareOptions!!).hasSize(1)
        assertThat(hardwareOptions[0].title).isEqualTo("Hardware 1")
    }

    @Test
    @DisableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_hardwareColors_updateFlagOff_generatesPresetColorOptions() = runTest {
        val hardwareBundleNames = arrayOf("hardware_1")
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(
                resourcesApkProvider.getItemsFromStub(
                    ResourceConstants.COLOR_BUNDLES_HARDWARE_ARRAY_NAME
                )
            )
            .thenReturn(hardwareBundleNames)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(emptyArray())

        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "hardware_1",
                )
            )
            .thenReturn("Hardware 1")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "hardware_1",
                )
            )
            .thenReturn(Color.RED)

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = null)

        val presetOptions =
            optionsResult.await()?.filter { (it as ColorOptionImpl).type == ColorType.PRESET_COLOR }
        assertThat(presetOptions).isNotNull()
        assertThat(presetOptions!!).hasSize(1)
        assertThat(presetOptions[0].title).isEqualTo("Hardware 1")
    }

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_hardwareAndPresetColors_generatesBothTypes() = runTest {
        val hardwareBundleNames = arrayOf("hardware_1")
        val presetBundleNames = arrayOf("preset_1")
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(
                resourcesApkProvider.getItemsFromStub(
                    ResourceConstants.COLOR_BUNDLES_HARDWARE_ARRAY_NAME
                )
            )
            .thenReturn(hardwareBundleNames)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(presetBundleNames)

        // Mock Hardware 1
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "hardware_1",
                )
            )
            .thenReturn("Hardware 1")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "hardware_1",
                )
            )
            .thenReturn(Color.RED)

        // Mock Preset 1
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn("Preset 1")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn(Color.BLUE)

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = null)

        val options = optionsResult.await()
        val hardwareOptions =
            options?.filter { (it as ColorOptionImpl).type == ColorType.HARDWARE_COLOR }
        val presetOptions =
            options?.filter { (it as ColorOptionImpl).type == ColorType.PRESET_COLOR }

        assertThat(hardwareOptions).hasSize(1)
        assertThat(presetOptions).hasSize(1)
        assertThat(hardwareOptions!![0].title).isEqualTo("Hardware 1")
        assertThat(presetOptions!![0].title).isEqualTo("Preset 1")
    }

    @Test
    fun fetch_noHardwareOrPresetColors_generatesEmptyList() = runTest {
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(
                resourcesApkProvider.getItemsFromStub(
                    ResourceConstants.COLOR_BUNDLES_HARDWARE_ARRAY_NAME
                )
            )
            .thenReturn(null)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(null)

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = null)

        val options = optionsResult.await()
        val presetOptions =
            options?.filter {
                val type = (it as ColorOptionImpl).type
                type == ColorType.PRESET_COLOR || type == ColorType.HARDWARE_COLOR
            }
        assertThat(presetOptions).isEmpty()
    }

    @Test
    @EnableFlags(FLAG_COLOR_PICKER_UPDATE_FLAG)
    fun fetch_presetColors_updateFlagOn_fallbacks() = runTest {
        val bundleNames = arrayOf("preset_1", "preset_2", "preset_3", "preset_4")
        `when`(resourcesApkProvider.isAvailable).thenReturn(true)
        `when`(resourcesApkProvider.getItemsFromStub(ResourceConstants.COLOR_BUNDLES_ARRAY_NAME))
            .thenReturn(bundleNames)

        // Preset 1: No primary color, but has secondary color -> should fallback to secondary color
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn("Preset 1")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn(null)
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_SECONDARY_COLOR_PREFIX,
                    "preset_1",
                )
            )
            .thenReturn(Color.BLUE)

        // Preset 2: Neither primary nor secondary color -> should be skipped
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "preset_2",
                )
            )
            .thenReturn("Preset 2")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "preset_2",
                )
            )
            .thenReturn(null)
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_SECONDARY_COLOR_PREFIX,
                    "preset_2",
                )
            )
            .thenReturn(null)

        // Preset 3: Invalid/Unavailable style name -> should fallback to TONAL_SPOT style
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "preset_3",
                )
            )
            .thenReturn("Preset 3")
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "preset_3",
                )
            )
            .thenReturn(Color.GREEN)
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_STYLE_PREFIX,
                    "preset_3",
                )
            )
            .thenReturn("INVALID_STYLE_NAME")

        // Preset 4: Title isn't available (null) -> should fallback to empty string title
        `when`(
                resourcesApkProvider.getItemStringFromStub(
                    ResourceConstants.COLOR_BUNDLE_NAME_PREFIX,
                    "preset_4",
                )
            )
            .thenReturn(null)
        `when`(
                resourcesApkProvider.getItemColorFromStub(
                    ResourceConstants.COLOR_BUNDLE_PRIMARY_COLOR_PREFIX,
                    "preset_4",
                )
            )
            .thenReturn(Color.RED)

        colorProvider.fetch(listener, reload = true, homeWallpaperColors = null)

        val presetOptions =
            optionsResult.await()?.filter { (it as ColorOptionImpl).type == ColorType.PRESET_COLOR }
        assertThat(presetOptions).isNotNull()
        // preset_2 was skipped, so only preset_1, preset_3, preset_4 are loaded (size = 3)
        assertThat(presetOptions!!).hasSize(3)

        // Preset 1: Fallback to secondary color
        assertThat(presetOptions[0].title).isEqualTo("Preset 1")
        assertThat(presetOptions[0].seedColors).isEqualTo(listOf(Color.BLUE))

        // Preset 3: Fallback style is TONAL_SPOT style
        assertThat(presetOptions[1].title).isEqualTo("Preset 3")
        assertThat((presetOptions[1] as ColorOptionImpl).style)
            .isEqualTo(android.content.theming.ThemeStyle.TONAL_SPOT)

        // Preset 4: Empty string title
        assertThat(presetOptions[2].title).isEqualTo("")
    }
}
