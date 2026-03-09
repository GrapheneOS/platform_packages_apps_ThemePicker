/*
 * Copyright (C) 2022 The Android Open Source Project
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
import android.content.theming.ThemeStyle
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.android.customization.model.CustomizationManager
import com.android.customization.model.FakeResourcesApkProvider
import com.android.customization.model.ResourceConstants.OVERLAY_CATEGORY_COLOR
import com.android.customization.model.ResourceConstants.OVERLAY_CATEGORY_SYSTEM_PALETTE
import com.android.customization.model.color.ColorProviderUtil.COLOR_SOURCE_HOME
import com.android.customization.model.color.ColorProviderUtil.COLOR_SOURCE_PRESET
import com.android.customization.model.color.ColorProviderUtil.OVERLAY_COLOR_BOTH
import com.android.customization.model.color.ColorProviderUtil.OVERLAY_COLOR_INDEX
import com.android.customization.model.color.ColorProviderUtil.OVERLAY_COLOR_SOURCE
import com.android.customization.model.color.ColorProviderUtil.OVERLAY_THEME_STYLE
import com.android.customization.model.theme.OverlayManagerCompat
import com.android.customization.picker.color.shared.model.ColorType
import com.google.common.truth.Truth.assertThat
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.json.JSONObject
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.junit.MockitoJUnit
import org.mockito.junit.MockitoRule
import org.robolectric.RobolectricTestRunner

/** Tests of {@link ColorCustomizationManager}. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class ColorCustomizationManagerTest {

    @get:Rule val hiltRule = HiltAndroidRule(this)
    @get:Rule val rule: MockitoRule = MockitoJUnit.rule()

    private lateinit var resourcesApkProvider: FakeResourcesApkProvider
    private lateinit var provider: ColorProvider
    @Mock private lateinit var mockOM: OverlayManagerCompat

    private lateinit var manager: ColorCustomizationManager

    @Before
    fun setUp() {
        hiltRule.inject()
        MockitoAnnotations.initMocks(this)
        val application = ApplicationProvider.getApplicationContext<Context>()
        resourcesApkProvider = FakeResourcesApkProvider()
        provider =
            ColorProvider(
                context = application,
                resourcesApkProvider = resourcesApkProvider,
                monetEnabled = true,
            )
        manager =
            ColorCustomizationManager(
                provider,
                application.contentResolver,
                mockOM,
                MoreExecutors.newDirectExecutorService(),
            )
    }

    @Test
    fun testParseSettings() {
        val source = COLOR_SOURCE_HOME
        @ThemeStyle.Type val style = ThemeStyle.SPRITZ
        val someColor = "aabbcc"
        val someOtherColor = "bbccdd"
        val settings =
            mapOf(
                OVERLAY_CATEGORY_SYSTEM_PALETTE to someColor,
                OVERLAY_CATEGORY_COLOR to someOtherColor,
                OVERLAY_COLOR_SOURCE to source,
                OVERLAY_THEME_STYLE to ThemeStyle.toString(style),
                ColorOption.TIMESTAMP_FIELD to "12345",
            )
        val json = JSONObject(settings).toString()

        manager.parseSettings(json)

        assertThat(manager.currentColorSource).isEqualTo(source)
        assertThat(manager.currentStyle).isEqualTo(ThemeStyle.toString(style))
        assertThat(manager.currentOverlays.size).isEqualTo(2)
        assertThat(manager.currentOverlays[OVERLAY_CATEGORY_COLOR]).isEqualTo(someOtherColor)
        assertThat(manager.currentOverlays[OVERLAY_CATEGORY_SYSTEM_PALETTE]).isEqualTo(someColor)
    }

    @Test
    fun apply_PresetColorOption_index() {
        testApplyPresetColorOption(1, "1")
        testApplyPresetColorOption(2, "2")
        testApplyPresetColorOption(3, "3")
        testApplyPresetColorOption(4, "4")
    }

    private fun testApplyPresetColorOption(index: Int, value: String) {
        manager.apply(
            getPresetColorOption(index),
            object : CustomizationManager.Callback {
                override fun onSuccess() {}

                override fun onError(throwable: Throwable?) {}
            },
        )

        val overlaysJson = JSONObject(manager.storedOverlays)

        assertThat(overlaysJson.getString(OVERLAY_COLOR_INDEX)).isEqualTo(value)
    }

    @Test
    fun apply_WallpaperColorOption_index() {
        testApplyWallpaperColorOption(1, "1")
        testApplyWallpaperColorOption(2, "2")
        testApplyWallpaperColorOption(3, "3")
        testApplyWallpaperColorOption(4, "4")
    }

    private fun testApplyWallpaperColorOption(index: Int, value: String) {
        manager.apply(
            getWallpaperColorOption(index),
            object : CustomizationManager.Callback {
                override fun onSuccess() {}

                override fun onError(throwable: Throwable?) {}
            },
        )

        val overlaysJson = JSONObject(manager.storedOverlays)
        assertThat(overlaysJson.getString(OVERLAY_COLOR_INDEX)).isEqualTo(value)
    }

    private fun getPresetColorOption(index: Int): ColorOptionImpl {
        return ColorOptionImpl(
            title = "fake color",
            source = COLOR_SOURCE_PRESET,
            seedColors = listOf(12345),
            style = ThemeStyle.TONAL_SPOT,
            isThemeServiceEnabled = false,
            overlayPackages = mapOf("fake_package" to "fake_color"),
            isDefault = false,
            index = index,
            previewInfo = ColorOptionImpl.PreviewInfo(intArrayOf(0), intArrayOf(0)),
            type = ColorType.PRESET_COLOR,
        )
    }

    private fun getWallpaperColorOption(index: Int): ColorOptionImpl {
        return ColorOptionImpl(
            title = "fake color",
            source = COLOR_SOURCE_HOME,
            seedColors = listOf(12345),
            style = ThemeStyle.TONAL_SPOT,
            isThemeServiceEnabled = false,
            overlayPackages = mapOf("fake_package" to "fake_color"),
            isDefault = false,
            index = index,
            previewInfo = ColorOptionImpl.PreviewInfo(intArrayOf(0), intArrayOf(0)),
            type = ColorType.WALLPAPER_COLOR,
        )
    }

    @Test
    fun testApply_colorSeedFromWallpaperBoth_shouldReturnBothValue() {
        val wallpaperColor = WallpaperColors(Color.valueOf(Color.RED), null, null)
        manager.setWallpaperColors(wallpaperColor, wallpaperColor)

        manager.apply(
            getWallpaperColorOption(0),
            object : CustomizationManager.Callback {
                override fun onSuccess() {}

                override fun onError(throwable: Throwable?) {}
            },
        )

        val overlaysJson = JSONObject(manager.storedOverlays)
        assertThat(overlaysJson.getString(OVERLAY_COLOR_BOTH)).isEqualTo("1")
    }

    @Test
    fun testApply_colorSeedFromWallpaperDifferent_shouldReturnNonBothValue() {
        val wallpaperColor1 = WallpaperColors(Color.valueOf(Color.RED), null, null)
        val wallpaperColor2 = WallpaperColors(Color.valueOf(Color.BLUE), null, null)
        manager.setWallpaperColors(wallpaperColor1, wallpaperColor2)

        manager.apply(
            getWallpaperColorOption(0),
            object : CustomizationManager.Callback {
                override fun onSuccess() {}

                override fun onError(throwable: Throwable?) {}
            },
        )

        val overlaysJson = JSONObject(manager.storedOverlays)
        assertThat(overlaysJson.getString(OVERLAY_COLOR_BOTH)).isEqualTo("0")
    }
}
